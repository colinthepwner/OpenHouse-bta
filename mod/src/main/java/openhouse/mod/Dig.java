package openhouse.mod;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.enums.EnumBlockSoundEffectType;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.HitResult;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.mixin.PlayerControllerAccessor;
import openhouse.mod.voice.VoiceWire;

public final class Dig {
    private Dig() { }

    private static final Map<Long, Float> shown = new HashMap<>();
    private static TilePos sent;
    private static int sent_at, ticks;

    static long key(int x, int y, int z) { return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL); }

    public static void got(byte[] d) {
        if (d.length < 3) return;
        ByteBuffer b = ByteBuffer.wrap(d, 1, d.length - 1);
        int n = b.getShort() & 0xFFFF;
        synchronized (shown) {
            for (int i = 0; i < n && b.remaining() >= 13; i++) {
                int x = b.getInt(), y = b.getInt(), z = b.getInt(), p = b.get() & 0xFF;
                if (p == 0) shown.remove(key(x, y, z)); else shown.put(key(x, y, z), p / 255f);
                if (p > 0 && !said) { said = true; OpenHouseMod.LOG.info("someone is mining near you ({} {} {}): shared mining is on", x, y, z); }
            }
        }
    }
    private static boolean said;

    static float shared(int x, int y, int z) { synchronized (shown) { Float f = shown.get(key(x, y, z)); return f == null ? 0 : f; } }

    static final boolean SAY = Boolean.getBoolean("openhouse.dig.say");
    private static java.lang.reflect.Field[] old_mine;
    static TilePosc mining_of(Object ctl, PlayerControllerAccessor pc) {
        if (openhouse.gate.Gate.copy().isEmpty()) return pc.openhouse$mining();
        try {
            if (old_mine == null) {
                java.lang.reflect.Field[] f = new java.lang.reflect.Field[3];
                String[] n = { "miningX", "miningY", "miningZ" };
                for (int i = 0; i < 3; i++) {
                    for (Class<?> c = ctl.getClass(); c != null && f[i] == null; c = c.getSuperclass())
                        try { f[i] = c.getDeclaredField(n[i]); } catch (NoSuchFieldException ignored) { }
                    if (f[i] == null) { f = new java.lang.reflect.Field[0]; break; }
                    f[i].setAccessible(true);
                }
                old_mine = f;
            }
            if (old_mine.length < 3) return null;
            Object x = old_mine[0].get(ctl), y = old_mine[1].get(ctl), z = old_mine[2].get(ctl);
            if (!(x instanceof Integer) || !(y instanceof Integer) || !(z instanceof Integer)) return null;
            return new TilePos((Integer) x, (Integer) y, (Integer) z);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void tick(Minecraft mc) {
        ticks++;
        if (!(mc.thePlayer instanceof PlayerLocalMultiplayer) || mc.currentWorld == null || !openhouse.mod.voice.Voice.server_has_voice()) {
            sent = null;
            synchronized (shown) { shown.clear(); }
            return;
        }
        PlayerLocalMultiplayer me = (PlayerLocalMultiplayer) mc.thePlayer;
        TilePosc m = null;
        float p = 0;
        PlayerControllerAccessor pc = mc.playerController instanceof PlayerControllerAccessor ? (PlayerControllerAccessor) mc.playerController : null;
        if (pc != null) { m = mining_of(mc.playerController, pc); p = pc.openhouse$progress(); }
        boolean active = m != null && p > 0;
        if (active) {
            TilePos at = new TilePos(m.x(), m.y(), m.z());
            if (!at.equals(sent) || ticks - sent_at >= 4) {
                int side = mc.objectMouseOver instanceof HitResult.Tile && ((HitResult.Tile) mc.objectMouseOver).tilePos.equals(at) ? ((HitResult.Tile) mc.objectMouseOver).side.id : 1;
                send(me, at, side);
                if (SAY) OpenHouseMod.LOG.info("dig told: {} {} {} at {}", at.x, at.y, at.z, p);
                sent = at;
                sent_at = ticks;
            }

            float sh = shared(at.x, at.y, at.z);
            if (sh > p && sh < 1) pc.openhouse$setProgress(sh);
        } else if (sent != null) {
            send(me, sent, 255);

            synchronized (shown) { shown.remove(key(sent.x, sent.y, sent.z)); }
            sent = null;
        }

        if (ticks % 4 != 0) return;
        World w = mc.currentWorld;
        Map<Long, Float> copy;
        synchronized (shown) { copy = new HashMap<>(shown); }
        for (Map.Entry<Long, Float> e : copy.entrySet()) {
            int[] xyz = unkey(e.getKey());
            if (active && xyz[0] == m.x() && xyz[1] == m.y() && xyz[2] == m.z()) continue;
            TilePos at = new TilePos(xyz[0], xyz[1], xyz[2]);
            Block<?> b = w.getBlockType(at);
            if (b == null || b == Blocks.AIR) continue;
            try { if (mc.particleEngine != null) mc.particleEngine.crack(at, Side.fromId(1 + (ticks / 4) % 5)); } catch (Throwable ignored) { }
            try { w.playBlockSoundEffect(null, at.x + 0.5, at.y + 0.5, at.z + 0.5, b, EnumBlockSoundEffectType.DIG); } catch (Throwable ignored) { }
        }
    }

    static int[] unkey(long k) {
        int x = (int) (k >> 38), z = (int) (k << 26 >> 38), y = (int) (k & 0xFFF);
        if (y >= 2048) y -= 4096;
        return new int[] { x, y, z };
    }

    static void send(PlayerLocalMultiplayer me, TilePos at, int side) {
        ByteBuffer b = ByteBuffer.allocate(14);
        b.put(VoiceWire.DIG).putInt(at.x).putInt(at.y).putInt(at.z).put((byte) side);
        try { me.sendQueue.addToSendQueue(new PacketCustomPayload(VoiceWire.CHANNEL, b.array())); } catch (Throwable ignored) { }
    }

    public static void render(Minecraft mc, float pt) {
        Map<Long, Float> copy;
        synchronized (shown) { if (shown.isEmpty()) return; copy = new HashMap<>(shown); }
        World w = mc.currentWorld;
        ICamera cam = mc.activeCamera;
        if (w == null || cam == null) return;
        PlayerControllerAccessor pc = mc.playerController instanceof PlayerControllerAccessor ? (PlayerControllerAccessor) mc.playerController : null;
        TilePosc mine = pc == null || pc.openhouse$progress() <= 0 ? null : mining_of(mc.playerController, pc);
        GLRenderer.pushFrame();
        try {
            TessellatorGeneral t = GLRenderer.getTessellator();
            GLRenderer.enableState(State.BLEND);
            GLRenderer.setBlendFunc(BlendFactor.DST_COLOR, BlendFactor.SRC_COLOR);
            TextureRegistry.worldAtlas.bind();
            GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 0.25F);
            GLRenderer.setPolygonOffset(-3.0F, -3.0F);
            GLRenderer.enableState(State.POLYGON_OFFSET_FILL);
            double cx = cam.getX(pt), cy = cam.getY(pt), cz = cam.getZ(pt);
            for (Map.Entry<Long, Float> e : copy.entrySet()) {
                int[] xyz = unkey(e.getKey());
                if (mine != null && xyz[0] == mine.x() && xyz[1] == mine.y() && xyz[2] == mine.z()) continue;
                TilePos at = new TilePos(xyz[0], xyz[1], xyz[2]);
                double dx = at.x - cx, dy = at.y - cy, dz = at.z - cz;
                if (dx * dx + dy * dy + dz * dz > 64 * 64) continue;
                Block<?> b = w.getBlockType(at);
                if (b == null || b == Blocks.AIR) continue;
                int stage = MathHelper.clamp((int) (e.getValue() * 10.0F), 0, RenderGlobal.breakingAnimation.length - 1);
                t.startDrawingQuads();
                t.setTranslation(-cx, -cy, -cz);
                t.lockColor();
                t.setLightmapCoord2i(15, 0);
                CrackGuard.render(BlockModelDispatcher.getInstance().getDispatch(b), t, w, at, RenderGlobal.breakingAnimation[stage]);
                t.draw();
                t.setTranslation(0.0, 0.0, 0.0);
            }
        } finally {
            GLRenderer.popFrame();
        }
    }
}
