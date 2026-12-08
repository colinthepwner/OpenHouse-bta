package openhouse.mod.cmds;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandSource;

public final class Spot {
	public final int dim;
	public final double x, y, z;
	public final float yaw, pitch;

	public boolean pub;

	public String icon;

	public static final String[] ICONS = { "pin", "house", "pick", "wheat", "skull", "star", "flag" };

	public static int icon_id(String s) {
		if (s != null) for (int i = 0; i < ICONS.length; i++) if (ICONS[i].equals(s)) return i;
		return 0;
	}

	public Spot(int dim, double x, double y, double z, float yaw, float pitch) {
		this.dim = dim; this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.pitch = pitch;
	}

	public static Spot of(Player p) {
		return new Spot(p.dimension, p.x, p.y - p.heightOffset, p.z, p.yRot, p.xRot);
	}

	public void send(CommandSource src, Player p) {
		if (p.dimension != dim) src.movePlayerToDimension(p, dim);
		src.teleportPlayerToPosAndRot(p, x, y, z, yaw, pitch);
	}

	public double dist2(Spot o) {
		if (o.dim != dim) return Double.MAX_VALUE;
		double dx = x - o.x, dy = y - o.y, dz = z - o.z;
		return dx * dx + dy * dy + dz * dz;
	}

	public String pretty() {
		return String.format("%d, %d, %d", (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
	}
}
