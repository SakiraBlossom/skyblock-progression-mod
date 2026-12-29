package com.sakirablossom.sbpchart;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows the way to the tracked step with a trail of petals (or a line) on the ground. The goal is a known coordinate from the chart, never something
 * found by searching the world. It only draws on your own screen; walking is up to you.
 */
final class Guide {
	private static final Pattern COORDS = Pattern.compile("\\((-?[\\d.]+), ?(-?[\\d.]+), ?(-?[\\d.]+)\\)");
	/** Name in the player list -> words the chart uses for the same island. */
	private static final Map<String, String> AREAS = new HashMap<>(Map.of("Hub", "Hub", "The Farming Islands", "The Barn|Mushroom Desert", "The Park", "The Park", "Spider's Den", "Spider's Den", "The End", "The End",
		"Crimson Isle", "Crimson Isle", "Gold Mine", "Gold Mine", "Deep Caverns", "Deep Caverns", "Dwarven Mines", "Dwarven", "Galatea", "Galatea"));
	static { AREAS.put("Crystal Hollows", "Crystal Hollows"); AREAS.put("The Rift", "Rift"); AREAS.put("Jerry's Workshop", "Jerry"); AREAS.put("Backwater Bayou", "Bayou"); AREAS.put("Dungeon Hub", "Dungeon Hub"); AREAS.put("Garden", "Garden"); }
	/** Only used by the automatic screenshots: act as if we were on this island. */
	static String pretend = "";
	private static int tick = 0;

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
	private static void clear() { cells = List.of(); line = List.of(); start = null; found = null; search = back = null; to = null; piece = 0; lost = whole = sees = tried = false; failed = 0; searched = tick - 100; paintings = List.of(); }
	/** Is this place a part of that island ("The Barn" of the Farming Islands)? */
	static boolean part(String area, String place) { String w = AREAS.get(area); return w != null && !area.equalsIgnoreCase(place) && Pattern.compile("(?i)\\b(?:" + w + ")\\b").matcher(place).find(); }
	/** The goal itself, while the trail leads to a launch pad first; and the pads that are of no use for this goal: already flown with, or out of reach. */
	private static BlockPos real;
	private static Pads.Pad via;
	private static final java.util.Set<String> used = new java.util.HashSet<>();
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
	/** The search that goes on, or null; and the short one back onto the way, after you left it. */
	private static Way search, back;
	/** Where the way leads to, the world it is in, and whether it can be walked all the way. */
	private static BlockPos to;
	private static ClientLevel world;
	private static boolean whole, flat, lost, sees;
	/** A search looked everywhere and did not get to the goal. */
	private static boolean tried;
	private static int failed;
	private static int searched;
	private static BlockPos from = BlockPos.ZERO;
	/** The places of the way, the same way as a line on the ground, and which piece of the line you are at. */
	private static Way found;
	private static List<Way.Cell> cells = List.of();
	private static List<double[]> line = List.of();
	private static int piece;
	private static double[] start;

	private static final double LIFT = .22, SHOW = 90;
	private static final int PINK = 0xFF6FB0, LIGHT = 0xFFE3F0;

