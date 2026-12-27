package com.sakirablossom.sbpchart;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows the way to the tracked step with a trail of petals. The goal is a known coordinate from the chart, never something
 * found by searching the world. It only draws particles on your own screen; walking is up to you.
 */
final class Guide {
	private static final Pattern COORDS = Pattern.compile("\\((-?[\\d.]+), ?(-?[\\d.]+), ?(-?[\\d.]+)\\)");
	/** Name in the player list -> words the chart uses for the same island. */
	private static final Map<String, String> AREAS = new HashMap<>(Map.of("Hub", "Hub", "The Farming Islands", "The Barn|Mushroom Desert", "The Park", "The Park", "Spider's Den", "Spider's Den", "The End", "The End",
		"Crimson Isle", "Crimson Isle", "Gold Mine", "Gold Mine", "Deep Caverns", "Deep Caverns", "Dwarven Mines", "Dwarven", "Galatea", "Galatea"));
	static { AREAS.put("Crystal Hollows", "Crystal Hollows"); AREAS.put("The Rift", "Rift"); AREAS.put("Jerry's Workshop", "Jerry"); AREAS.put("Backwater Bayou", "Bayou"); AREAS.put("Dungeon Hub", "Dungeon Hub"); AREAS.put("Garden", "Garden"); }
	private static final int SHOWN = 30;

	/** Only used by the automatic screenshots: act as if we were on this island. */
	static String pretend = "";
	/** The points the sparkle runs along, about a block apart; the last ones may be a straight line through the air to a goal that can't be walked to. */
	private static List<double[]> path = List.of();
	private static int tick = 0;
	private static float head = 0;

	private Guide() {}

