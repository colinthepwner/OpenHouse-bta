package openhouse.mod.beta.client;

import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.client.input.PlayerInput;
import net.minecraft.core.entity.player.Player;

public final class SMove {
    public static PlayerInput input(Player p) { return p instanceof PlayerLocal ? ((PlayerLocal) p).input : null; }
    public static void input(Player p, PlayerInput i) { if (p instanceof PlayerLocal && i != null) ((PlayerLocal) p).input = i; }

    public static PlayerInput make() { return openhouse.mod.beta.Beta.server() ? null : new PlayerInput(net.minecraft.client.Minecraft.getMinecraft()); }
    public static PlayerInput make(openhouse.mod.beta.game.GameSettings o) { return new PlayerInput(net.minecraft.client.Minecraft.getMinecraft()); }

    public static boolean told;

    private static final String[] HELD = { "pressedForward", "pressedBackward", "pressedLeft", "pressedRight", "pressedJump" };
    public static boolean[] get_movementKeyStates(PlayerInput i) {
        boolean[] r = new boolean[10];
        for (int k = 0; k < HELD.length; k++) try { java.lang.reflect.Field f = PlayerInput.class.getDeclaredField(HELD[k]); f.setAccessible(true); r[k] = f.getBoolean(i); } catch (ReflectiveOperationException ignored) { }
        r[5] = i.sneak;
        return r;
    }

    public static void updatePlayerMoveState(PlayerInput i, Player p) { i.tick(p); }
    public static void resetKeyState(PlayerInput i) { i.onGameUnfocused(); }
    public static void checkKeyForMovementInput(PlayerInput i, int key, boolean down) { if (!told) i.keyEvent(key, -1, down); told = true; }
}