	static void tick(Minecraft mc, Data.Step s) {
		String id = s == null ? "" : s.id;
		if (!id.equals(last)) { last = id; again(); Souls.forget(); }      // a new step: the old way ends right away
		if (mc.level != world) { world = mc.level; clear(); Pads.gone(); used.clear(); via = null; }
		padded(mc);
		if (mc.level == null || mc.player == null || s == null && target == null) { clear(); return; }
		if (mc.isPaused()) { if (style() != PETALS) draw(mc); return; }
		if (Souls.moved(mc)) tick = 0;                                       // through a portal: look at once where to go from here
		if (tick++ % 20 == 0) {
			String area = area(mc);
			boolean mapped = target != null && target.area().equals(area);
			Spot spot = here(s, area);
			double[] g = mapped ? target.at() : spot == null ? null : spot.at();
			if (!mapped && Souls.is(s)) {                                    // from soul to soul; only when none is left here, the way leads to Tia
				Souls.Soul soul = Souls.next(s, area, new double[]{mc.player.getX(), mc.player.getY(), mc.player.getZ()});
				if (soul != null) g = soul.at(); else if (!Souls.where(s, area).isEmpty()) g = null;
			}
			flat = g != null && Double.isNaN(g[1]);
			if (flat) g = new double[]{g[0], mc.player.getY(), g[2]};      // a part of the island: we only know where, not how high
			if (mapped && mc.player.distanceToSqr(g[0], g[1], g[2]) < 16) { stop(); Sounds.done(); return; }
			BlockPos goal = g == null ? null : BlockPos.containing(g[0], g[1], g[2]);
			if (goal == null || real == null || goal.getX() != real.getX() || goal.getZ() != real.getZ()) { via = null; used.clear(); }
			real = goal;
			if (via != null && Math.hypot(mc.player.getX() - real.getX(), mc.player.getZ() - real.getZ()) < Math.hypot(via.x - real.getX(), via.z - real.getZ()) * .6) via = null;      // you got across in another way
			if (via != null) { goal = via.spot(); flat = false; }
			if (goal == null || to == null || goal.getX() != to.getX() || goal.getZ() != to.getZ() || !flat && goal.getY() != to.getY()) clear();
			to = goal;
		}
		if (to == null) return;
		follow(mc);
		look(mc);
		if (style() != PETALS) draw(mc);
		if (style() != LINE) sparkle(mc);
		painting(mc);
		hard(mc);
		pad(mc);
		end(mc);
	}
	/** Launch pads: seen ones are remembered, and after a flight the way goes on to the goal itself. */
	private static void padded(Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		String area = area(mc);
		if (++seen % 20 == 0) Pads.look(mc, area);
		Pads.Pad p = Pads.ride(mc, area);
		if (p != null) { used.add(p.key()); if (via != null) { via = null; tick = 0; } }
	}
	private static int seen;
	private static void pad(Minecraft mc) {
		if (via == null || !via.spot().equals(to) || mc.player.distanceToSqr(to.getX() + .5, to.getY(), to.getZ() + .5) > 48 * 48) return;
		Vec3 at = new Vec3(to.getX() + .5, to.getY() + 1.9, to.getZ() + .5);
		said = "Launch pad to " + via.to;
		word("Launch pad to " + via.to, at.add(0, .42, 0), 0xFFB6F59A, .5f);
		word("Step onto the slime, it throws you across", at, 0xFFFFF6E6, .38f);
	}

