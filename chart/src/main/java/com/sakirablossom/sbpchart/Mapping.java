package com.sakirablossom.sbpchart;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * "/sbpchart map": you walk the roads of an island, and the mod writes them down as a street map (see Roads). Where you come back onto a road it joins
 * them, and while you walk on a road that is known nothing is added. The roads are shown as lines in the world; the one you look at is red and can be taken
 * away. It only notes where you walk, on your own computer.
 */
final class Mapping {
	private Mapping() {}

	/** What the recorder has to know about the world. The tests have a world of their own. */
	interface World {
		/** Nothing is between somebody at the one place and somebody at the other. */
		boolean clear(double[] a, double[] b);
		/** Can you walk there without any boost? */
		boolean walk(double[] a, double[] b);
	}

	static KeyMapping pause, undo, delete;
	private static boolean on;
	private static Roads roads;
	/** Recording, stopped with the key, or waiting until you are on a road again. */
	enum State { RECORDING, PAUSED, WAITING }
	private static State state = State.PAUSED;
	static boolean on() { return on; }

	// ---------- the recorder ----------
	/** On a road you are followed until you are JOIN away from it; a new one begins LEAVE away. */
	private static final double JOIN = 1.8, LEAVE = 3, HIGH = 1.3, BEND = .45, LONGEST = 10;
	/** The end of the road that is being made, and where you were since. */
	private static Roads.Node from;
	private static final List<double[]> raw = new ArrayList<>();
	/** The points of this road so far, with how far you had walked then: right behind you is no crossing. */
	private record Mark(Roads.Node node, double walked) {}
	private static final ArrayDeque<Mark> marks = new ArrayDeque<>();
	private static double walked, sinceSnapshot;
	/** The road you walk on that is known already. */
	private static Roads.Spot road;
	private static double[] prev, tickBefore;
	private static int air;
	private static final ArrayDeque<String> before = new ArrayDeque<>();
	private static boolean dirty;
	private static String note = "";
	private static long noteAt;

	private static void say(String s) { note = s; noteAt = System.currentTimeMillis(); }
	private static void snapshot() { before.push(roads.text()); while (before.size() > 80) before.removeLast(); sinceSnapshot = 0; }
	/** The road that is being made ends here, for whatever reason. */
	private static void cut() {
		if (from != null && !raw.isEmpty() && from.far(raw.getLast()) > .9) { Roads.Node n = roads.node(raw.getLast()); roads.link(from, n, Roads.WALK, Roads.WALK); dirty = true; }
		if (from != null && from.links.isEmpty()) roads.nodes.remove(from);
		from = null; road = null; prev = null; raw.clear(); marks.clear(); air = 0;
	}

