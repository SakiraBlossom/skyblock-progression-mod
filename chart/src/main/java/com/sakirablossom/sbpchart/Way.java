package com.sakirablossom.sbpchart;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Finds a way to walk to a known place, a little at a time. It knows steps, slabs and carpets, open and closed doors, drops, ladders and vines,
 * swimming, and small jumps. A way only ever goes where you can go yourself: where nothing leads on, it ends there, and nothing is drawn through walls.
 */
final class Way {
	private static final int MAX = 60_000, FALL = 24;
	/** What fills a block, seen by somebody who walks. Up to GATE you can be in it; HIGH is only at the very top (a trapdoor under a ceiling), so your head fits under it. */
	private static final int AIR = 0, WATER = 1, CLIMB = 2, LOW = 3, GATE = 4, HIGH = 5, SOLID = 6, TALL = 7, AWAY = 8;

	/** What is known of the blocks. It is kept for some seconds, so that a second search near the first one costs next to nothing. */
	private static final Long2IntOpenHashMap BLOCKS = new Long2IntOpenHashMap();
	private static ClientLevel blocksOf;
	private static long blocksAt;
	private static void fresh(ClientLevel level) {
		long now = System.currentTimeMillis();
		if (level == blocksOf && now - blocksAt < 8000 && BLOCKS.size() < 600_000) return;
		BLOCKS.clear(); BLOCKS.defaultReturnValue(-1); blocksOf = level; blocksAt = now;
	}

	/** For the tests: as if nothing had been looked at yet. */
	static void forget() { blocksOf = null; }

	/** One place to stand, and the cheapest way to it so far. */
	static final class Cell {
		final int x, y, z, kind;
		/** How high your feet are here. */
		final double floor;
		double cost = Double.MAX_VALUE;
		Cell came;
		Cell(int x, int y, int z, int kind, double floor) { this.x = x; this.y = y; this.z = z; this.kind = kind; this.floor = floor; }
		boolean floats() { return kind == WATER || kind == CLIMB; }
	}
	private record Node(Cell cell, double cost, double guess) {}