	private static boolean teleport;
	/** What makes a hard climb easier. What you already have is not suggested again. */
	private static String easier(Minecraft mc) {
		if (tick % 20 == 3 || tick < 3) {
			teleport = false;
			for (int i = 0; i < mc.player.getInventory().getContainerSize() && !teleport; i++) teleport = Souls.teleports(mc.player.getInventory().getItem(i));
		}
		boolean boost = Way.strength > 1.45;
		return boost ? teleport ? "" : "Easier with an Aspect of the End or a Grappling Hook" : teleport ? "A God Potion lets you jump higher" : "Easier with a God Potion or an Aspect of the End";
	}
	private static Way.Cell takeOff, landing;
	private static boolean deadly;
	/** The next jump that is hard: over the void, over three blocks of air, or higher than you could jump without a boost. It gets a word, so you know that it is meant like that, and what would help. */
	private static void hard(Minecraft mc) {
		if (line.isEmpty() || start == null || !whole) { landing = null; return; }
		if (tick % 5 == 0 || landing == null) {
			landing = null;
			double gone = 0;
			for (int i = Math.max(0, place(mc.player.getX(), mc.player.getY(), mc.player.getZ()) - 1); i + 1 < cells.size() && gone < 20; i++) {
				Way.Cell a = cells.get(i), b = cells.get(i + 1);
				deadly = Way.overVoid(mc.level, a, b);
				if (deadly || !b.floats() && (Math.max(Math.abs(a.x - b.x), Math.abs(a.z - b.z)) >= 4 || !a.floats() && b.floor - a.floor > 1.25)) { takeOff = a; landing = b; break; }
				gone += Way.far(a, b);
			}
		}
		if (landing == null) deadly = false;
		if (landing == null || mc.player.distanceToSqr(landing.x + .5, landing.floor, landing.z + .5) < 1.5) return;
		Vec3 at = new Vec3(landing.x + .5, landing.floor + 1.75, landing.z + .5);
		if (!deadly) for (var e : paintings) if (e.distanceToSqr(at) < 9) return;           // the painting says it already
		boolean high = landing.floor - takeOff.floor > 1.25;
		if (deadly) word("Careful, the void is below! Coins are safer in the bank.", at.add(0, .9, 0), 0xFFFF6A5A, .48f);
		String more = easier(mc);
		if (high && teleport) more = "Or use your teleport"; else if (high) more = "Or teleport up with an Aspect of the End";
		boolean wide = Math.max(Math.abs(landing.x - takeOff.x), Math.abs(landing.z - takeOff.z)) >= 4;
		String title = high ? "High jump: your jump boost makes it" : wide ? "Long jump: sprint first" : "Jump";
		said = (deadly ? "VOID " : "") + title + " / " + more;
		word(title, at.add(0, .4, 0), 0xFFFFE28A, .48f);
		if (!more.isEmpty()) word(more, at, 0xFFFFF6E6, .38f);
	}
	/** A word in the world that turns to you, with a dark shadow like the game's own letters: so it can be read against a bright sky and against dark stone. */
	private static void word(String s, Vec3 at, int color, float size) {
		var me = Minecraft.getInstance().player;
		if (me != null) {
			Vec3 to = at.subtract(me.getEyePosition()).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize();
			double dot = size / 16;
			Gizmos.billboardText(s, at.add(right.scale(dot)).add(0, -dot, 0).add(to.scale(.03)), net.minecraft.gizmos.TextGizmo.Style.forColorAndCentered(0xFF1E121C).withScale(size)).setAlwaysOnTop();
		}
		Gizmos.billboardText(s, at, net.minecraft.gizmos.TextGizmo.Style.forColorAndCentered(color).withScale(size)).setAlwaysOnTop();
	}
	private static String said = "";
	/** For the tests: what was last written at a hard jump or at the end of the trail. */
	static String testSaid() { String s = said; said = ""; return s; }
	/** No way is known all the way: say so where the trail stops, so nobody looks for a hole in the roof. */
	private static void end(Minecraft mc) {
		if (whole || !tried || back != null || lost || line.isEmpty() || cells.isEmpty() || flat && Math.hypot(cells.getLast().x - to.getX(), cells.getLast().z - to.getZ()) < 6) return;
		double[] e = line.getLast();
		if (mc.player.distanceToSqr(e[0], e[1], e[2]) > 40 * 40) return;
		ended = true;
		boolean across = real != null && Math.hypot(e[0] - real.getX(), e[2] - real.getZ()) > 40;       // another part of the island: mostly a launch pad leads there
		String more = easier(mc), what = "No way on found: look " + (across ? "for a launch pad (green slime)" : "around") + (teleport ? " or use your teleport" : "");
		said = what + " / " + more;
		word("The trail ends here", new Vec3(e[0], e[1] + 1.75, e[2]), 0xFFFFE28A, .45f);
		word(what, new Vec3(e[0], e[1] + 1.4, e[2]), 0xFFE8DCC8, .3f);
		if (!more.isEmpty()) word(more, new Vec3(e[0], e[1] + 1.12, e[2]), 0xFFE8DCC8, .3f);
	}
	private static boolean ended;
	static boolean testEnded() { boolean e = ended; ended = false; return e; }