	/** One tick: where your feet are, and whether you stand on something (or climb, or swim). */
	static void step(World w, double[] p, boolean firm, Pads.Pad flown) {
		if (tickBefore != null && Roads.far(p[0], p[1], p[2], tickBefore[0], tickBefore[1], tickBefore[2]) > 5 && flown == null) {      // a teleport is no road
			boolean had = from != null || road != null;
			cut();
			if (state == State.RECORDING && had) { state = State.WAITING; say("You teleported"); }
		}
		tickBefore = p;
		if (state == State.PAUSED) return;
		if (!firm) { air++; return; }
		int flew = air; air = 0;
		if (state == State.WAITING) {
			Roads.Spot s = roads.near(p, JOIN, HIGH, null);
			if (s == null || !w.clear(p, s.at())) return;
			state = State.RECORDING; road = s; prev = p; raw.clear();
			return;
		}
		double[] was = prev;
		prev = p;
		if (was == null) { start(w, p); return; }
		double moved = Roads.far(p[0], p[1], p[2], was[0], was[1], was[2]);
		if (moved < .02) return;
		walked += moved; sinceSnapshot += moved;

		if (flown != null) {                                                                           // a launch pad: it only goes this way
			Roads.Node a = here(was);
			Roads.Spot s = roads.near(p, JOIN, HIGH, null);
			snapshot();
			Roads.Node b = s != null ? roads.split(s) : roads.node(p);
			roads.link(a, b, Roads.FLY, Roads.NO); dirty = true;
			go(b, p);
			say("Launch pad to " + flown.to);
			return;
		}
		boolean leap = flew > 1 && (Math.abs(p[1] - was[1]) > HIGH || Math.hypot(p[0] - was[0], p[2] - was[2]) > 3);
		int there = Roads.WALK, back = Roads.WALK;
		if (leap) {
			boolean up = p[1] - was[1] > HIGH, down = was[1] - p[1] > HIGH, can = w.walk(was, p), home = w.walk(p, was);
			there = can ? Roads.WALK : down ? Roads.DROP : Roads.HARD;
			back = home ? Roads.WALK : up ? Roads.DROP : down ? Roads.NO : Roads.HARD;
			leap = !can || !home;
		}

		Roads.Spot s = roads.near(p, road != null ? LEAVE : JOIN, HIGH, (l, t) -> behind(l, t));
		if (s != null && !w.clear(p, s.at())) s = null;
		if (road != null) {
			if (s != null && !leap) {
				road = s;
				if (s.far() < JOIN) raw.clear(); else raw.add(p);                                      // maybe you are about to leave it
				return;
			}
			// off the road: the new one begins where you left it
			snapshot();
			List<double[]> since = new ArrayList<>(raw);
			Roads.Node n = roads.split(road);
			go(n, null);
			for (double[] q : since) add(w, q);
		}
		if (leap) {
			Roads.Node a = here(was);
			snapshot();
			Roads.Spot t = roads.near(p, JOIN, HIGH, (l, u) -> behind(l, u));
			Roads.Node b = t != null && w.clear(p, t.at()) ? roads.split(t) : roads.node(p);
			roads.link(a, b, there, back); dirty = true;
			if (t != null) { cutTo(b, p); return; }
			go(b, p); marks.add(new Mark(a, walked - moved));
			return;
		}
		if (s != null) {                                                                                 // back on a road: they are joined here
			if (known()) { from = null; raw.clear(); marks.clear(); road = s; return; }
			Roads.Node a = here(was), b = roads.split(s);
			roads.link(a, b, Roads.WALK, Roads.WALK); dirty = true;
			cutTo(b, p);
			say("Joined");
			return;
		}
		add(w, p);
		if (sinceSnapshot > 12) snapshot();
	}
	/** From now on you walk on a known road, which goes through this point. */
	private static void cutTo(Roads.Node b, double[] p) { from = null; raw.clear(); marks.clear(); road = b.links.isEmpty() ? null : new Roads.Spot(b.links.getFirst(), b.links.getFirst().a == b ? 0 : 1, b.far(p)); }
	private static void start(World w, double[] p) {
		Roads.Spot s = roads.near(p, JOIN, HIGH, null);
		if (s != null && w.clear(p, s.at())) { road = s; raw.clear(); return; }
		snapshot(); go(roads.node(p), p);
	}
	private static void go(Roads.Node n, double[] p) { from = n; road = null; raw.clear(); if (p != null) raw.add(p); marks.clear(); marks.add(new Mark(n, walked)); }
	/** The point where you stand: the end of the road that is being made. */
	private static Roads.Node here(double[] p) {
		if (road != null) { Roads.Node n = roads.split(road); if (n.far(p) < JOIN) return n; go(n, null); }
		if (from == null) { go(roads.node(p), p); return from; }
		if (from.far(p) < .9) return from;
		Roads.Node n = roads.node(p);
		roads.link(from, n, Roads.WALK, Roads.WALK); from = n; raw.clear(); marks.add(new Mark(n, walked));
		return n;
	}
	/** One more place of the new road. A point is only set where it bends, or when it gets long. */
	private static void add(World w, double[] p) {
		if (from == null) { go(roads.node(p), p); return; }
		boolean straight = from.far(p) < LONGEST;
		for (int i = 0; i < raw.size() && straight; i++) straight = off(raw.get(i), from, p) < BEND;
		if (!straight && !raw.isEmpty()) {
			double[] q = raw.getLast();
			if (from.far(q) > .9) {
				Roads.Node n = roads.node(q);
				roads.link(from, n, Roads.WALK, Roads.WALK); dirty = true;
				from = n; raw.clear(); marks.add(new Mark(n, walked));
				while (marks.size() > 40) marks.removeFirst();
			}
		}
		raw.add(p);
	}
	/** How far this place is beside the straight line. */
	private static double off(double[] q, Roads.Node a, double[] b) {
		double vx = b[0] - a.x, vy = b[1] - a.y, vz = b[2] - a.z, len = vx * vx + vy * vy + vz * vz, t = len < 1e-9 ? 0 : Math.clamp(((q[0] - a.x) * vx + (q[1] - a.y) * vy + (q[2] - a.z) * vz) / len, 0, 1);
		return Roads.far(q[0], q[1], q[2], a.x + vx * t, a.y + vy * t, a.z + vz * t);
	}
	/** Is this place on the road you are just making, and you have only just been there? Then you did not come back to it, you are still leaving it. */
	private static boolean behind(Roads.Link l, double t) {
		if (from == null) return false;
		double a = -1, b = -1;
		for (Mark m : marks) { if (m.node == l.a) a = m.walked; if (m.node == l.b) b = m.walked; }
		if (a >= 0 && b >= 0) return walked - (a + (b - a) * t) < 5;
		return (a >= 0 && t < .5 || b >= 0 && t > .5) && walked - Math.max(a, b) < 5;           // the known road where this one began
	}
	/** You only turned around: everything since the last point is on known roads. */
	private static boolean known() {
		if (from == null || from.links.isEmpty()) return false;
		for (double[] q : raw) if (roads.near(q, JOIN, HIGH, null) == null) return false;
		return true;
	}

