package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.client.world.WorldClientMP;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Priv;
import openhouse.mod.beta.ml.ModLoaderMp;
import openhouse.mod.beta.mp.MpEntity;
import openhouse.mod.beta.mp.Numbers;
import openhouse.mod.beta.mp.SoundSync;
import openhouse.mod.beta.mp.TileSync;
import openhouse.mod.beta.mp.Wire;

import java.io.DataInputStream;
import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.List;

public final class MpClient {
    private MpClient() { }

    private static PacketHandler line, answered;

    private static final List<byte[]> early = new ArrayList<>();

    static PacketHandlerClient now() {
        Minecraft mc = (Minecraft) openhouse.mod.beta.game.Minecraft.theMinecraft.bta;
        return mc != null && mc.thePlayer instanceof PlayerLocalMultiplayer ? ((PlayerLocalMultiplayer) mc.thePlayer).sendQueue : null;
    }

    public static void tick() {
        DimFx.add();
        int to = trip;
        trip = -1;
        Minecraft mc = Minecraft.getMinecraft();

        if (to >= 0 && mc.thePlayer != null && mc.currentWorld != null && mc.currentWorld.dimension.id != to) mc.thePlayer.dimension = mc.currentWorld.dimension.id;
        if (to >= 0 && mc.thePlayer != null && mc.thePlayer.isAlive() && mc.thePlayer.dimension != to) mc.usePortal(to, null);
        PacketHandlerClient h = now();
        if (h == line) { if (h != null && h == answered) keys(h, mc.thePlayer); return; }
        line = h;
        early.clear();
        SoundSync.left();
        foot = 0;
        if (h != null) { raw(h, Wire.hello()); raw(h, openhouse.mod.beta.SStat.mine(mc.statsCounter)); }
    }

    private static final float[] said = new float[6];
    private static MethodHandle fwd, side;
    private static float foot;
    private static Object foot_on;
    private static void keys(PacketHandlerClient h, net.minecraft.core.entity.player.Player p) {
        if (foot != 0 && foot_on != p) { p.footSize = foot; foot_on = p; }
        if (!openhouse.mod.beta.Turns.any_mp()) return;
        openhouse.mod.beta.Turns.find(p.world);
        try {
            if (fwd == null) { fwd = Priv.field(Mob.class, "moveForward", false); side = Priv.field(Mob.class, "moveStrafing", false); }
            float[] v = { p.isJumping() ? 1 : 0, (float) fwd.invoke((Mob) p), (float) side.invoke((Mob) p), (float) p.xd, (float) p.yd, (float) p.zd };
            if (java.util.Arrays.equals(v, said)) return;
            System.arraycopy(v, 0, said, 0, 6);
            raw(h, Wire.make(Wire.KEYS, o -> { o.writeBoolean(v[0] != 0); for (int i = 1; i < 6; i++) o.writeFloat(v[i]); }));
        } catch (Throwable t) { Beta.log_once("keys for the server's beta mods: " + t); }
    }
    private static void feel(net.minecraft.core.entity.player.Player p, DataInputStream in) throws IOException {
        int f = in.readByte(), t = in.readByte();
        if ((f & 1) != 0) p.xd = in.readFloat() * ((t & 1) != 0 ? p.xd : 1);
        if ((f & 2) != 0) p.yd = in.readFloat() * ((t & 2) != 0 ? p.yd : 1);
        if ((f & 4) != 0) p.zd = in.readFloat() * ((t & 4) != 0 ? p.zd : 1);
        if ((f & 7) != 0) said[5] = Float.NaN;
        if ((f & 8) != 0) { p.footSize = foot = in.readFloat(); foot_on = p; }
        if ((f & 16) != 0) p.airSupply = in.readShort();
    }
    private static int trip = -1;
    public static void travel(net.minecraft.core.entity.player.Player p, int dim) { if (p == Minecraft.getMinecraft().thePlayer && !ClientGuis.held("change dimension")) trip = dim; }
    static void raw(PacketHandlerClient h, byte[] m) { for (byte[] b : Wire.pieces(m)) h.addToSendQueue(new PacketCustomPayload(Wire.CHANNEL, b)); }

    public static void send(openhouse.mod.beta.game.Packet p) {
        if (ClientGuis.held("send a packet")) return;
        PacketHandlerClient h = now();
        byte[] m = h == null ? null : Wire.packet(p);
        if (m == null) return;
        if (h == answered) raw(h, m);
        else if (early.size() < 64) early.add(m);
    }

    private static int pushes;
    public static void riding(net.minecraft.core.entity.player.Player p) {
        PacketHandlerClient h = now();
        if (h == null || h != answered || p != Minecraft.getMinecraft().thePlayer) return;
        net.minecraft.client.input.PlayerInput i = Minecraft.getMinecraft().thePlayer.input;
        byte[] m = { Wire.JUMP, (byte) (p.isJumping() ? 1 : 0), (byte) (i.moveForward * 100), (byte) (i.moveStrafe * 100) };
        int now = java.util.Arrays.hashCode(m);
        if (now == pushes) return;
        pushes = now;
        raw(h, m);
    }
    public static void hang_up() { PacketHandlerClient h = now(); if (h != null) h.disconnect(); }

    public static void got(PacketHandler h, byte op, DataInputStream in) throws IOException {
        World w = openhouse.mod.beta.game.Minecraft.theMinecraft.field_2804;
        switch (op) {
            case Wire.HELLO: {
                List<String> gone = Wire.missing(Wire.hello(in));
                if (!gone.isEmpty()) Beta.log("the server has beta mods this game hasn't: " + String.join(", ", gone));
                answered = h;
                for (byte[] m : early) raw((PacketHandlerClient) h, m);
                early.clear();
                break;
            }
            case Wire.NUMBERS: if (openhouse.mod.BetaIds.differ(Numbers.read(in))) raw((PacketHandlerClient) h, new byte[] { Wire.WANT }); break;
            case Wire.FILES: openhouse.mod.BetaIds.files(Numbers.blob(in), Numbers.blob(in)); break;
            case Wire.MOD: ModLoaderMp.HandleAllPackets(Wire.mod_packet(in)); break;
            case Wire.OWN: Wire.own(in, null); break;
            case Wire.SOUND: SoundSync.got(in); break;
            case Wire.TURN: openhouse.mod.beta.Turns.got(in); break;
            case Wire.FEEL: { net.minecraft.core.entity.player.Player p = Minecraft.getMinecraft().thePlayer; if (p != null) feel(p, in); break; }
            case Wire.TILE: TileSync.got(world(h, w), in); break;
            case Wire.SPAWN: {
                World at = world(h, w);
                Entity e = at == null ? null : MpEntity.read(at, in);
                if (e != null) put(at, e.id, e);
                break;
            }
        }
    }

    static World world(PacketHandler h, World w) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc != null && mc.currentWorld != null ? mc.currentWorld : w;
    }

    public static void put(World w, int id, Entity e) { if (w instanceof WorldClientMP) ((WorldClientMP) w).addEntityToWorld(id, e); }
    public static void drop(World w, int id) { if (w instanceof WorldClientMP) ((WorldClientMP) w).removeEntityFromWorld(id); }
}