	private static List<net.minecraft.world.entity.Entity> paintings = List.of();
	/** The way leads through a painting that hides a passage: nobody guesses that, so the painting gets a golden frame and a word. */
	private static void painting(Minecraft mc) {
		if (line.isEmpty() || start == null || !whole) { paintings = List.of(); return; }                  // a way that does not get there is no reason to send you through a painting
		if (tick % 10 == 0 || fill) {
			List<net.minecraft.world.entity.Entity> out = new ArrayList<>();
			for (var e : mc.level.entitiesForRendering()) {
				if (e.distanceToSqr(mc.player) > 40 * 40 || !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("painting")) continue;
				AABB box = e.getBoundingBox().inflate(.12);
				double gone = 0; double[] p = start;
				for (int i = piece + 1; i < line.size() && gone < 60; i++) {
					double[] q = line.get(i);
					if (box.clip(new Vec3(p[0], p[1] + .5, p[2]), new Vec3(q[0], q[1] + .5, q[2])).isPresent() || box.clip(new Vec3(p[0], p[1] + 1.4, p[2]), new Vec3(q[0], q[1] + 1.4, q[2])).isPresent()) { out.add(e); break; }
					gone += Way.dist(p, q); p = q;
				}
			}
			paintings = out;
		}
		for (var e : paintings) {
			AABB box = e.getBoundingBox();
			Gizmos.cuboid(box.inflate(.05), GizmoStyle.stroke(0xFFFFD33D, 4f)).setAlwaysOnTop();
			word(jump(box) ? "Jump through this painting" : "Walk through this painting", new Vec3((box.minX + box.maxX) / 2, box.maxY + .35, (box.minZ + box.maxZ) / 2), 0xFFFFE28A, .45f);
		}
	}
	/** Does the way jump up to this painting? */
	private static boolean jump(AABB box) {
		for (int i = 0; i + 1 < cells.size(); i++) {
			Way.Cell a = cells.get(i), b = cells.get(i + 1);
			if ((Math.abs(a.x - b.x) > 1 || Math.abs(a.z - b.z) > 1 || b.floor - a.floor > 1.25) && (box.distanceToSqr(new Vec3(b.x + .5, b.floor + 1, b.z + .5)) < 1.6
				|| box.inflate(.2, .6, .2).clip(new Vec3(a.x + .5, Math.max(a.floor, b.floor) + 1, a.z + .5), new Vec3(b.x + .5, b.floor + 1, b.z + .5)).isPresent())) return true;
		}
		return false;
	}
	/** For the tests. */
	static String testJump() { return paintings.stream().map(e -> jump(e.getBoundingBox()) ? "jump" : "walk").toList().toString(); }
	static int testPaintings() { return paintings.size(); }

	/** How the way looks: the line on the ground, the trail of sparkles and petals, or both. */
	static final int PETALS = 0, LINE = 1, BOTH = 2;
	static final String[] STYLES = {"Petals", "Line", "Line and petals"};
	private static int style() { return ChartMod.progress().way(); }
	private static float head;
	private static boolean fill;
	private static int filled;