	static double[] goal(Data.Step s) {
		if (s == null) return null;
		Matcher m = COORDS.matcher((s.where == null ? "" : s.where + " ") + s.note);
		return m.find() ? new double[]{Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3))} : null;
	}

	/** A place the trail can lead to. */
	record Spot(String island, String area, double[] at) {}
	private static final Map<String, List<Spot>> SPOTS = new HashMap<>();

	/** Every place of a step: the coordinates in its text, or the people from our map that the step is about. */
	static List<Spot> spots(Data.Step s) {
		if (s == null) return List.of();
		return SPOTS.computeIfAbsent(s.id, k -> {
			List<Spot> out = new ArrayList<>();
			double[] g = goal(s);
			if (g != null) for (MapScreen.Island i : MapScreen.all()) if (on(s, i.area) && i.has(g[0], g[2])) { out.add(new Spot(i.name, i.area, g)); break; }
			if (g != null && out.isEmpty()) for (var e : AREAS.entrySet()) if (on(s, e.getKey())) { out.add(new Spot(e.getKey(), e.getKey(), g)); break; }
			if (!out.isEmpty()) return out;
			String text = (s.where == null ? "" : s.where + " ") + s.title + " " + s.note;
			int longest = 0;
			for (boolean named : new boolean[]{true, false}) {
				if (!out.isEmpty()) break;
				for (MapScreen.Island i : MapScreen.all()) for (List<Object> n : i.npcs) {
					String name = String.valueOf(n.getFirst());
					if (named ? !name.equals(s.npc) : name.length() < 4 || !on(s, i.area) || !Pattern.compile("\\b" + Pattern.quote(name) + "(?!\\w)").matcher(text).find()) continue;
					if (!named && name.length() < longest) continue;
					if (!named && name.length() > longest) { longest = name.length(); out.clear(); }
					out.add(new Spot(i.name, i.area, new double[]{num(n.get(1)), num(n.get(2)), num(n.get(3))}));
				}
			}
			// nobody to talk to: then the part of the island that the quest names. Only where it is, not how high: the trail takes your own height.
			if (out.isEmpty() && s.place != null) {
				String hay = text + " " + (s.group == null ? "" : s.group);
				for (MapScreen.Island i : MapScreen.all()) {
					if (!on(s, i.area) || i.zones == null) continue;
					int best = 0;
					for (List<Object> z : i.zones) {
						String name = String.valueOf(z.getFirst());
						if (name.length() <= best || !Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(name) + "(?![\\p{L}\\p{N}])").matcher(hay).find()) continue;
						best = name.length();
						out.clear();
						out.add(new Spot(i.name, i.area, new double[]{num(z.get(1)), Double.NaN, num(z.get(2))}));
					}
					if (!out.isEmpty()) break;
				}
			}
			// the same person can stand on several islands; the quest says which one it means
			if (out.size() > 1 && out.stream().anyMatch(p -> on(s, p.area()))) out.removeIf(p -> !on(s, p.area()));
			return out;
		});
	}
	private static double num(Object o) { return ((Number) o).doubleValue(); }
	static Spot here(Data.Step s, String area) { for (Spot p : spots(s)) if (p.area().equals(area)) return p; return null; }

	/** Someone picked on the map page; goes before the tracked step until you arrive. */
	private record Target(String name, String area, double[] at) {}
	private static Target target;
	static void go(String name, String area, double x, double y, double z) { target = new Target(name, area, new double[]{x, y, z}); tick = 0; }
	/** Look for the way again at the next tick: the goal has changed. */
	static void again() { tick = 0; clear(); }
	static void stop() { target = null; clear(); tick = 0; }
	private static void clear() { path = List.of(); search = null; to = null; at = 0; }
	static boolean going(String name) { return target != null && target.name().equals(name); }

	private static String areaNow = "";
	private static long areaSeen;
	/** The island, as the player list says. Looked up twice a second at most: the HUD asks for it in every frame. */
	static String area(Minecraft mc) {
		if (!pretend.isEmpty()) return pretend;
		if (mc.getConnection() == null) return "";
		long now = System.currentTimeMillis();
		if (now - areaSeen < 500 && now >= areaSeen) return areaNow;
		areaSeen = now;
		for (var p : mc.getConnection().getListedOnlinePlayers()) {
			var c = p.getTabListDisplayName();
			String t = c == null ? "" : c.getString();
			if (t.contains("Area: ")) return areaNow = t.replaceAll("\u00A7.", "").replaceFirst("^.*Area: ", "").trim();
		}
		return areaNow = "";
	}

	/** Is the step on the island we are on? */
	static boolean on(Data.Step s, String area) {
		String words = AREAS.get(area);
		return words != null && Pattern.compile("\\b(?:" + words + ")\\b").matcher((s.place == null ? "" : s.place) + " " + s.note).find();
	}

	private static String last = "";
	/** The search that is going on, or null. */
	private static Search search;
	/** Where the way leads to, the world it is in, and whether it can be walked all the way. */
	private static BlockPos to;
	private static ClientLevel world;
	private static boolean whole;
	/** Which point of the path you are at; and where and when the last search began. */
	private static int at, searched;
	private static BlockPos from = BlockPos.ZERO;

	static void tick(Minecraft mc, Data.Step s) {
		String id = s == null ? "" : s.id;
		if (!id.equals(last)) { last = id; again(); Souls.forget(); }      // a new step: the old trail ends right away
		if (mc.level != world) { world = mc.level; clear(); }
		if (mc.level == null || mc.player == null || mc.isPaused() || s == null && target == null) { clear(); return; }
		if (tick++ % 30 == 0) {
			String area = area(mc);
			boolean mapped = target != null && target.area().equals(area);
			Spot spot = here(s, area);
			double[] g = mapped ? target.at() : spot == null ? null : spot.at();
			if (!mapped && Souls.is(s)) {                                    // from soul to soul; only when none is left here, the way leads to Tia
				Souls.Soul soul = Souls.next(s, area, new double[]{mc.player.getX(), mc.player.getY(), mc.player.getZ()});
				if (soul != null) g = soul.at(); else if (!Souls.where(s, area).isEmpty()) g = null;
			}
			boolean flat = g != null && Double.isNaN(g[1]);
			if (flat) g = new double[]{g[0], mc.player.getY(), g[2]};      // a part of the island: we only know where, not how high
			if (mapped && mc.player.distanceToSqr(g[0], g[1], g[2]) < 16) { stop(); Sounds.done(); return; }
			BlockPos goal = g == null ? null : BlockPos.containing(g[0], g[1], g[2]);
			if (goal == null || to == null || goal.getX() != to.getX() || goal.getZ() != to.getZ() || !flat && goal.getY() != to.getY()) clear();
			to = goal;
		}
		if (to == null) return;
		// Look for a way: for a new goal, when you left the way, now and then when it does not reach the goal yet (more of the world may have loaded), and
		// every ten seconds in case a door opened. Only a thousandth of a second in each tick, so that a slow PC does not stutter; the old way stays until then.
		BlockPos me = mc.player.blockPosition();
		if (search == null && (path.isEmpty() || tick % 10 == 0 && (off(me) || !whole && me.distSqr(from) > 64 || tick - searched > 200 || tick < searched))) {
			search = new Search(mc.level, me, to);
			from = me; searched = tick;
		}
		if (search != null) {
			boolean done = search.go(path.isEmpty() ? 3_000_000L : 1_000_000L);
			if (done || path.isEmpty() && search.looked > 3000) { path = search.way(mc.player.getX(), mc.player.getY(), mc.player.getZ()); whole = search.reached(); at = 0; }
			if (done) search = null;
		}
		if (path.isEmpty()) return;
		// a sparkle runs along the way and drops petals behind it
		nearest(mc);
		int left = path.size() - 1 - at;
		if (left >= 2) {
			head += .55f;
			int end = Math.min(SHOWN, left);
			if (head > Math.max(end, 16)) head = 1;                          // on a short way the sparkle rests a moment, or it would become a wall of light
			if (head <= end) for (int i = 0; i < 2; i++) {
				float on = Math.min(at + head + i * .28f, path.size() - 1);
				double[] p = path.get((int) on), q = path.get(Math.min((int) on + 1, path.size() - 1));
				float f = on - (int) on;
				mc.level.addParticle(ParticleTypes.END_ROD, p[0] + (q[0] - p[0]) * f, p[1] + (q[1] - p[1]) * f, p[2] + (q[2] - p[2]) * f, 0, .002, 0);
			}
			if (tick % 3 == 0) {
				double[] p = path.get(Math.min(at + 1 + (int) (Math.random() * SHOWN), path.size() - 1));
				mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, p[0] - .5 + Math.random(), p[1] + .45 + Math.random() * .6, p[2] - .5 + Math.random(), 0, 0, 0);
			}
		}
		// a little fountain of light at the goal
		if (to.closerThan(me, 40)) mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, to.getX() + Math.random(), to.getY() + Math.random() * 2, to.getZ() + Math.random(), 0, 0, 0);
	}

	private static double far(double[] p, BlockPos b) { double x = p[0] - b.getX() - .5, y = p[1] - b.getY() - .35, z = p[2] - b.getZ() - .5; return x * x + y * y + z * z; }
	private static boolean off(BlockPos me) { return far(path.get(Math.min(at, path.size() - 1)), me) > 30; }

	/** Moves "at" to the point of the path that is nearest to you; only a piece of it is looked at, so a way that crosses itself does not jump. */
	private static void nearest(Minecraft mc) {
		BlockPos me = mc.player.blockPosition();
		int best = Math.min(at, path.size() - 1);
		double d = Double.MAX_VALUE;
		for (int i = Math.max(0, at - 12); i < Math.min(path.size(), at + 40); i++) { double n = far(path.get(i), me); if (n < d) { d = n; best = i; } }
		at = best;
	}

	/**
	 * Finds a way to walk, a little at a time. It knows steps up, drops, ladders and vines, and swimming. Where no such way leads on to the goal
	 * (or it is too far to see yet), the rest is a straight line, so there is always something that shows where to go.
	 */
	private static final class Search {
		private static final int MAX = 20_000, FALL = 24;
		private static final byte AIR = 0, WATER = 1, CLIMB = 2, SOLID = 3, TALL = 4, AWAY = 5;
		/** One place: what is there, and the cheapest way to it so far. */
		private static final class Cell { final int x, y, z; final byte kind; double cost = Double.MAX_VALUE; Cell came; Cell(int x, int y, int z, byte kind) { this.x = x; this.y = y; this.z = z; this.kind = kind; } }
		private record Node(Cell cell, double cost, double guess) {}

		private final ClientLevel level;
		private final BlockPos goal;
		private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap<>();
		private final PriorityQueue<Node> open = new PriorityQueue<>(java.util.Comparator.comparingDouble(Node::guess));
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		private Cell best;
		private double bestLeft = Double.MAX_VALUE;
		int looked;

		Search(ClientLevel level, BlockPos from, BlockPos goal) {
			this.level = level; this.goal = goal;
			Cell start = null;
			for (int i = 0; i < 8 && start == null; i++) if (stand(from.getX(), from.getY() - i, from.getZ())) start = cell(from.getX(), from.getY() - i, from.getZ());      // in a jump: the ground under you
			if (start == null) return;
			start.cost = 0;
			open.add(new Node(start, 0, 0));
		}

		private Cell cell(int x, int y, int z) {
			long key = BlockPos.asLong(x, y, z);
			Cell c = cells.get(key);
			if (c == null) cells.put(key, c = new Cell(x, y, z, kind(x, y, z)));
			return c;
		}
		private byte kind(int x, int y, int z) {
			pos.set(x, y, z);
			if (!level.hasChunkAt(pos)) return AWAY;
			var state = level.getBlockState(pos);
			if (state.is(BlockTags.CLIMBABLE)) return CLIMB;
			var shape = state.getCollisionShape(level, pos);
			if (!shape.isEmpty()) return shape.max(Direction.Axis.Y) > 1 ? TALL : SOLID;      // fences and walls: you can walk on them, but not jump up on them
			return state.getFluidState().isEmpty() ? AIR : WATER;
		}
		private boolean pass(int x, int y, int z) { return cell(x, y, z).kind <= CLIMB; }
		private boolean free(int x, int y, int z) { return pass(x, y, z) && pass(x, y + 1, z); }
		private boolean stand(int x, int y, int z) {
			if (!free(x, y, z)) return false;
			byte k = cell(x, y, z).kind, under = cell(x, y - 1, z).kind;
			return k != AIR || under == SOLID || under == TALL;
		}
		private double left(Cell c) { double x = c.x - goal.getX(), y = c.y - goal.getY(), z = c.z - goal.getZ(); return Math.sqrt(x * x + y * y + z * z); }

		/** Goes on for at most this many billionths of a second. True when it is finished. */
		boolean go(long nanos) {
			long end = System.nanoTime() + nanos;
			while (!open.isEmpty() && looked < MAX) {
				Node n = open.poll();
				Cell c = n.cell();
				if (n.cost() > c.cost) continue;
				looked++;
				double left = left(c);
				if (left < bestLeft) { bestLeft = left; best = c; }
				if (left < 2) return true;
				if (c.kind == CLIMB || c.kind == WATER) {                          // up and down a ladder or in water
					if (free(c.x, c.y + 1, c.z) && cell(c.x, c.y + 1, c.z).kind != AIR) reach(c, c.x, c.y + 1, c.z, 1.3);
					if (stand(c.x, c.y - 1, c.z)) reach(c, c.x, c.y - 1, c.z, 1);
				} else if (cell(c.x, c.y - 1, c.z).kind == CLIMB) reach(c, c.x, c.y - 1, c.z, 1);
				for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dz == 0) continue;
					int x = c.x + dx, y = c.y, z = c.z + dz;
					boolean diagonal = dx != 0 && dz != 0;
					if (diagonal && (!free(x, y, c.z) || !free(c.x, y, z))) continue;
					double step = diagonal ? 1.41 : 1;
					if (stand(x, y, z)) { reach(c, x, y, z, step); continue; }
					if (!diagonal && cell(x, y, z).kind == SOLID && stand(x, y + 1, z) && pass(c.x, y + 2, c.z)) { reach(c, x, y + 1, z, step + .4); continue; }
					if (!free(x, y, z)) continue;
					for (int d = 1; d <= (diagonal ? 3 : FALL); d++) {               // over an edge: a long drop costs a lot, so stairs nearby are the better way
						if (stand(x, y - d, z)) { reach(c, x, y - d, z, step + d * .4 + (d > 3 && cell(x, y - d, z).kind != WATER ? (d - 3) * 2.5 : 0)); break; }
						if (!pass(x, y - d, z)) break;
					}
				}
				if ((looked & 15) == 0 && System.nanoTime() > end) return false;
			}
			return true;
		}
		private void reach(Cell from, int x, int y, int z, double step) {
			Cell c = cell(x, y, z);
			double k = from.cost + step + (c.kind == WATER ? 3 : 0);
			if (k >= c.cost) return;
			c.cost = k;
			c.came = from;
			open.add(new Node(c, k, k + left(c) * 1.15));
		}

		boolean reached() { return bestLeft < 2; }

		/** The points of the way as far as it is known, and from its end straight on to the goal when that is near, or when there is no way to speak of. */
		List<double[]> way(double px, double py, double pz) {
			List<Cell> cells = new ArrayList<>();
			for (Cell c = best; c != null; c = c.came) cells.add(c);
			java.util.Collections.reverse(cells);
			List<double[]> out = new ArrayList<>();
			for (int i = 0; i < cells.size(); i++) {
				Cell c = cells.get(i);
				if (i > 0) for (int y = cells.get(i - 1).y; y > c.y + 1; y--) out.add(point(c.x, y, c.z));      // a drop: out over the edge, then straight down
				out.add(point(c.x, c.y, c.z));
			}
			if (reached()) return out;
			double side = best == null ? 0 : Math.hypot(best.x - goal.getX(), best.z - goal.getZ());
			if (out.size() < 4) { out.clear(); out.add(new double[]{px, py + .35, pz}); } else if (side > 16) return out;
			double[] a = out.getLast(), b = {goal.getX() + .5, goal.getY() + .5, goal.getZ() + .5};
			double far = Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
			for (int i = 1, n = (int) Math.ceil(far); i <= Math.min(n, 400); i++) { double f = (double) i / n; out.add(new double[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f}); }
			return out;
		}
		private static double[] point(int x, int y, int z) { return new double[]{x + .5, y + .35, z + .5}; }
	}

	/** For the tests: "how many places looked at, how long all of it takes, the longest tick, reached or not, how far the way's end is from the goal, points". */
	static String test(Minecraft mc, BlockPos goal) {
		Search all = new Search(mc.level, mc.player.blockPosition(), goal);
		long t = System.nanoTime();
		all.go(Long.MAX_VALUE / 2);
		double whole = (System.nanoTime() - t) / 1e6, worst = 0;
		Search bits = new Search(mc.level, mc.player.blockPosition(), goal);
		int ticks = 0;
		for (boolean done = false; !done; ticks++) { t = System.nanoTime(); done = bits.go(1_000_000L); worst = Math.max(worst, (System.nanoTime() - t) / 1e6); }
		List<double[]> way = bits.way(mc.player.getX(), mc.player.getY(), mc.player.getZ());
		double[] e = way.getLast();
		return String.format(java.util.Locale.ROOT, "looked %d, at once %.1f ms, in %d ticks of at most %.1f ms, %s, end %.1f from the goal, %d points", all.looked, whole, ticks, worst, all.reached() ? "reached" : "not reached",
			Math.sqrt(Math.pow(e[0] - goal.getX() - .5, 2) + Math.pow(e[1] - goal.getY() - .5, 2) + Math.pow(e[2] - goal.getZ() - .5, 2)), way.size());
	}
}
