package com.sakirablossom.sbpchart;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;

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
	private static final int MAX_NODES = 7000, SHOWN = 30;

	/** Only used by the automatic screenshots: act as if we were on this island. */
	static String pretend = "";
	private static List<BlockPos> path = List.of();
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
	static void stop() { target = null; path = List.of(); tick = 0; }
	static boolean going(String name) { return target != null && target.name().equals(name); }

	static String area(Minecraft mc) {
		if (!pretend.isEmpty()) return pretend;
		if (mc.getConnection() == null) return "";
		for (var p : mc.getConnection().getListedOnlinePlayers()) {
			var c = p.getTabListDisplayName();
			String t = c == null ? "" : c.getString().replaceAll("\u00A7.", "").trim();
			if (t.startsWith("Area: ")) return t.substring(6).trim();
		}
		return "";
	}

	/** Is the step on the island we are on? */
	static boolean on(Data.Step s, String area) {
		String words = AREAS.get(area);
		return words != null && Pattern.compile("\\b(?:" + words + ")\\b").matcher((s.place == null ? "" : s.place) + " " + s.note).find();
	}

	private static String last = "";

	static void tick(Minecraft mc, Data.Step s) {
		String id = s == null ? "" : s.id;
		if (!id.equals(last)) { last = id; path = List.of(); tick = 0; }      // a new step: the old trail ends right away
		if (mc.level == null || mc.player == null || mc.isPaused() || s == null && target == null) { path = List.of(); return; }
		if (tick++ % 30 == 0) {
			String area = area(mc);
			boolean mapped = target != null && target.area().equals(area);
			Spot spot = here(s, area);
			double[] g = mapped ? target.at() : spot == null ? null : spot.at();
			if (g != null && Double.isNaN(g[1])) g = new double[]{g[0], mc.player.getY(), g[2]};      // a part of the island: we only know where, not how high
			if (mapped && mc.player.distanceToSqr(g[0], g[1], g[2]) < 16) { stop(); Sounds.done(); return; }
			path = g == null ? List.of() : find(mc.level, mc.player.blockPosition(), BlockPos.containing(g[0], g[1], g[2]));
		}
		if (path.size() < 4) return;
		// a sparkle runs along the way and drops petals behind it
		int near = nearest(mc);
		head += .55f;
		if (head > Math.min(SHOWN, path.size() - near - 1)) head = 1;
		for (int i = 0; i < 2; i++) {
			float at = near + head + i * .28f;
			int a = Math.min((int) at, path.size() - 1), b = Math.min(a + 1, path.size() - 1);
			float f = at - (int) at;
			BlockPos p = path.get(a), q = path.get(b);
			double x = p.getX() + (q.getX() - p.getX()) * f + .5, y = p.getY() + (q.getY() - p.getY()) * f + .35, z = p.getZ() + (q.getZ() - p.getZ()) * f + .5;
			mc.level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, .002, 0);
		}
		if (tick % 3 == 0) {
			BlockPos p = path.get(Math.min(near + 1 + (int) (Math.random() * SHOWN), path.size() - 1));
			mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, p.getX() + Math.random(), p.getY() + .8 + Math.random() * .6, p.getZ() + Math.random(), 0, 0, 0);
		}
		// a little fountain of light at the goal
		BlockPos end = path.getLast();
		if (end.closerThan(mc.player.blockPosition(), 40)) mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, end.getX() + Math.random(), end.getY() + Math.random() * 2, end.getZ() + Math.random(), 0, 0, 0);
	}

	private static int nearest(Minecraft mc) {
		int best = 0;
		double d = Double.MAX_VALUE;
		for (int i = 0; i < Math.min(path.size(), 40); i++) { double n = path.get(i).distSqr(mc.player.blockPosition()); if (n < d) { d = n; best = i; } }
		return best;
	}

	private static boolean solid(ClientLevel l, BlockPos p) { return !l.getBlockState(p).getCollisionShape(l, p).isEmpty(); }
	private static boolean stand(ClientLevel l, BlockPos p) { return (solid(l, p.below()) || !l.getFluidState(p).isEmpty()) && !solid(l, p) && !solid(l, p.above()); }

	private record Node(BlockPos pos, double cost, double guess) {}

	/** Finds a way to walk. When the goal is too far away, it leads as close as it can and looks again a moment later. */
	private static List<BlockPos> find(ClientLevel l, BlockPos from, BlockPos to) {
		BlockPos start = from;
		for (int i = 0; i < 6 && !stand(l, start); i++) start = start.below();
		if (!stand(l, start)) return path;
		PriorityQueue<Node> open = new PriorityQueue<>(java.util.Comparator.comparingDouble(Node::guess));
		Map<BlockPos, BlockPos> came = new HashMap<>();
		Map<BlockPos, Double> cost = new HashMap<>();
		open.add(new Node(start, 0, 0));
		cost.put(start, 0.0);
		BlockPos best = start;
		double bestLeft = Math.sqrt(start.distSqr(to));
		int n = 0;
		while (!open.isEmpty() && n++ < MAX_NODES) {
			Node c = open.poll();
			if (c.cost() > cost.getOrDefault(c.pos(), Double.MAX_VALUE)) continue;
			double left = Math.sqrt(c.pos().distSqr(to));
			if (left < bestLeft) { bestLeft = left; best = c.pos(); }
			if (left < 2) break;
			for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				BlockPos side = c.pos().offset(dx, 0, dz);
				if (!l.hasChunkAt(side)) continue;
				boolean diagonal = dx != 0 && dz != 0;
				if (diagonal && (!free(l, c.pos().offset(dx, 0, 0)) || !free(l, c.pos().offset(0, 0, dz)))) continue;
				BlockPos next = null;
				if (stand(l, side)) next = side;
				else if (!diagonal && stand(l, side.above()) && !solid(l, c.pos().above(2))) next = side.above();
				else if (free(l, side)) for (int d = 1; d <= 3; d++) if (stand(l, side.below(d))) { next = side.below(d); break; }
				if (next == null) continue;
				double k = c.cost() + (diagonal ? 1.41 : 1) + Math.abs(next.getY() - c.pos().getY()) * .4 + (l.getFluidState(next).isEmpty() ? 0 : 3);
				if (k >= cost.getOrDefault(next, Double.MAX_VALUE)) continue;
				cost.put(next, k);
				came.put(next, c.pos());
				open.add(new Node(next, k, k + Math.sqrt(next.distSqr(to)) * 1.15));
			}
		}
		List<BlockPos> out = new ArrayList<>();
		for (BlockPos p = best; p != null; p = came.get(p)) out.add(p);
		return out.reversed();
	}

	private static boolean free(ClientLevel l, BlockPos p) { return !solid(l, p) && !solid(l, p.above()); }
}
