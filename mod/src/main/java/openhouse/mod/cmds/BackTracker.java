package openhouse.mod.cmds;

import net.minecraft.core.entity.player.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BackTracker {
	private BackTracker() {}

	public static volatile boolean server_driven;
	static final double JUMP = 10;

	private static final Map<String, Spot> last = new ConcurrentHashMap<>();
	private static final Map<String, Spot> back = new ConcurrentHashMap<>();

	private static final Map<String, Spot> pending = new ConcurrentHashMap<>();

	public static void tick(Player p) {
		if (p.username == null) return;
		Spot now = Spot.of(p);
		Spot prev = last.put(p.username, now);
		QolCmds.afk_tick(p, null);
		if (prev == null || !p.isAlive()) return;
		QolCmds.at_death(p, now);
		if (prev.dist2(now) > JUMP * JUMP) {
			Spot forced = pending.remove(p.username);
			back.put(p.username, forced != null ? forced : prev);
		}
	}

	public static void died(Player p) {
		if (p.username == null) return;
		back.put(p.username, Spot.of(p));
		QolCmds.died(p);
	}

	public static Spot get(Player p) { return back.get(p.username); }

	public static void leaving(Player p) {
		pending.put(p.username, Spot.of(p));
	}

	public static void forget(String user) {
		QolCmds.afk_clear(user);
		last.remove(user);
		pending.remove(user);
	}
}