	// ---------- the keys ----------
	static void pressPause(double[] p) {
		if (state == State.RECORDING) { cut(); state = State.PAUSED; say("Paused"); }
		else if (state == State.PAUSED && !roads.links.isEmpty() && roads.near(p, 60, 60, null) != null && roads.near(p, JOIN, HIGH, null) == null) { state = State.WAITING; }
		else { cut(); state = State.RECORDING; say("Recording"); }
	}
	static void pressUndo() {
		if (before.isEmpty()) { say("Nothing to undo"); return; }
		from = null; cutQuiet();
		roads.read(before.pop()); dirty = true;
		state = roads.links.isEmpty() ? State.PAUSED : State.WAITING;
		say("Undone");
	}
	private static void cutQuiet() { from = null; road = null; prev = null; raw.clear(); marks.clear(); air = 0; }
	static void pressDelete(Roads.Link l, boolean all) {
		if (l == null) { say("Look at a road first"); return; }
		if (state == State.RECORDING) cut();
		snapshot();
		int n = 0;
		for (Roads.Link x : all ? roads.piece(l) : List.of(l)) if (roads.links.contains(x)) { roads.remove(x); n++; }
		cutQuiet(); dirty = true;
		if (state == State.RECORDING) state = roads.links.isEmpty() ? State.PAUSED : State.WAITING;
		say(n == 1 ? "1 piece deleted" : n + " pieces deleted");
	}

	// ---------- in the game ----------
	private static ClientLevel world;
	private static int tick;
	private static Roads.Link looked;
	private static double metres; private static int parts;

