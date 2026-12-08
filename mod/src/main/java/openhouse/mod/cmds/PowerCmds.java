package openhouse.mod.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentTypeInteger;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.builder.ArgumentBuilderRequired;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.BlockLogicCactus;
import net.minecraft.core.block.BlockLogicFire;
import net.minecraft.core.block.BlockLogicFlower;
import net.minecraft.core.block.BlockLogicFluid;
import net.minecraft.core.block.BlockLogicLayerSnow;
import net.minecraft.core.block.BlockLogicSugarcane;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.monster.Enemy;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.joml.primitives.AABBd;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static openhouse.mod.cmds.QolCmds.G;
import static openhouse.mod.cmds.QolCmds.R;
import static openhouse.mod.cmds.QolCmds.W;
import static openhouse.mod.cmds.QolCmds.Y;
import static openhouse.mod.cmds.QolCmds.me;
import static openhouse.mod.cmds.QolCmds.names;

public final class PowerCmds implements net.minecraft.core.net.command.CommandManager.CommandRegistry {

	static final int MAX_R = 32;

	@Override
	public void register(CommandDispatcher<CommandSource> d) {
		grow(d); sponge(d); extinguish(d); thaw(d); butcher(d); clearitems(d);
		repair(d); more(d); jump(d);
	}

	private interface Area { int run(CommandContext<CommandSource> c, int r) throws CommandSyntaxException; }