	/** How many blocks up you can jump right now: 1.25 without any boost. */
	static double strength = 1.25;
	static double strength(net.minecraft.world.entity.LivingEntity me) {
		double v = me.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH) + me.getJumpBoostPower(), g = Math.max(.01, me.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY)), h = 0;
		for (int i = 0; i < 200 && v > 0; i++) { h += v; v = (v - g) * .98; }
		return h;
	}

	private final ClientLevel level;
	/** The highest step this search takes with a jump. */
	private final double high = Math.clamp(strength - .05, 1.2, 9);
	final BlockPos goal;
	/** We only know where the goal is, not how high. */
	private final boolean flat;
	private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap<>();
	private final PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::guess));
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private Cell best, seen;
	private double bestLeft = Double.MAX_VALUE, seenLeft = Double.MAX_VALUE;
	private int seenAt, besideAt;
	private Cell beside;
	int looked;
	boolean reached, done;

	// for a short way back onto a way we already have
	private List<Cell> old;
	private Long2IntOpenHashMap onto;
	private double[] rest;
	private double joinBest = Double.MAX_VALUE, joinCost;
	private int joinAt = -1;

	Way(ClientLevel level, BlockPos from, BlockPos goal, boolean flat) {
		this.level = level; this.goal = goal; this.flat = flat;
		fresh(level);
		Cell start = null;
		for (int i = -1; i < 8 && start == null; i++) if (stand(from.getX(), from.getY() - i, from.getZ()) && (i >= 0 || !stand(from.getX(), from.getY(), from.getZ()))) start = cell(from.getX(), from.getY() - i, from.getZ());      // in a jump: the ground under you
		for (int d = 0; d < 9 && start == null; d++) if (stand(from.getX() + d % 3 - 1, from.getY(), from.getZ() + d / 3 - 1)) start = cell(from.getX() + d % 3 - 1, from.getY(), from.getZ() + d / 3 - 1);                          // on the edge of a block
		if (start == null) { done = true; return; }
		start.cost = 0;
		open.add(new Node(start, 0, 0));
	}

	/** You left the way: the quickest walk back onto it, or on to a later part of it. */
	static Way back(ClientLevel level, BlockPos from, Way way, List<Cell> old, int next) {
		Way w = new Way(level, from, way.goal, way.flat);
		w.old = old;
		w.onto = new Long2IntOpenHashMap(old.size() * 2); w.onto.defaultReturnValue(-1);
		w.rest = new double[old.size()];
		for (int i = old.size() - 2; i >= 0; i--) w.rest[i] = w.rest[i + 1] + far(old.get(i), old.get(i + 1));
		for (int i = Math.max(0, next - 30); i < old.size(); i++) w.onto.put(BlockPos.asLong(old.get(i).x, old.get(i).y, old.get(i).z), i);
		return w;
	}
	static double far(Cell a, Cell b) { double x = a.x - b.x, y = a.floor - b.floor, z = a.z - b.z; return Math.sqrt(x * x + y * y + z * z); }
	static double length(List<Cell> l, int from) { double all = 0; for (int i = Math.max(0, from); i + 1 < l.size(); i++) all += far(l.get(i), l.get(i + 1)); return all; }

	// ---------- the blocks ----------

	/** Kind, "small" (a lantern, a pot, a head: you could stand on it, but nobody walks there), the side where something hangs on the wall or stands
	 *  upright (a shelf, an open door or trapdoor: 1 north, 2 south, 3 west, 4 east) and height of the top in hundredths, in one number. */
	private int block(int x, int y, int z) {
		long key = BlockPos.asLong(x, y, z);
		int b = BLOCKS.get(key);
		if (b >= 0) return b;
		pos.set(x, y, z);
		if (!level.hasChunkAt(pos)) return AWAY;
		var state = level.getBlockState(pos);
		int kind, top = 0, small = 0, side = 0;
		boolean opens = state.hasProperty(BlockStateProperties.OPEN), isOpen = opens && state.getValue(BlockStateProperties.OPEN);
		if (state.isAir()) kind = AIR;
		else if (state.is(BlockTags.CLIMBABLE)) kind = CLIMB;
		else if (opens && !isOpen && state.is(BlockTags.WOODEN_DOORS)) kind = GATE;                // closed trapdoors and fence gates cannot be opened on Hypixel: those are walls
		else {
			var shape = state.getCollisionShape(level, pos);
			if (shape.isEmpty()) kind = state.getFluidState().isEmpty() ? AIR : state.getFluidState().is(FluidTags.LAVA) ? AWAY : WATER;
			else {
				double max = shape.max(Direction.Axis.Y), min = shape.min(Direction.Axis.Y);
				top = (int) Math.round(max * 100);
				kind = max <= .2 ? LOW : min >= .8 ? HIGH : max > 1 ? TALL : SOLID;
				if (kind == SOLID || kind == TALL) {                                // hangs on one side only (a shelf, an open door, an upright trapdoor): there is room to walk past it, but not through that side
					side = shape.max(Direction.Axis.Z) <= .4 ? 1 : shape.min(Direction.Axis.Z) >= .6 ? 2 : shape.max(Direction.Axis.X) <= .4 ? 3 : shape.min(Direction.Axis.X) >= .6 ? 4 : 0;
					if (side != 0) { kind = AIR; top = 0; }
				}
				if (side == 0) small = shape.max(Direction.Axis.X) - shape.min(Direction.Axis.X) < .9 || shape.max(Direction.Axis.Z) - shape.min(Direction.Axis.Z) < .9 ? 1 : 0;
			}
		}
		b = kind | small << 4 | side << 5 | top << 8;
		BLOCKS.put(key, b);
		return b;
	}
	private int side(int x, int y, int z) { return block(x, y, z) >> 5 & 7; }
	/** Is there a thin wall between this place and the next one, for your feet or your head? */
	private boolean shut(int x, int y, int z, int dx, int dz) {
		if (dx != 0 && dz != 0) return shut(x, y, z, dx, 0) || shut(x, y, z, 0, dz) || shut(x + dx, y, z, 0, dz) || shut(x, y, z + dz, dx, 0);
		int here = dz < 0 ? 1 : dz > 0 ? 2 : dx < 0 ? 3 : 4, there = dz < 0 ? 2 : dz > 0 ? 1 : dx < 0 ? 4 : 3;
		return side(x, y, z) == here || side(x, y + 1, z) == here || side(x + dx, y, z + dz) == there || side(x + dx, y + 1, z + dz) == there;
	}
	private int kind(int x, int y, int z) { return block(x, y, z) & 15; }
	private boolean head(int x, int y, int z) { int k = kind(x, y, z); return k <= CLIMB || k == GATE || k == HIGH; }
	private boolean free(int x, int y, int z) {
		if (kind(x, y, z) > GATE || !head(x, y + 1, z)) return false;
		int a = side(x, y, z), b = side(x, y + 1, z);
		return a == 0 || b == 0 || a == b || (a + 1) / 2 != (b + 1) / 2;             // one thing at your feet and one at your head on opposite walls: too narrow
	}
	private boolean holds(int x, int y, int z) { int k = kind(x, y, z); return k == SOLID || k == HIGH || k == TALL; }
	private boolean stand(int x, int y, int z) {
		if (!free(x, y, z)) return false;
		int k = kind(x, y, z);
		return k == WATER || k == CLIMB || k == LOW || holds(x, y - 1, z);
	}
	private Cell cell(int x, int y, int z) {
		long key = BlockPos.asLong(x, y, z);
		Cell c = cells.get(key);
		if (c == null) {
			int b = block(x, y, z), k = b & 15;
			cells.put(key, c = new Cell(x, y, z, k, k == LOW ? y + (b >> 8) / 100.0 : k == WATER || k == CLIMB || !holds(x, y - 1, z) ? y : y - 1 + (block(x, y - 1, z) >> 8) / 100.0));
		}
		return c;
	}

	// ---------- the search ----------

	private double left(Cell c) { double x = c.x - goal.getX(), y = flat ? 0 : c.y - goal.getY(), z = c.z - goal.getZ(); return Math.sqrt(x * x + y * y + z * z); }
	/** How good a place is as the end of a way that does not reach the goal: right above the goal, on another floor, nobody gets on. */
	private double near(Cell c) { double x = c.x - goal.getX(), y = flat ? 0 : c.y - goal.getY(), z = c.z - goal.getZ(); y *= y > 1 ? 3 : 1.5; return Math.sqrt(x * x + y * y + z * z); }
	/** Nothing is between somebody who stands here and the goal. */
	private boolean sees(Cell c) {
		Vec3 eye = new Vec3(c.x + .5, c.floor + 1.5, c.z + .5), at = new Vec3(goal.getX() + .5, goal.getY() + .5, goal.getZ() + .5);
		var me = Minecraft.getInstance().player;
		var hit = level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, me));
		return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(at) < .8;
	}

	/** Goes on for at most this many billionths of a second. True when it is finished. */
	boolean go(long nanos) {
		if (done) return true;
		long end = System.nanoTime() + nanos;
		while (!open.isEmpty() && looked < (old != null ? 6000 : high > 1.45 ? MAX / 2 : MAX)) {
			Node n = open.poll();
			Cell c = n.cell();
			if (n.cost() > c.cost) continue;
			looked++;
			if (old != null) {
				int k = onto.get(BlockPos.asLong(c.x, c.y, c.z));
				if (k >= 0 && c.cost + rest[k] < joinBest) { joinBest = c.cost + rest[k]; joinCost = c.cost; joinAt = k; best = c; }
				if (joinAt >= 0 && n.cost() > joinCost + 5) break;
			} else {
				double left = left(c), near = near(c);
				if (near < bestLeft) { bestLeft = near; best = c; }
				if (left < (flat ? 2.5 : 1.6) && (flat || left < 1.1 || sees(c))) { reached = true; best = c; break; }
				if (!flat && left < 4.3 && left < seenLeft && sees(c)) { if (seen == null) seenAt = looked; seen = c; seenLeft = left; }       // near enough to talk to somebody behind a counter
				if (seen != null && looked - seenAt > 500) break;
				if (!flat && left < 2.6 && Math.abs(c.y - goal.getY()) <= 1 && (beside == null || near < near(beside))) { if (beside == null) besideAt = looked; beside = c; }      // an arm's length away, but something is in between (a fence, a bush)
				if (beside != null && looked - besideAt > 12_000) break;
			}
			around(c);
			if ((looked & 15) == 0 && System.nanoTime() > end) return false;
		}
		if (!reached && seen != null) { reached = true; best = seen; }
		if (!reached && beside != null) { reached = true; best = beside; }
		return done = true;
	}

	private void around(Cell c) {
		boolean firm = !c.floats();
		if (!firm) {                                                               // up and down a ladder or in water
			if (free(c.x, c.y + 1, c.z) && (kind(c.x, c.y + 1, c.z) == WATER || kind(c.x, c.y + 1, c.z) == CLIMB)) reach(c, c.x, c.y + 1, c.z, 1.3);
			if (stand(c.x, c.y - 1, c.z)) reach(c, c.x, c.y - 1, c.z, 1);
		} else {
			if (kind(c.x, c.y - 1, c.z) == CLIMB) reach(c, c.x, c.y - 1, c.z, 1);
			if (ladder(c, c.x, c.z)) reach(c, c.x, c.y + 1, c.z, 2.5);
		}
		boolean room = firm && head(c.x, c.y + 2, c.z);                            // nothing right over your head: you can jump here
		for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
			if (dx == 0 && dz == 0) continue;
			int x = c.x + dx, y = c.y, z = c.z + dz;
			boolean diagonal = dx != 0 && dz != 0;
			if (diagonal && (!free(x, y, c.z) || !free(c.x, y, z))) continue;
			boolean shut = shut(c.x, y, c.z, dx, dz), clear = room && free(x, y + 1, z) && !shut(c.x, y + 1, c.z, dx, dz), rail = shut && clear && !diagonal;      // a railing of upright trapdoors: you can jump over it
			double step = (diagonal ? 1.41 : 1) + (rail ? 6 : 0);
			if (room && !diagonal && !shut(c.x, y + 1, c.z, dx, dz) && ladder(c, x, z)) reach(c, x, y + 1, z, 3.5);
			if (stand(x, y, z)) { if ((!shut || rail) && cell(x, y, z).floor - c.floor <= 1.2) reach(c, x, y, z, step); continue; }
			if (!diagonal && holds(x, y, z) && kind(x, y, z) != TALL && stand(x, y + 1, z) && head(c.x, y + 2, c.z) && !shut(c.x, y + 1, c.z, dx, dz)) {
				double up = cell(x, y + 1, z).floor - c.floor;
				if (up <= 1.2 || !firm) { reach(c, x, y + 1, z, step + (up > .6 ? .4 : 0)); continue; }
			}
			if (shut && !rail || !free(x, y, z)) continue;
			int drop = 0; boolean air = true;
			for (int d = 1; d <= (diagonal ? 3 : FALL); d++) {                       // over an edge: a long drop costs a lot, so stairs nearby are the better way
				if (stand(x, y - d, z)) { drop = d; reach(c, x, y - d, z, step + d * .4 + (d > 3 && kind(x, y - d, z) != WATER ? (d - 3) * 2.5 : 0)); break; }
				if (kind(x, y - d, z) > GATE) { air = false; break; }
			}
			if (clear) { risk = drop == 0 && air && bottomless(level, x, y - 1, z) ? 32 : 0; leap(c, dx, dz, diagonal, drop == 1); risk = 0; }       // over the void only when there is no other way within reason
		}
		if (room && high > 1.45) spring(c);
	}
	/** A ladder or vine that starts one block above your feet: you jump and hold on to it. */
	private boolean ladder(Cell c, int x, int z) { return kind(x, c.y + 1, z) == CLIMB && c.y + 1 - c.floor <= 1.2 && free(x, c.y + 1, z); }

	/** A jump over a gap: straight ahead, around a corner or slanting, onto the same height, one higher or some lower. It costs more than walking, so it is only taken where there is no easier way. */
	private void leap(Cell c, int dx, int dz, boolean diagonal, boolean ditch) {
		int y = c.y, x = c.x + dx, z = c.z + dz;
		if (kind(x, y, z) == TALL) return;
		if (diagonal) {
			int tx = x + dx, tz = z + dz;
			if (free(tx, y + 1, tz) && free(x, y + 1, c.z) && free(c.x, y + 1, z) && free(tx, y + 1, z) && free(x, y + 1, tz)) land(c, tx, tz, 9, ditch, true);
			return;
		}
		for (int far = 2; far <= 4; far++) {
			int px = x, pz = z;
			x = c.x + dx * far; z = c.z + dz * far;
			double cost = far == 2 ? 7 : far == 3 ? 8.5 : 14;
			if (far < 4) for (int q = -1; q <= 1; q += 2) {                          // from the side of some stairs up into a hole in the wall
				int tx = x + q * dz, tz = z + q * dx;
				if (!free(tx, y + 1, tz)) continue;
				if (over(px, y + 1, pz, x, z) && !shut(x, y + 1, z, tx - x, tz - z) || over(px, y + 1, pz, tx - dx, tz - dz) && !shut(tx - dx, y + 1, tz - dz, dx, dz)) land(c, tx, tz, cost + 1, ditch, true);
			}
			if (!free(x, y + 1, z) || shut(px, y + 1, pz, dx, dz) || land(c, x, z, cost, ditch, far < 4) || kind(x, y, z) == TALL) break;
		}
	}
	/** Can you fly on into this place? A fence below is higher than it looks. */
	private boolean over(int x, int y, int z, int toX, int toZ) { return free(toX, y, toZ) && kind(toX, y - 1, toZ) != TALL && !shut(x, y, z, toX - x, toZ - z); }
	/** Nothing below this place but the void: who misses the jump dies. */
	static boolean bottomless(ClientLevel level, int x, int y, int z) {
		var chunk = level.getChunk(x >> 4, z >> 4);
		var p = new BlockPos.MutableBlockPos(x, y, z);
		for (int h = y; h >= level.getMinY(); h--) if (!chunk.getBlockState(p.setY(h)).isAir()) return false;
		return true;
	}
	/** Does a jump from here to there go over the void? */
	static boolean overVoid(ClientLevel level, Cell a, Cell b) {
		int n = Math.max(Math.abs(b.x - a.x), Math.abs(b.z - a.z));
		if (n < 2 || a.floats()) return false;
		for (int i = 1; i < n; i++) if (bottomless(level, Math.round(a.x + (b.x - a.x) * i / (float) n), Math.min(a.y, b.y) - 1, Math.round(a.z + (b.z - a.z) * i / (float) n))) return true;
		return false;
	}
	/** Where a jump ends in this column. False when you could fly on over it. */
	private boolean land(Cell c, int x, int z, double cost, boolean ditch, boolean up) {
		int y = c.y;
		if ((block(x, y, z) >> 4 & 1) != 0) return true;                             // a fence post, a lantern: nobody aims at that
		if (stand(x, y + 1, z)) {
			if (up && kind(x, y + 1, z) != WATER && cell(x, y + 1, z).floor - c.floor <= 1.2) reach(c, x, y + 1, z, cost + 1);
			return true;
		}
		if (!free(x, y, z)) return true;
		if (ditch) return false;                                                     // only one block deep: you walk through it
		for (int d = 0; d < 6; d++) {
			if (stand(x, y - d, z)) { if (kind(x, y - d, z) != WATER) reach(c, x, y - d, z, cost + d * .4); return d < 2; }
			if (kind(x, y - d - 1, z) > GATE) break;
		}
		return false;
	}
	/** With a jump boost: straight up beside a wall and onto it, or onto something up to three blocks away. First it looks whether there is ground at all: mostly there is only air. */
	private void spring(Cell c) {
		for (int r = 1; r <= high + 1 && head(c.x, c.y + r + 1, c.z); r++) {
			int y = c.y + r;
			for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
				int ax = Math.abs(dx), az = Math.abs(dz), far = Math.max(ax, az), side = Math.min(ax, az);
				if (far == 0 || side > 1 || far == 3 && side > 0) continue;
				int x = c.x + dx, z = c.z + dz, k = kind(x, y, z);
				if (k != LOW && k != CLIMB && !holds(x, y - 1, z)) continue;
				int sx = Integer.signum(dx), sz = Integer.signum(dz);
				if (far == 1 && side == 1 ? free(x, y, c.z) && free(c.x, y, z) && !shut(c.x, y, c.z, dx, dz) : flies(c.x, y, c.z, x, z, ax >= az ? sx : 0, ax >= az ? 0 : sz)) onto(c, x, y, z, 4 + r + far + side);
			}
		}
	}
	/** Straight on through the air, and the last step to the side where the place is beside the line. */
	private boolean flies(int x, int y, int z, int toX, int toZ, int dx, int dz) {
		while (dx != 0 ? x != toX : z != toZ) { if (!over(x, y, z, x + dx, z + dz)) return false; x += dx; z += dz; }
		return x == toX && z == toZ || over(x, y, z, toX, toZ);
	}
	private boolean onto(Cell c, int x, int y, int z, double cost) {
		if (!stand(x, y, z)) return false;
		double up = cell(x, y, z).floor - c.floor;
		if (up > 1.2 && up <= high && kind(x, y, z) != WATER && (block(x, y - 1, z) >> 4 & 1) == 0) reach(c, x, y, z, cost);
		return true;
	}
	private double risk;
	private void reach(Cell from, int x, int y, int z, double step) {
		Cell c = cell(x, y, z);
		double k = from.cost + step + risk + (c.kind == WATER ? 3 : c.kind == GATE ? 1 : 0);
		if (!c.floats() && c.kind != LOW && (block(x, y - 1, z) >> 4 & 1) != 0) k += 4;             // on top of a lantern or a fence: only when nothing else leads there
		if (k >= c.cost) return;
		c.cost = k;
		c.came = from;
		open.add(new Node(c, k, old != null ? k : k + left(c) * 1.15));
	}

	/** For the path note: what this place is for the search. */
	String note(BlockPos p) { int x = p.getX(), y = p.getY(), z = p.getZ(); return (stand(x, y, z) ? "stands" : free(x, y, z) ? "free, no floor" : "BLOCKED") + " [under " + kind(x, y - 1, z) + " feet " + kind(x, y, z) + " head " + kind(x, y + 1, z) + " above " + kind(x, y + 2, z) + "]"; }
	/** For the path note: does the search know this step? */
	String step(BlockPos a, BlockPos b) {
		if (!stand(a.getX(), a.getY(), a.getZ())) return ", step from a place it does not know";
		Way w = new Way(level, a, b, false); w.cells.clear(); w.open.clear(); w.done = false;
		Cell c = w.cell(a.getX(), a.getY(), a.getZ()); c.cost = 0; w.around(c);
		Cell t = w.cells.get(b.asLong());
		return t != null && t.came == c ? ", knows this step" : ", DOES NOT KNOW THIS STEP" + (shut(a.getX(), a.getY(), a.getZ(), Integer.signum(b.getX() - a.getX()), Integer.signum(b.getZ() - a.getZ())) ? " (thin wall)" : "");
	}

	/** Can the next places of this way still be stood on? Not when a door shut or a stair is gone. Places that are not loaded count as fine. */
	static boolean still(ClientLevel level, List<Cell> way, int from) {
		Way w = new Way(level, BlockPos.ZERO, BlockPos.ZERO, false);
		for (int i = Math.max(0, from); i < Math.min(way.size(), from + 60); i++) {
			Cell c = way.get(i);
			if (w.block(c.x, c.y, c.z) != AWAY && w.block(c.x, c.y - 1, c.z) != AWAY && !w.stand(c.x, c.y, c.z)) return false;
		}
		return true;
	}

	boolean joined() { return joinAt >= 0; }
	/** The places of the way, as far as it is known. */
	List<Cell> cells() {
		List<Cell> out = new ArrayList<>();
		for (Cell c = best; c != null; c = c.came) out.add(c);
		Collections.reverse(out);
		if (old != null && joinAt >= 0) for (int i = joinAt + 1; i < old.size(); i++) out.add(old.get(i));
		return out;
	}
	/** Is the end of this way a place from where you see the goal? */
	boolean open(List<Cell> way) { return !flat && !way.isEmpty() && left(way.getLast()) < 5 && sees(way.getLast()); }

	// ---------- from places to a line ----------

	/** Can you walk straight from the middle of one place to the middle of the other, all on one height? */
	private boolean straight(Cell a, Cell b) {
		double far = Math.hypot(b.x - a.x, b.z - a.z);
		int n = (int) Math.ceil(far * 4);
		for (int i = 0; i <= n; i++) {
			double x = a.x + .5 + (b.x - a.x) * (double) i / n, z = a.z + .5 + (b.z - a.z) * (double) i / n;
			for (int k = 0; k < 4; k++) {
				int bx = (int) Math.floor(x + (k % 2 == 0 ? -.32 : .32)), bz = (int) Math.floor(z + (k < 2 ? -.32 : .32));
				if (!stand(bx, a.y, bz) || Math.abs(cell(bx, a.y, bz).floor - a.floor) > .11 || cell(bx, a.y, bz).floats() || side(bx, a.y, bz) != 0 || side(bx, a.y + 1, bz) != 0) return false;
			}
		}
		return true;
	}
	/** Does something upright stand in the way of a jump between these two, at the height of your feet? */
	private boolean fence(Cell a, Cell b) {
		int x = a.x, z = a.z;
		for (int i = 0; i < 6 && (x != b.x || z != b.z); i++) {
			int dx = Integer.signum(b.x - x), dz = Integer.signum(b.z - z);
			if (dx != 0 && dz != 0) { if (Math.abs(b.x - x) >= Math.abs(b.z - z)) dz = 0; else dx = 0; }
			if (shut(x, a.y, z, dx, dz)) return true;
			x += dx; z += dz;
		}
		return false;
	}
	/** Do you jump over a railing between these two? */
	private boolean rail(Cell a, Cell b) { return !a.floats() && b.y <= a.y && Math.abs(a.x - b.x) + Math.abs(a.z - b.z) == 1 && shut(a.x, a.y, a.z, b.x - a.x, b.z - a.z); }
	private static double[] middle(Cell c) { return new double[]{c.x + .5, c.floor + (c.floats() ? .5 : 0), c.z + .5}; }
	private static double[] between(Cell a, Cell b, double k, double y) { return new double[]{a.x + .5 + (b.x - a.x) * k, y, a.z + .5 + (b.z - a.z) * k}; }

	/** The way as a line that lies on the ground: straight where you can walk straight, over the edges of steps and never through them, with soft corners. */
	List<double[]> line(List<Cell> way) {
		List<double[]> out = new ArrayList<>();
		if (way.isEmpty()) return out;
		fresh(level);
		out.add(middle(way.getFirst()));
		int n = way.size(), i = 0;
		while (i < n - 1) {
			Cell a = way.get(i), b = way.get(i + 1);
			boolean rail = rail(a, b), even = !rail && Math.abs(a.floor - b.floor) <= .11 && !a.floats() && !b.floats() && Math.abs(a.x - b.x) <= 1 && Math.abs(a.z - b.z) <= 1;
			if (even) {
				int j = i + 1;
				for (int k = i + 2; k < n && k - i <= 28; k++) {
					Cell c = way.get(k);
					if (c.y != a.y || Math.abs(c.floor - a.floor) > .11 || c.floats() || !straight(a, c)) break;
					j = k;
				}
				out.add(middle(way.get(j)));
				i = j;
				continue;
			}
			double up = b.floor - a.floor;
			int dx = Integer.signum(b.x - a.x), dz = Integer.signum(b.z - a.z), far = Math.max(Math.abs(b.x - a.x), Math.abs(b.z - a.z));
			if (far > 1 || rail || up > 1.3 && !a.floats() && !b.floats()) {                                                        // a jump
				boolean fence = far > 1 && fence(a, b);                                                                           // upright trapdoors on the way: over them
				double top = Math.max(a.floor, b.floor) + (up > 1.3 ? .5 : rail || fence ? 1.15 : .7);
				if (fence) out.add(new double[]{a.x + .5 + dx * .28, top, a.z + .5 + dz * .28});
				if (up > 1.3) out.add(new double[]{a.x + .5 + dx * .2, top, a.z + .5 + dz * .2});
				if (far > 1 && dx != 0 && dz != 0 && Math.abs(b.x - a.x) != Math.abs(b.z - a.z)) {                                   // around a corner
					boolean wide = Math.abs(b.x - a.x) > 1;
					int cx = wide ? b.x : a.x, cz = wide ? a.z : b.z, y = (int) Math.floor(Math.max(a.floor, b.floor) + .01);
					if (!free(cx, y, cz)) { cx = wide ? b.x - dx : b.x; cz = wide ? b.z : b.z - dz; }
					if (up <= 1.3) out.add(new double[]{(a.x + cx) / 2.0 + .5, top, (a.z + cz) / 2.0 + .5});
					out.add(new double[]{cx + .5, top, cz + .5});
				} else if (rail) { out.add(between(a, b, .22, top)); out.add(between(a, b, .78, top)); }
				else if (up <= 1.3) out.add(between(a, b, .5, top + .2));
				if (up < -1.2 || up > 1.3 || fence) out.add(new double[]{b.x + .5 - (fence ? dx * .28 : 0), up > 0 || fence ? top : a.floor + .3, b.z + .5 - (fence ? dz * .28 : 0)});
				out.add(middle(b));
			}
			else if (far == 0 || a.floats() || b.floats()) {
				if (far > 0 && Math.abs(up) > .2) out.add(up > 0 ? between(a, b, .4, b.floor + .1) : between(a, b, .62, a.floor + .1));
				out.add(middle(b));
			} else {
				Cell c = i + 2 < n ? way.get(i + 2) : null;
				boolean on = c != null && !c.floats() && c.x - b.x == dx && c.z - b.z == dz && Math.signum(c.floor - b.floor) == Math.signum(up) && Math.abs(c.floor - b.floor) > .11 && Math.abs(c.floor - b.floor) <= 1.1 && Math.abs(up) <= 1.1;
				if (up > 0) out.add(between(a, b, .4, b.floor)); else { out.add(between(a, b, .6, a.floor)); if (up < -1.2) out.add(between(a, b, .64, b.floor + .4)); }
				if (!on) out.add(middle(b));                                         // on stairs the line runs from edge to edge
			}
			i++;
		}
		return soft(out);
	}
	/** Rounds the corners a little; never by more than a third of a block, so the line keeps clear of walls. */
	private static List<double[]> soft(List<double[]> in) {
		List<double[]> out = new ArrayList<>();
		for (int i = 0; i < in.size(); i++) {
			double[] p = in.get(i);
			if (i == 0 || i == in.size() - 1) { out.add(p); continue; }
			double[] a = in.get(i - 1), b = in.get(i + 1);
			double la = dist(a, p), lb = dist(p, b);
			if (la < .01 || lb < .01) continue;
			double dot = ((p[0] - a[0]) * (b[0] - p[0]) + (p[1] - a[1]) * (b[1] - p[1]) + (p[2] - a[2]) * (b[2] - p[2])) / la / lb;
			if (dot > .985 || Math.abs(p[1] - a[1]) > .15 || Math.abs(p[1] - b[1]) > .15) { out.add(p); continue; }
			double ka = Math.min(.34, la / 3) / la, kb = Math.min(.34, lb / 3) / lb;
			double[] s = {p[0] + (a[0] - p[0]) * ka, p[1] + (a[1] - p[1]) * ka, p[2] + (a[2] - p[2]) * ka}, e = {p[0] + (b[0] - p[0]) * kb, p[1] + (b[1] - p[1]) * kb, p[2] + (b[2] - p[2]) * kb};
			out.add(s);
			out.add(new double[]{(s[0] + e[0] + 2 * p[0]) / 4, (s[1] + e[1] + 2 * p[1]) / 4, (s[2] + e[2] + 2 * p[2]) / 4});
			out.add(e);
		}
		return out;
	}
	static double dist(double[] a, double[] b) { double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return Math.sqrt(x * x + y * y + z * z); }

	/** For the tests: how many points of the line, a tenth of a block apart, are inside of something solid. */
	static int inside(ClientLevel level, List<double[]> line, double lift) {
		int bad = 0;
		for (int i = 0; i + 1 < line.size(); i++) {
			double[] a = line.get(i), b = line.get(i + 1);
			int n = (int) Math.ceil(dist(a, b) * 10);
			for (int k = 0; k <= n; k++) {
				double x = a[0] + (b[0] - a[0]) * k / Math.max(1, n), y = a[1] + (b[1] - a[1]) * k / Math.max(1, n) + lift, z = a[2] + (b[2] - a[2]) * k / Math.max(1, n);
				BlockPos p = BlockPos.containing(x, y, z);
				var state = level.getBlockState(p);
				if (state.is(BlockTags.CLIMBABLE) || state.is(BlockTags.DOORS) || state.is(BlockTags.FENCE_GATES)) continue;
				for (var box : state.getCollisionShape(level, p).toAabbs()) if (box.contains(x - p.getX(), y - p.getY(), z - p.getZ())) { bad++; break; }
			}
		}
		return bad;
	}
}