	static void toggle(Minecraft mc) {
		if (on) { stop(mc); return; }
		String area = Guide.area(mc);
		if (mc.player == null || area.isEmpty()) { chat(mc, "Mapping works on the islands of SkyBlock. Go to one first."); return; }
		open(area); on = true; world = mc.level;
		chat(mc, "Mapping mode is on. Walk the roads of this island like you normally would. " + key(pause) + ": pause, " + key(undo) + ": undo, " + key(delete) + ": delete the red road (with Shift up to the next crossings). Type /sbpchart map again when you are done.");
	}
	private static void open(String area) {
		Pads.flown = null;
		roads = Roads.load(area); before.clear(); cutQuiet(); tickBefore = null; dirty = false; looked = null; walked = sinceSnapshot = 0;
		state = roads.links.isEmpty() ? State.RECORDING : State.WAITING;
		count();
	}
	private static void stop(Minecraft mc) {
		if (roads != null) { cut(); count(); boolean ok = !dirty || roads.save(); if (mc.player != null) chat(mc, ok ? String.format(java.util.Locale.ROOT, "Mapping mode is off. %s: %.0f blocks of road saved.", roads.area, metres) : "Mapping mode is off, but the file could not be saved. Look into the log."); }
		on = false; dirty = false; roads = null; looked = null;
	}
	private static void chat(Minecraft mc, String s) { if (mc.player != null) mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(s).withColor(0xFFB6D9)); }
	private static String key(KeyMapping k) { return k.getTranslatedKeyMessage().getString(); }
	private static void count() { metres = roads.length(); parts = roads.parts(); }

	static void tick(Minecraft mc) {
		while (pause.consumeClick()) if (on && mc.player != null) pressPause(feet(mc));
		while (undo.consumeClick()) if (on) { pressUndo(); count(); }
		while (delete.consumeClick()) if (on) { pressDelete(looked, mc.hasShiftDown()); looked = null; count(); }
		if (!on) return;
		if (mc.player == null || mc.level == null) { if (dirty) { cut(); roads.save(); } on = false; roads = null; return; }
		tick++;
		String area = Guide.area(mc);
		if (mc.level != world) {                                                                    // another server, maybe another island
			if (dirty) { cut(); roads.save(); dirty = false; }
			cutQuiet(); tickBefore = null;
			if (area.isEmpty()) return;                                                                // its name comes a moment later
			world = mc.level;
			if (!area.equals(roads.area)) { open(area); say(area); } else if (state == State.RECORDING) state = State.WAITING;
		}
		if (!area.equals(roads.area) && !area.isEmpty()) { if (dirty) { cut(); roads.save(); } open(area); say(area); }
		var me = mc.player;
		boolean firm = me.onGround() || me.onClimbable() || me.isInWater();
		Pads.Pad flown = Pads.flown; Pads.flown = null;
		if (!me.isPassenger() && !me.getAbilities().flying) step(REAL, feet(mc), firm, flown);
		if (tick % 20 == 0) { count(); if (tick % 200 == 0 && dirty) { roads.save(); dirty = false; } }
		if (tick % 3 == 0) looked = lookedAt(mc);
		draw(mc);
	}
	private static double[] feet(Minecraft mc) { return new double[]{mc.player.getX(), mc.player.getY(), mc.player.getZ()}; }

	private static final World REAL = new World() {
		@Override public boolean clear(double[] a, double[] b) {
			var mc = Minecraft.getInstance();
			return mc.level.clip(new ClipContext(new Vec3(a[0], a[1] + 1.2, a[2]), new Vec3(b[0], b[1] + 1.2, b[2]), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
		}
		@Override public boolean walk(double[] a, double[] b) {
			double boost = Way.strength;
			Way.strength = 1.25;                                                                        // others have no God Potion
			try {
				Way w = new Way(Minecraft.getInstance().level, BlockPos.containing(a[0], a[1] + .5, a[2]), BlockPos.containing(b[0], b[1] + .5, b[2]), false);
				w.go(6_000_000L);
				double far = Roads.far(a[0], a[1], a[2], b[0], b[1], b[2]);
				if (!w.reached || Way.length(w.cells(), 0) > far * 2 + 4) return false;
				List<Way.Cell> c = w.cells();
				for (int i = 0; i + 1 < c.size(); i++) if (c.get(i).floor - c.get(i + 1).floor > HIGH && !c.get(i).floats()) return false;      // a drop is not a walk
				return true;
			} finally { Way.strength = boost; }
		}
	};

	/** The road you look at: the one that runs nearest to the middle of your screen. */
	private static Roads.Link lookedAt(Minecraft mc) {
		Vec3 eye = mc.player.getEyePosition(), dir = mc.player.getViewVector(1);
		Roads.Link best = null; double least = .07;                                                 // as an angle, so far away ones are not harder to hit
		for (Roads.Link l : roads.links) {
			int n = Math.max(1, (int) (l.length() / .7));
			if (l.a.far(new double[]{eye.x, eye.y, eye.z}) > 40 && l.b.far(new double[]{eye.x, eye.y, eye.z}) > 40) continue;
			for (int i = 0; i <= n; i++) {
				double[] p = l.at(i / (double) n);
				double x = p[0] - eye.x, y = p[1] + .1 - eye.y, z = p[2] - eye.z, along = x * dir.x + y * dir.y + z * dir.z;
				if (along < 1 || along > 32) continue;
				double off = Math.sqrt(Math.max(0, x * x + y * y + z * z - along * along)) / along;
				if (off < least) { least = off; best = l; }
			}
		}
		return best;
	}
	private static final int GREEN = 0xFF7BE08A, YELLOW = 0xFFFFD75E, ORANGE = 0xFFFF9A4A, VIOLET = 0xFFC79BFF, PINK = 0xFFFF9CCB, RED = 0xFFFF4D4D;
	private static void draw(Minecraft mc) {
		double[] me = feet(mc);
		for (Roads.Link l : roads.links) {
			boolean fly = l.there == Roads.FLY;
			if (l.a.far(me) > 72 && l.b.far(me) > 72) continue;
			int most = Math.max(l.there, l.back), color = l == looked ? RED : fly ? VIOLET : l.there == Roads.NO || l.back == Roads.NO || most == Roads.DROP ? ORANGE : most == Roads.HARD ? YELLOW : GREEN;
			Vec3 a = new Vec3(l.a.x, l.a.y + .12, l.a.z), b = new Vec3(l.b.x, l.b.y + .12, l.b.z);
			if (fly) {                                                                                  // an arch, like the flight
				Vec3 was = a; double high = Math.max(6, a.distanceTo(b) * .25);
				for (int i = 1; i <= 16; i++) { double t = i / 16.0; Vec3 q = a.lerp(b, t).add(0, Math.sin(Math.PI * t) * high, 0); Gizmos.line(was, q, color, 5f); was = q; }
				continue;
			}
			Gizmos.line(a, b, color, l == looked ? 10f : 6f);
			if (color == ORANGE && a.distanceTo(b) > .5) {                                             // which way you can go
				Vec3 end = l.back == Roads.NO || l.there == Roads.DROP ? b : a, begin = end == b ? a : b, dir = end.subtract(begin).normalize(), side = dir.cross(new Vec3(0, 1, 0));
				if (side.lengthSqr() < .01) side = new Vec3(1, 0, 0);
				side = side.normalize().scale(.35);
				Vec3 tip = begin.lerp(end, .6), foot = tip.subtract(dir.scale(.6));
				Gizmos.line(tip, foot.add(side), color, 6f); Gizmos.line(tip, foot.subtract(side), color, 6f);
			}
		}
		for (Roads.Node n : roads.nodes) if (n.links.size() != 2 && n.far(me) < 48) { double s = n.links.size() > 2 ? .22 : .14; Vec3 c = new Vec3(n.x, n.y + .12, n.z); Gizmos.line(c.add(-s, 0, 0), c.add(s, 0, 0), 0xFFFFFFFF, 14f); }      // crossings and ends
		if (from != null) { Vec3 a = new Vec3(from.x, from.y + .14, from.z), b = new Vec3(me[0], me[1] + .14, me[2]); if (a.distanceTo(b) < 40) Gizmos.line(a, b, PINK, 7f); }
	}

	/** The small panel at the left side of the screen. */
	static void hud(GuiGraphicsExtractor g) {
		var mc = Minecraft.getInstance();
		if (!on || roads == null || mc.gui.screen() != null) return;
		var font = mc.font;
		boolean fresh = System.currentTimeMillis() - noteAt < 2500;
		String what = fresh && !note.isEmpty() ? note : state == State.RECORDING ? road != null ? "On a known road" : "Recording" : state == State.PAUSED ? "Paused" : "Walk back onto a road";
		int dot = state == State.RECORDING ? road != null ? GREEN : RED : 0xFFB9AFC6;
		List<String> l = new ArrayList<>(List.of("Mapping: " + roads.area, what, String.format(java.util.Locale.ROOT, "%,.0f blocks of road", metres) + (parts > 1 ? ", " + parts + " separate parts" : ""),
			"[" + key(pause) + "] " + (state == State.RECORDING ? "pause" : state == State.PAUSED ? "record" : "start a new road here"), "[" + key(undo) + "] undo", "[" + key(delete) + "] take away the red road"));
		int w = 0;
		for (String s : l) w = Math.max(w, font.width(s));
		int x = 6, y = g.guiHeight() / 2 - 38, h = l.size() * 11 + 9;
		g.fill(x, y, x + w + 24, y + h, 0xD01B1424); g.fill(x, y, x + 2, y + h, PINK);
		for (int i = 0; i < l.size(); i++) {
			int ty = y + 6 + i * 11 + (i > 2 ? 0 : -1);
			if (i == 1) g.fill(x + 8, ty + 1, x + 14, ty + 7, dot);
			g.text(font, l.get(i), x + (i == 1 ? 18 : 8), ty, i == 0 ? 0xFFFFD9EC : i < 3 ? 0xFFFFFFFF : 0xFFC9BFD6, true);
		}
	}

	// ---------- for the tests ----------
	static void testOpen(String area) { roads = new Roads(area); before.clear(); cutQuiet(); tickBefore = null; state = State.RECORDING; walked = sinceSnapshot = 0; dirty = false; }
	static void testClose() { roads = null; on = false; dirty = false; }
	/** A walk in a made-up world, and what was written down of it. Up to 1.3 blocks you step up or down, everything else needs a drop or a boost. */
	private static double[] at;
	private static final World FLAT = new World() {
		@Override public boolean clear(double[] a, double[] b) { return true; }
		@Override public boolean walk(double[] a, double[] b) { return Math.abs(a[1] - b[1]) <= HIGH && Math.hypot(a[0] - b[0], a[2] - b[2]) < 5; }
	};
	private static void to(World w, double x, double y, double z) {
		if (at == null) { at = new double[]{x, y, z}; step(w, at, true, null); return; }
		int n = Math.max(1, (int) Math.ceil(Roads.far(at[0], at[1], at[2], x, y, z) / .6));
		double[] a = at;
		for (int i = 1; i <= n; i++) { double t = i / (double) n; at = new double[]{a[0] + (x - a[0]) * t, a[1] + (y - a[1]) * t, a[2] + (z - a[2]) * t}; step(w, at, true, null); }
	}
	private static void leap(World w, double x, double y, double z) {
		double[] a = at;
		for (int i = 1; i < 8; i++) step(w, new double[]{a[0] + (x - a[0]) * i / 8, Math.max(a[1], y) + 1, a[2] + (z - a[2]) * i / 8}, false, null);
		for (double h = Math.max(a[1], y) + 1; h > y; h -= 2) step(w, new double[]{x, h, z}, false, null);
		at = new double[]{x, y, z}; step(w, at, true, null);
	}
	static String sum() { count(); return String.format(java.util.Locale.ROOT, "%d points %d roads %.0f long %d parts %s", roads.nodes.size(), roads.links.size(), metres, parts, state); }
	static List<String> test() {
		List<String> out = new ArrayList<>();
		testOpen("Hub"); at = null;
		to(FLAT, 0, 64, 0); to(FLAT, 40, 64, 0); to(FLAT, 40, 64, 30); to(FLAT, 40, 64, 0); to(FLAT, 20, 64, 0);
		cut(); count(); double there = metres; state = State.RECORDING;
		out.add("there and back: " + sum());
		to(FLAT, 20, 64, 0); to(FLAT, 20, 64, -20); to(FLAT, 60, 64, -20); to(FLAT, 60, 64, 20); to(FLAT, 40, 64, 20);
		long crossings = roads.nodes.stream().filter(n -> n.links.size() > 2).count();
		out.add("around the block: " + sum() + ", crossings " + crossings);
		to(FLAT, 40, 64, 30); leap(FLAT, 40, 58, 33); to(FLAT, 40, 58, 45);
		out.add("down a cliff: " + sum() + ", drops " + roads.links.stream().filter(l -> l.there == Roads.DROP && l.back == Roads.NO).count());
		leap(FLAT, 40, 61, 47); to(FLAT, 50, 61, 47);
		out.add("up with a boost: " + sum() + ", high ones " + roads.links.stream().filter(l -> l.there == Roads.HARD && l.back == Roads.DROP).count());
		at = new double[]{100, 64, 100}; step(FLAT, at, true, null); to(FLAT, 110, 64, 100);
		out.add("teleported: " + sum());
		pressPause(at); to(FLAT, 120, 64, 100); cut();
		out.add("a new one there: " + sum());
		String all = roads.text(); Roads again = new Roads("Hub"); again.read(all);
		out.add("the file: " + (again.text().equals(all) ? "same" : "different") + " " + all.length());
		pressUndo(); out.add("undone: " + sum());
		Roads.Link l = roads.near(new double[]{60, 64, 0}, 1, 1, null).link();
		pressDelete(l, false); out.add("one away: " + sum());
		pressUndo(); pressDelete(roads.near(new double[]{60, 64, 0}, 1, 1, null).link(), true); out.add("up to the crossings: " + sum());
		testClose();
		return out;
	}
	/** Shows a small walked net in the world, for the pictures. */
	static void testShow(double x, double y, double z) {
		testOpen("The Farming Islands"); at = null;
		to(FLAT, x, y, z); to(FLAT, x + 8, y, z); to(FLAT, x + 14, y, z + 5); to(FLAT, x + 14, y, z + 16); to(FLAT, x + 3, y, z + 16); to(FLAT, x + 3, y, z); to(FLAT, x + 8, y, z); to(FLAT, x + 14, y, z + 5); to(FLAT, x + 14, y, z + 10);
		leap(FLAT, x + 18, y - 2, z + 10); to(FLAT, x + 24, y - 2, z + 12); leap(FLAT, x + 25, y, z + 15); to(FLAT, x + 22, y, z + 18);
		on = true; world = Minecraft.getInstance().level; tickBefore = null; cut(); state = State.RECORDING; count();
	}
}