	/** The point of the line this many blocks ahead of you, or null behind its end. */
	private static double[] ahead(double left) {
		double[] p = start;
		for (int i = piece + 1; i < line.size(); i++) {
			double[] q = line.get(i);
			double l = Way.dist(p, q);
			if (l >= left) { double f = l < 1e-6 ? 0 : left / l; return new double[]{p[0] + (q[0] - p[0]) * f, p[1] + (q[1] - p[1]) * f, p[2] + (q[2] - p[2]) * f}; }
			left -= l; p = q;
		}
		return null;
	}
	/** A sparkle runs along the way and drops petals behind it. On a new way the whole trail is there in the same moment, so you never have to wait for it. */
	private static void sparkle(Minecraft mc) {
		if (line.isEmpty() || start == null) return;
		final int shown = 30;
		if (fill && (tick - filled >= 12 || tick < filled)) {                          // not more often than every half second, for when you walk beside the way for a while
			fill = false; filled = tick; head = 1;
			for (double d = 1; d < shown; d += .8) { double[] p = ahead(d); if (p == null) break; mc.level.addParticle(ParticleTypes.END_ROD, p[0], p[1] + .4, p[2], 0, .002, 0); }
		}
		head += .55f;
		if (ahead(head) == null && head > 16 || head > shown) head = 1;                  // on a short way the sparkle rests a moment, or it would become a wall of light
		for (int i = 0; i < 2; i++) { double[] p = ahead(head + i * .28f); if (p != null) mc.level.addParticle(ParticleTypes.END_ROD, p[0], p[1] + .4, p[2], 0, .002, 0); }
		if (tick % 3 == 0) { double[] p = ahead(1 + Math.random() * shown); if (p != null) mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, p[0] - .5 + Math.random(), p[1] + .8 + Math.random() * .6, p[2] - .5 + Math.random(), 0, 0, 0); }
		// a little fountain of light at the goal
		if (!flat && to.closerThan(mc.player.blockPosition(), 40)) mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, to.getX() + Math.random(), to.getY() + Math.random() * 2, to.getZ() + Math.random(), 0, 0, 0);
	}

	/** Did you leave the way? Then the quickest walk back onto it, in the same moment; the whole way is searched again after that. */
	private static void follow(Minecraft mc) {
		if (line.isEmpty()) return;
		nearest(mc);
		var me = mc.player;
		boolean firm = me.onGround() || me.isInWater() || me.onClimbable();
		double side = Math.hypot(start[0] - me.getX(), start[2] - me.getZ()), high = Math.abs(start[1] - me.getY());
		if (back == null && !lost && firm && (side > 1.8 || high > 2.2)) {
			back = Way.back(mc.level, me.blockPosition(), found, cells, place(me.getX(), me.getY(), me.getZ()));
		}
		if (back != null && back.go(4_000_000L)) {
			if (back.joined()) { boolean w = whole; set(back, back.cells()); whole = w; fill = true; searched = Math.min(searched, tick - 185); } else lost = true;      // and soon look whether there is a better way from here
			back = null;
			if (!line.isEmpty()) nearest(mc);
		}
	}
	/** The place of the way that is nearest. */
	private static int place(double x, double y, double z) {
		int best = 0; double d = Double.MAX_VALUE;
		for (int i = 0; i < cells.size(); i++) { Way.Cell c = cells.get(i); double a = c.x + .5 - x, b = c.floor - y, e = c.z + .5 - z, n = a * a + b * b + e * e; if (n < d) { d = n; best = i; } }
		return best;
	}

	/**
	 * Looks for a way: for a new goal, when you are lost, now and then when it does not reach the goal yet (more of the world may have loaded), and every
	 * ten seconds in case a door opened or a better way starts here. A little in each tick, so that a slow PC does not stutter; the old way stays until then.
	 */
	private static void look(Minecraft mc) {
		BlockPos me = mc.player.blockPosition();
		double jump = Way.strength(mc.player);
		if (Math.abs(jump - Way.strength) > .4) {                                     // a jump boost came or went: other ways are open now
			search = null; searched = tick - 201;
			for (int i = place(mc.player.getX(), mc.player.getY(), mc.player.getZ()); i + 1 < cells.size() && !lost; i++) if (!cells.get(i).floats() && cells.get(i + 1).floor - cells.get(i).floor > Math.max(1.26, jump)) lost = true;      // and this one has a step that is too high now
		}
		Way.strength = jump;
		boolean none = line.isEmpty();
		if (tick % 20 == 7 && whole && !lost && back == null && !Way.still(mc.level, cells, place(mc.player.getX(), mc.player.getY(), mc.player.getZ()) + 1)) { lost = true; search = null; searched = tick - 6; }
		if (search == null && back == null && (none && tick - searched > 5 || lost && tick - searched > 5 || !whole && me.distSqr(from) > 36 || tick - searched > 200 || tick < searched)) {
			search = new Way(mc.level, me, to, flat);
			from = me; searched = tick;
		}
		if (search == null) return;
		boolean done = search.go(none || lost ? 5_000_000L : !whole && !tried ? 3_000_000L : 1_200_000L);
		if (!done && !(none && search.looked > 5000)) return;
		List<Way.Cell> way = search.cells();
		if (done) failed = search.reached ? 0 : failed + 1;
		boolean gone = done && whole && failed >= 2;                                      // the way you follow does not get there any more (a door shut, stairs are gone); seen twice, because once can be a jump in the middle of it
		if (none || lost || !whole || gone || search.reached && better(mc, way)) { if (way.size() > 1 || none) { fill |= none || lost; set(search, way); lost = false; } }
		if (done && !search.reached && !whole && real != null) pads(mc);
		if (done) { tried = !search.reached; if (whole && failed == 1) searched = Math.min(searched, tick - 160); search = null; }
	}
	/** On foot there is no way: does a launch pad help? And when the pad cannot be reached either, the next one. */
	private static void pads(Minecraft mc) {
		if (via != null) { used.add(via.key()); via = null; tick = 0; return; }
		if (line.isEmpty() && cells.isEmpty()) return;
		double[] e = line.isEmpty() ? new double[]{mc.player.getX(), mc.player.getY(), mc.player.getZ()} : line.getLast();
		via = Pads.next(area(mc), mc.player.blockPosition(), e, real, used);
		if (via != null) tick = 0;
	}
	/** Clearly shorter than what is left of the way you follow: only then it changes, so the line does not jump about. */
	private static boolean better(Minecraft mc, List<Way.Cell> way) {
		int at = place(mc.player.getX(), mc.player.getY(), mc.player.getZ());
		boolean now = risky(mc, cells, at), then = risky(mc, way, 0);
		if (now != then) return now;                                                    // a way without a jump over the void always wins
		return Way.length(way, 0) < Way.length(cells, at) * .93 - 1.5;
	}
	private static boolean risky(Minecraft mc, List<Way.Cell> way, int from) { for (int i = from; i + 1 < way.size(); i++) if (Way.overVoid(mc.level, way.get(i), way.get(i + 1))) return true; return false; }

	private static void set(Way w, List<Way.Cell> way) {
		found = w; cells = way; line = w.line(way); whole = w.reached; sees = w.open(way); piece = 0; start = null;
		if (line.size() == 1) line = List.of();
		if (!line.isEmpty()) start = line.getFirst();
	}

	/** Which point of the line is nearest to you. Mostly only a stretch of it is looked at, so a way that crosses itself does not jump. */
	private static void nearest(Minecraft mc) {
		double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
		for (int all = 0; all < 2; all++) {
			double d = Double.MAX_VALUE;
			int a = all == 1 ? 0 : Math.max(0, piece - 6), b = all == 1 ? line.size() - 1 : Math.min(line.size() - 1, piece + 24), at = piece;
			for (int i = a; i < b; i++) {
				double[] p = line.get(i), q = line.get(i + 1);
				double vx = q[0] - p[0], vy = q[1] - p[1], vz = q[2] - p[2], l = vx * vx + vy * vy + vz * vz, f = l < 1e-6 ? 0 : Math.clamp(((x - p[0]) * vx + (y - p[1]) * vy + (z - p[2]) * vz) / l, 0, 1);
				double[] n = {p[0] + vx * f, p[1] + vy * f, p[2] + vz * f};
				double e = (n[0] - x) * (n[0] - x) + (n[1] - y) * (n[1] - y) + (n[2] - z) * (n[2] - z);
				if (e < d - 1e-6) { d = e; at = i; start = n; }
			}
			piece = at;
			if (d < 9) return;
		}
	}

	/**
	 * A line on the ground from your feet to the goal, like a painted lane: pink with a light middle, hidden by walls like everything else, and it
	 * fades out far ahead. Around the goal is a small frame that shows through walls, so you know where you are heading.
	 */
	private static void draw(Minecraft mc) {
		if (to != null && !flat && to.closerThan(mc.player.blockPosition(), 160)) Gizmos.cuboid(new AABB(to).inflate(.04).expandTowards(0, target != null && target.at()[0] == to.getX() ? .9 : 0, 0), GizmoStyle.stroke(0xFF000000 | PINK, 3f)).setAlwaysOnTop();
		if (line.isEmpty() || start == null) return;
		double gone = 0, skip = .5;                                           // a small step in front of your feet
		double[] p = start;
		for (int i = piece + 1; i <= line.size() && gone < SHOW; i++) {
			double[] q;
			if (i < line.size()) q = line.get(i);
			else if (sees && Way.dist(p, new double[]{to.getX() + .5, to.getY(), to.getZ() + .5}) > 1.8) q = new double[]{to.getX() + .5, to.getY() + .25, to.getZ() + .5};      // nothing is in between: the last bit to the goal
			else break;
			double l = Way.dist(p, q);
			if (l < 1e-4) continue;
			double a = Math.min(skip / l, 1);
			skip -= Math.min(skip, l);
			if (a < 1) {
				float strong = (float) Math.clamp((SHOW - gone) / 25, .15, 1);
				Vec3 u = new Vec3(p[0] + (q[0] - p[0]) * a, p[1] + (q[1] - p[1]) * a + LIFT, p[2] + (q[2] - p[2]) * a), v = new Vec3(q[0], q[1] + LIFT, q[2]);
				Gizmos.line(u, v, (int) (strong * 255) << 24 | PINK, 12f);
				Gizmos.line(u.add(0, .012, 0), v.add(0, .012, 0), (int) (strong * 255) << 24 | LIGHT, 3.5f);
			}
			gone += l;
			p = q;
		}
	}

	private static float turned;
	/** You look away from the way: a small arrow round the middle of the screen points to it. */
	static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null || line.isEmpty() || start == null) { turned = 0; return; }
		double left = 4;                                                       // the point of the line four blocks on
		double[] p = start;
		for (int i = piece + 1; i < line.size() && left > 0; i++) { double[] q = line.get(i); double l = Way.dist(p, q); if (l > left) { double f = left / l; p = new double[]{p[0] + (q[0] - p[0]) * f, p[1] + (q[1] - p[1]) * f, p[2] + (q[2] - p[2]) * f}; break; } left -= l; p = q; }
		double dx = p[0] - mc.player.getX(), dz = p[2] - mc.player.getZ();
		float yaw = mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)), off = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
		boolean away = Math.hypot(dx, dz) > .8 && Math.abs(off) > 52 && (target != null || tick - filled < 90);      // only when you asked for the way, or it just began: a step you follow for later must not nag
		turned = Math.clamp(turned + (away ? .12f : -.2f), 0, 1);
		if (turned <= .02f) return;
		int a = (int) (turned * 235) << 24;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() / 2f);
		g.pose().rotate((float) Math.toRadians(off));
		g.pose().translate(0, -34 - 1.5f * (float) Math.sin(System.currentTimeMillis() / 180.0));
		for (int i = 0; i < 9; i++) g.fill(-i - 2, i - 7, i + 2, i - 6, a | 0x2A1220);
		for (int i = 0; i < 7; i++) g.fill(-i - 1, i - 5, i + 1, i - 4, a | (i < 3 ? LIGHT : PINK));
		g.pose().popMatrix();
	}

	/** Where the trail leads right now, or null. */
	static BlockPos goal() { return flat ? null : to; }
	/** For the tests: "how many places looked at, how long all of it takes, the longest tick, reached or not, how far its end is from the goal, points inside of blocks". */
	static String test(Minecraft mc, BlockPos goal) {
		Way.forget(); Way.strength = Way.strength(mc.player);
		Way all = new Way(mc.level, mc.player.blockPosition(), goal, false);
		long t = System.nanoTime();
		all.go(Long.MAX_VALUE / 2);
		double once = (System.nanoTime() - t) / 1e6, worst = 0;
		Way.forget();
		Way bits = new Way(mc.level, mc.player.blockPosition(), goal, false);
		int ticks = 0;
		for (boolean done = false; !done; ticks++) { t = System.nanoTime(); done = bits.go(5_000_000L); worst = Math.max(worst, (System.nanoTime() - t) / 1e6); }
		List<Way.Cell> way = bits.cells();
		t = System.nanoTime();
		List<double[]> l = bits.line(way);
		double lines = (System.nanoTime() - t) / 1e6;
		double[] e = l.isEmpty() ? new double[]{0, 0, 0} : l.getLast();
		return String.format(java.util.Locale.ROOT, "looked %d, at once %.1f ms, in %d ticks of at most %.1f ms, line %.1f ms, %s, end %.1f from the goal, %d places, %d points, %d in blocks", all.looked, once, ticks, worst, lines, all.reached ? "reached" : "not reached",
			Way.dist(e, new double[]{goal.getX() + .5, goal.getY(), goal.getZ() + .5}), way.size(), l.size(), Way.inside(mc.level, l, LIFT));
	}
	/** For the tests: how far the line is from your feet, how much of it is left, whether it reaches the goal, and how many points of it are in blocks. */
	static String testLine(Minecraft mc) {
		if (line.isEmpty() || start == null) return "no line";
		return String.format(java.util.Locale.ROOT, "%.1f away, %.0f left, %s, %s, %d in blocks", Math.hypot(start[0] - mc.player.getX(), start[2] - mc.player.getZ()), Way.length(cells, place(mc.player.getX(), mc.player.getY(), mc.player.getZ())), whole ? "whole" : "not whole", sees ? "seen" : "not seen", Way.inside(mc.level, line, LIFT));
	}
}