	private static LiteralCommandNode<CommandSource> area(CommandDispatcher<CommandSource> d, String name, int def, Area f) {
		return d.register(ArgumentBuilderLiteral.<CommandSource>literal(name).requires(CommandSource::hasAdmin)
			.executes(c -> f.run(c, def))
			.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("radius", ArgumentTypeInteger.integer(1, 512))
				.executes(c -> f.run(c, Math.min(MAX_R, c.getArgument("radius", Integer.class))))));
	}

	private interface Visit { boolean at(World w, TilePos p, Block<?> b); }

	private static int sweep(Player pl, int r, int up, int down, Visit v) {
		World w = pl.world;
		int cx = (int) Math.floor(pl.x), cy = (int) Math.floor(pl.y - pl.heightOffset), cz = (int) Math.floor(pl.z);
		int y0 = Math.max(0, cy - down), y1 = Math.min(w.getHeightBlocks() - 1, cy + up);
		int n = 0;
		TilePos p = new TilePos();
		for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) for (int y = y0; y <= y1; y++) {
			p = new TilePos(x, y, z);
			Block<?> b = w.getBlockType(p);
			if (b == null || b == Blocks.AIR) continue;
			try { if (v.at(w, p, b)) n++; }
			catch (Throwable t) {  }
		}
		return n;
	}

	static boolean logic(Block<?> b, Class<?> c) {
		try { return c.isInstance(b.getLogic()); } catch (Throwable t) { return false; }
	}

	static final int GROW_TICKS = 48;

	private void grow(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = area(d, "grow", 8, (c, r) -> {
			Player p = me(c);
			World w = p.world;
			List<TilePos> plants = new ArrayList<>();
			sweep(p, r, 6, 6, (ww, pos, b) -> {
				if (logic(b, BlockLogicFlower.class) || logic(b, BlockLogicCactus.class) || logic(b, BlockLogicSugarcane.class)) plants.add(pos);
				return false;
			});
			int changed = 0;
			for (TilePos pos : plants) {
				Block<?> before = w.getBlockType(pos);
				int meta = w.getBlockData(pos);
				for (int i = 0; i < GROW_TICKS; i++) {
					Block<?> now = w.getBlockType(pos);
					if (now == null || now == Blocks.AIR) break;
					try { now.updateTick(w, pos, w.rand, true); } catch (Throwable t) { break; }
				}
				if (w.getBlockType(pos) != before || w.getBlockData(pos) != meta) changed++;
			}
			int grass = 0;
			for (int pass = 0; pass < 3; pass++) grass += sweep(p, r, 6, 6, (ww, pos, b) -> spread_grass(ww, pos, b));
			c.getSource().sendMessage(Y + "Grew " + W + changed + Y + " plants" + (grass > 0 ? " and " + W + grass + Y + " grass" : "") + G + " (radius " + r + ")");
			return changed + grass;
		});
		names(d, n, "growth", "bloom", "flourish", "fertilize", "bonemeal");
	}

	private static boolean spread_grass(World w, TilePos pos, Block<?> b) {
		if (b != Blocks.DIRT) return false;
		TilePos above = new TilePos(pos.x(), pos.y() + 1, pos.z());
		Block<?> a = w.getBlockType(above);
		if (a != null && a != Blocks.AIR && a.solid()) return false;
		for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) {
			if (dx == 0 && dz == 0 && dy == 0) continue;
			if (w.getBlockType(new TilePos(pos.x() + dx, pos.y() + dy, pos.z() + dz)) == Blocks.GRASS) {
				w.setBlockTypeNotify(pos, Blocks.GRASS);
				return true;
			}
		}
		return false;
	}

	private void sponge(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = area(d, "sponge", 10, (c, r) -> {
			int k = sweep(me(c), r, r, r, (w, pos, b) -> {
				if (!logic(b, BlockLogicFluid.class)) return false;
				w.setBlockTypeNotify(pos, Blocks.AIR);
				return true;
			});
			c.getSource().sendMessage(k > 0 ? Y + "Soaked up " + W + k + Y + " fluid blocks" + G + " (radius " + r + ")" : G + "No fluids nearby.");
			return k;
		});
		names(d, n, "drain", "dry", "soak", "unflood", "nowater");
	}

	private void extinguish(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = area(d, "extinguish", 16, (c, r) -> {
			Player p = me(c);
			int k = sweep(p, r, r, r, (w, pos, b) -> {
				if (!logic(b, BlockLogicFire.class)) return false;
				w.setBlockTypeNotify(pos, Blocks.AIR);
				return true;
			});
			int burning = 0;
			for (Entity e : near(p, r, e -> e.remainingFireTicks > 0)) { e.remainingFireTicks = 0; burning++; }
			c.getSource().sendMessage(Y + "Put out " + W + k + Y + " fires" + (burning > 0 ? " and " + W + burning + Y + " burning mobs" : "") + G + " (radius " + r + ")");
			return k + burning;
		});
		names(d, n, "ext", "putout", "nofire", "firefight");
	}

	private void thaw(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = area(d, "thaw", 12, (c, r) -> {
			int k = sweep(me(c), r, r, r, (w, pos, b) -> {
				if (logic(b, BlockLogicLayerSnow.class)) { w.setBlockTypeNotify(pos, Blocks.AIR); return true; }
				if (b == Blocks.ICE) { w.setBlockTypeNotify(pos, Blocks.FLUID_WATER_STILL); return true; }
				return false;
			});
			c.getSource().sendMessage(k > 0 ? Y + "Thawed " + W + k + Y + " blocks" + G + " (radius " + r + ")" : G + "Nothing frozen nearby.");
			return k;
		});
		names(d, n, "melt", "unfreeze", "desnow");
	}

	static List<Entity> near(Player p, int r, Predicate<Entity> keep) {
		List<Entity> out = new ArrayList<>();
		AABBd box = new AABBd(p.x - r, p.y - r, p.z - r, p.x + r, p.y + r, p.z + r);
		for (Entity e : p.world.getEntitiesWithinAABB(Entity.class, box)) if (e != p && !(e instanceof Player) && !e.removed && keep.test(e)) out.add(e);
		return out;
	}

	private void butcher(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = area(d, "butcher", 32, (c, r) -> {
			List<Entity> l = near(me(c), r, e -> e instanceof Enemy);
			for (Entity e : l) e.remove();
			c.getSource().sendMessage(l.isEmpty() ? G + "No hostiles nearby." : Y + "Removed " + W + l.size() + Y + " hostile mobs" + G + " (radius " + r + ")");
			return l.size();
		});
		names(d, n, "killmobs", "purge", "clearmobs", "nomobs");
	}

	private void clearitems(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = area(d, "clearitems", 32, (c, r) -> {
			List<Entity> l = near(me(c), r, e -> e instanceof EntityItem);
			for (Entity e : l) e.remove();
			c.getSource().sendMessage(l.isEmpty() ? G + "No dropped items nearby." : Y + "Cleared " + W + l.size() + Y + " dropped items" + G + " (radius " + r + ")");
			return l.size();
		});
		names(d, n, "clearlag", "cleardrops", "killitems", "lagclear");
	}

	private void repair(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("repair").requires(CommandSource::hasAdmin)
			.executes(c -> {
				Player p = me(c);
				ItemStack s = p.inventory.getCurrentItem();
				if (s == null || !s.isItemStackDamageable()) { c.getSource().sendMessage(R + "Hold something that can break."); return 0; }
				if (!s.isItemDamaged()) { c.getSource().sendMessage(G + "Already good as new."); return 0; }
				s.setMetadata(0);
				p.inventory.setChanged();
				c.getSource().sendMessage(Y + "Repaired.");
				return 1;
			})
			.then(ArgumentBuilderLiteral.<CommandSource>literal("all").executes(c -> {
				Player p = me(c);
				int k = 0;
				for (int i = 0; i < p.inventory.getContainerSize(); i++) {
					ItemStack s = p.inventory.getItem(i);
					if (s != null && s.isItemStackDamageable() && s.isItemDamaged()) { s.setMetadata(0); k++; }
				}
				p.inventory.setChanged();
				c.getSource().sendMessage(k > 0 ? Y + "Repaired " + W + k + Y + " items." : G + "Nothing to repair.");
				return k;
			})));
		names(d, n, "fix", "mend");
	}

	private void more(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("more").requires(CommandSource::hasAdmin).executes(c -> {
			Player p = me(c);
			ItemStack s = p.inventory.getCurrentItem();
			if (s == null) { c.getSource().sendMessage(R + "Hold something first."); return 0; }
			s.stackSize = Math.max(1, s.getMaxStackSize());
			p.inventory.setChanged();
			c.getSource().sendMessage(Y + "Topped up to " + W + s.stackSize);
			return 1;
		}));
		names(d, n, "stack", "fillstack", "max");
	}

	private void jump(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("jump").requires(CommandSource::hasAdmin).executes(c -> {
			Player p = me(c);
			World w = p.world;
			double yaw = Math.toRadians(p.yRot), pitch = Math.toRadians(p.xRot);
			double vx = -Math.sin(yaw) * Math.cos(pitch), vy = -Math.sin(pitch), vz = Math.cos(yaw) * Math.cos(pitch);

			Spot f = Spot.of(p);
			double ex = f.x, ey = f.y + 1.62, ez = f.z;
			for (double t = 0.3; t < 160; t += 0.25) {
				int bx = (int) Math.floor(ex + vx * t), by = (int) Math.floor(ey + vy * t), bz = (int) Math.floor(ez + vz * t);
				if (by < 0 || by >= w.getHeightBlocks()) break;
				Block<?> b = w.getBlockType(new TilePos(bx, by, bz));
				if (b == null || b == Blocks.AIR || logic(b, BlockLogicFluid.class) || !b.solid()) continue;

				int y = by + 1;
				while (y < w.getHeightBlocks() - 1 && !(w.isAirBlock(bx, y, bz) && w.isAirBlock(bx, y + 1, bz))) y++;
				BackTracker.leaving(p);
				c.getSource().teleportPlayerToPos(p, bx + 0.5, y, bz + 0.5);
				c.getSource().sendMessage(Y + "Jumped to " + W + bx + ", " + y + ", " + bz);
				return 1;
			}
			c.getSource().sendMessage(R + "Not looking at anything close enough." + G + " (pitch " + Math.round(p.xRot) + ")");
			return 0;
		}));
		names(d, n, "j", "jumpto", "thru", "blink");
	}
}
