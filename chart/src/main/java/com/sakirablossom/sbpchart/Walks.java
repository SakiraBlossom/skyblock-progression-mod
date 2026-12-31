package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Only for players who said yes to "Help us map the roads?" (see RoadsAsk): notes where you walk on the public islands and sends it to our website every few
 * minutes. What is sent is the name of the island and the points of your way, nothing else: no name, no id, no time, nothing about others.
 */
final class Walks {
	private Walks() {}

	/** Islands that are the same for everybody. Never your own island or garden, never dungeons, and not the Crystal Hollows: they are new every time. */
	private static final Set<String> PUBLIC = Set.of("Hub", "The Farming Islands", "The Park", "Galatea", "Gold Mine", "Deep Caverns", "Dwarven Mines", "Spider's Den", "The End", "Crimson Isle", "The Rift", "Dungeon Hub", "Jerry's Workshop", "Backwater Bayou");
	/** How you got to a point: on foot, with a leap up or over a gap, down a drop, or with a launch pad. */
	static final int WALK = 0, LEAP = 1, DROP = 2, PAD = 3;
	private static final double HIGH = 1.3, BEND = .45, LONGEST = 10;
	private static final int LONG_WALK = 200, SEND_AT = 300, MOST = 500, KEEP = 2000, SEEN = 3;
	private static final long EVERY = 5 * 60_000L;
	private static final String TO = "https://skyblockprogression.com/api/mod/roads";
	/** In our own tests nothing is ever sent. */
	private static final boolean TEST = FabricLoader.getInstance().isDevelopmentEnvironment() || System.getProperty("fabric.client.gametest") != null;

	/** What the recorder has to know about the world. The tests have a world of their own. */
	interface World { /** Is there ground all along between the two, so that you could also have walked? */ boolean ground(double[] a, double[] b); }

	// ---------- the recorder ----------
	private static String area = "";
	/** The walk that is going on: points in tenths of a block, and how you got there. */
	private static List<int[]> walk = new ArrayList<>();
	/** Where you were since the last point; the last place you stood; where you were a tick ago. */
	private static final List<double[]> raw = new ArrayList<>();
	private static double[] stood, before;
	private static int air;
	/** Places you have been to often in this session: they are known well enough. */
	private static final Map<Long, Integer> seen = new HashMap<>();
	private static long cell;
	/** Finished walks that wait to be sent. */
	private static final List<List<int[]>> ready = new ArrayList<>();

	private static int points() { int n = 0; for (List<int[]> w : ready) n += w.size(); return n; }
	private static int t(double v) { return (int) Math.round(v * 10); }
	private static void put(double[] p, int how) { walk.add(new int[]{t(p[0]), t(p[1]), t(p[2]), how}); raw.clear(); }
	private static double far(double[] a, double[] b) { return Roads.far(a[0], a[1], a[2], b[0], b[1], b[2]); }
	private static double far(int[] a, int[] b) { return Roads.far(a[0], a[1], a[2], b[0], b[1], b[2]) / 10; }
	static double length(List<int[]> w) { double d = 0; for (int i = 1; i < w.size(); i++) if (w.get(i)[3] != PAD) d += far(w.get(i - 1), w.get(i)); return d; }

	/** The walk ends here. It only counts when it led somewhere: standing around, fishing or a fight is no road. */
	private static void end() {
		if (!walk.isEmpty() && stood != null) { int[] l = walk.getLast(); if (far(l, new int[]{t(stood[0]), t(stood[1]), t(stood[2])}) > .9) put(stood, WALK); }
		double wide = 0;
		for (int[] p : walk) wide = Math.max(wide, far(walk.getFirst(), p));
		if (walk.size() > 1 && wide >= 8) ready.add(walk);
		walk = new ArrayList<>(); raw.clear(); stood = null; air = 0;
		while (points() > KEEP) ready.removeFirst();
	}

	/** One tick: where your feet are, and whether you stand on something (or climb, or swim). */
	static void step(World w, double[] p, boolean firm) {
		if (before != null && far(before, p) > 5) end();                                               // a teleport is no road
		before = p;
		if (!firm) { air++; return; }
		int flew = air; air = 0;
		long c = BlockPos.asLong((int) Math.floor(p[0] / 2), (int) Math.floor(p[1] / 3), (int) Math.floor(p[2] / 2));
		if (c != cell) { cell = c; seen.merge(c, 1, Integer::sum); }
		if (seen.getOrDefault(c, 0) > SEEN) { if (stood != null) { stood = p; end(); } return; }
		if (walk.isEmpty()) { put(p, WALK); stood = p; return; }
		if (stood == null || far(p, stood) < .02) return;
		double up = p[1] - stood[1], wide = Math.hypot(p[0] - stood[0], p[2] - stood[2]);
		if (flew > 1 && (Math.abs(up) > HIGH || wide > 3 && !w.ground(stood, p))) {
			int[] l = walk.getLast(), s = {t(stood[0]), t(stood[1]), t(stood[2])};
			if (far(l, s) > .3) put(stood, WALK);
			put(p, up < -HIGH ? DROP : LEAP);
		} else {
			// a point is only set where the way bends, or when it gets long
			int[] l = walk.getLast(); double[] a = {l[0] / 10.0, l[1] / 10.0, l[2] / 10.0};
			boolean straight = far(a, p) < LONGEST;
			for (int i = 0; i < raw.size() && straight; i++) straight = off(raw.get(i), a, p) < BEND;
			if (!straight && !raw.isEmpty() && far(a, raw.getLast()) > .9) put(raw.getLast(), WALK);
			raw.add(p);
		}
		stood = p;
		if (walk.size() >= LONG_WALK) { end(); put(p, WALK); stood = p; }
	}
	/** How far this place is beside the straight line. */
	private static double off(double[] q, double[] a, double[] b) {
		double vx = b[0] - a[0], vy = b[1] - a[1], vz = b[2] - a[2], len = vx * vx + vy * vy + vz * vz, t = len < 1e-9 ? 0 : Math.clamp(((q[0] - a[0]) * vx + (q[1] - a[1]) * vy + (q[2] - a[2]) * vz) / len, 0, 1);
		return Roads.far(q[0], q[1], q[2], a[0] + vx * t, a[1] + vy * t, a[2] + vz * t);
	}

	private static final World REAL = (a, b) -> {
		var mc = Minecraft.getInstance();
		if (mc.level.clip(new ClipContext(new Vec3(a[0], a[1] + 1.2, a[2]), new Vec3(b[0], b[1] + 1.2, b[2]), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return false;
		int n = (int) Math.ceil(Math.hypot(a[0] - b[0], a[2] - b[2]) / .7);
		if (n > 60) return false;
		for (int i = 1; i < n; i++) {
			double k = i / (double) n, x = a[0] + (b[0] - a[0]) * k, y = a[1] + (b[1] - a[1]) * k, z = a[2] + (b[2] - a[2]) * k;
			boolean floor = false;
			for (int by = (int) Math.floor(y + HIGH); by >= (int) Math.floor(y - HIGH) - 1 && !floor; by--) {
				BlockPos at = BlockPos.containing(x, by, z);
				var shape = mc.level.getBlockState(at).getCollisionShape(mc.level, at);
				if (shape.isEmpty()) continue;
				double top = by + shape.max(Direction.Axis.Y);
				floor = top <= y + HIGH && top >= y - HIGH;
			}
			if (!floor) return false;
		}
		return true;
	};

	// ---------- in the game ----------
	private static ClientLevel world;
	private static long lastSend = System.currentTimeMillis();
	private static int calm;
	private static boolean asked, sending, closed;

	/** You are on SkyBlock and nothing is going on: a good moment for the question. */
	private static boolean goodMoment(Minecraft mc, String area) {
		boolean ok = !area.isEmpty() && !area.contains("Catacombs") && !area.contains("Dungeon") && !area.contains("Kuudra") && mc.gui.screen() == null && mc.player.onGround() && mc.player.hurtTime == 0;
		calm = ok ? calm + 1 : 0;
		return calm > 80;
	}

	static void tick(Minecraft mc, Pads.Pad flown) {
		if (mc.player == null || mc.level == null) { if (world != null) { leave(); world = null; } return; }
		Progress pro = ChartMod.progress();
		String now = Guide.area(mc);
		if (pro.roads() == null) {
			if (!asked && (!TEST || testAuto) && pro.roadsAsked() < 3 && goodMoment(mc, now)) { asked = true; pro.roadsAskedAgain(); ChartMod.askRoads(); }
			return;
		}
		if (!pro.roads()) { if (!walk.isEmpty() || !ready.isEmpty()) forget(); return; }
		if (mc.level != world) { leave(); world = mc.level; area = ""; before = null; }
		if (!now.isEmpty() && !now.equals(area)) { leave(); area = now; before = null; }
		if (!PUBLIC.contains(area)) return;
		var me = mc.player;
		if (me.isPassenger() || me.getAbilities().flying || me.isFallFlying() || me.isSpectator()) { end(); before = null; }
		else {
			double[] p = {me.getX(), me.getY(), me.getZ()};
			if (flown != null) {                                                                        // from the slime to where it lets you down
				end(); before = null;
				BlockPos s = flown.spot();
				ready.add(new ArrayList<>(List.of(new int[]{s.getX() * 10 + 5, s.getY() * 10, s.getZ() * 10 + 5, WALK}, new int[]{t(p[0]), t(p[1]), t(p[2]), PAD})));
			}
			step(REAL, p, me.onGround() || me.onClimbable() || me.isInWater());
		}
		if (points() >= SEND_AT || System.currentTimeMillis() - lastSend > EVERY) { if (System.currentTimeMillis() - lastSend > EVERY) again(); send(); }
	}
	/** Every few minutes the walk that is going on is closed too, and goes on from here. */
	private static void again() { double[] p = stood; if (p == null) return; end(); put(p, WALK); stood = p; }
	/** Away from this island: what you walked there is sent. */
	private static void leave() { end(); if (!area.isEmpty()) send(); ready.clear(); seen.clear(); }
	static void forget() { walk = new ArrayList<>(); raw.clear(); ready.clear(); seen.clear(); stood = before = null; air = 0; }

	// ---------- sending ----------
	private static HttpClient http;
	static String testSent = "", testTo = "";
	static boolean testAuto;

	private static void send() {
		if (ready.isEmpty() || sending || closed || !PUBLIC.contains(area)) return;
		lastSend = System.currentTimeMillis();
		List<List<int[]>> out = new ArrayList<>();
		int n = 0;
		while (!ready.isEmpty() && n + ready.getFirst().size() <= MOST) { n += ready.getFirst().size(); out.add(ready.removeFirst()); }
		Collections.shuffle(out);                                                                       // so not even the order says anything
		String body = body(area, out);
		if (TEST && testTo.isEmpty()) { testSent = body; ChartMod.progress().roadsSent(out.stream().mapToDouble(Walks::length).sum()); return; }
		sending = true;
		if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
		String from = area;
		http.sendAsync(HttpRequest.newBuilder(URI.create(TEST ? testTo : TO)).timeout(Duration.ofSeconds(15)).header("User-Agent", "Skyblock-Progression-Chart").header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.discarding())
			.handle((r, e) -> r == null ? 0 : r.statusCode())
			.thenAccept(code -> Minecraft.getInstance().execute(() -> {
				sending = false;
				if (code == 200) ChartMod.progress().roadsSent(out.stream().mapToDouble(Walks::length).sum());
				else if (code == 400 || code == 413) ChartMod.LOG.info("The website could not read these roads ({}), they are dropped", code);
				else if (code == 404 || code == 410) { closed = true; ChartMod.LOG.info("The website takes no roads right now ({})", code); }
				else if (from.equals(area)) ready.addAll(0, out);                                         // try again later
			}));
	}
	static String body(String area, List<List<int[]>> walks) {
		JsonObject o = new JsonObject();
		o.addProperty("v", 1); o.addProperty("area", area);
		JsonArray all = new JsonArray();
		for (List<int[]> w : walks) { JsonArray l = new JsonArray(); for (int[] p : w) { JsonArray q = new JsonArray(); for (int v : p) q.add(v); l.add(q); } all.add(l); }
		o.add("walks", all);
		return new Gson().toJson(o);
	}

	// ---------- for the tests ----------
	private static double[] at;
	private static void to(World w, double x, double y, double z, double speed) {
		double[] a = at;
		int n = Math.max(1, (int) Math.ceil(far(a, new double[]{x, y, z}) / speed));
		for (int i = 1; i <= n; i++) { double k = i / (double) n; at = new double[]{a[0] + (x - a[0]) * k, a[1] + (y - a[1]) * k, a[2] + (z - a[2]) * k}; step(w, at, true); }
	}
	private static void leap(World w, double x, double y, double z) {
		double[] a = at;
		for (int i = 1; i < 6; i++) step(w, new double[]{a[0] + (x - a[0]) * i / 6, Math.max(a[1], y) + 1, a[2] + (z - a[2]) * i / 6}, false);
		for (double h = Math.max(a[1], y) + 1; h > y; h -= 2) step(w, new double[]{x, h, z}, false);
		at = new double[]{x, y, z}; step(w, at, true);
	}
	private static String take() { end(); String s = ready.stream().map(l -> l.stream().map(p -> p[0] / 10 + "," + p[1] / 10 + "," + p[2] / 10 + (p[3] == 0 ? "" : "!" + p[3])).reduce((a, b) -> a + " " + b).orElse("")).reduce((a, b) -> a + " / " + b).orElse("nothing"); ready.clear(); seen.clear(); before = null; return s; }
	static List<String> test() {
		World flat = (a, b) -> Math.abs(a[1] - b[1]) <= HIGH, gap = (a, b) -> false;
		List<String> out = new ArrayList<>();
		forget();
		at = new double[]{0, 64, 0}; step(flat, at, true); to(flat, 30, 64, 0, .3); to(flat, 30, 64, 20, .3); out.add("round a corner: " + take());
		at = new double[]{0, 64, 0}; step(flat, at, true); to(flat, 10, 64, 0, .3); leap(flat, 18, 64, 0); to(flat, 24, 64, 0, .3); out.add("jumping along: " + take());
		at = new double[]{0, 64, 0}; step(gap, at, true); to(gap, 10, 64, 0, .3); leap(gap, 15, 64, 0); to(gap, 24, 64, 0, .3); out.add("over a gap: " + take());
		at = new double[]{0, 64, 0}; step(flat, at, true); to(flat, 10, 64, 0, .3); leap(flat, 12, 58, 0); to(flat, 24, 58, 0, .3); leap(flat, 25, 61, 0); to(flat, 35, 61, 0, .3); out.add("down and up: " + take());
		at = new double[]{0, 64, 0}; step(flat, at, true); to(flat, 12, 64, 0, .3); at = new double[]{24, 64, 0}; step(flat, at, true); to(flat, 24, 64, 14, .3); out.add("teleported: " + take());
		at = new double[]{0, 64, 0}; step(flat, at, true); for (int i = 0; i < 12; i++) { to(flat, 3, 64, 2, .3); to(flat, 0, 64, 0, .3); } out.add("a fight: " + take());
		at = new double[]{0, 64, 0}; step(flat, at, true); for (int i = 0; i < 12; i++) { to(flat, 20, 64, 0, .3); to(flat, 0, 64, 0, .3); } String s = take(); out.add("farming: " + (s.split(" ").length < 40 ? "short" : "long") + " " + s.split(" ").length);
		forget();
		return out;
	}
	static String testState() { return area + " " + PUBLIC.contains(area) + " walk " + walk.size() + " ready " + ready.size() + "/" + points(); }
	static void testSendNow() { again(); send(); }
}
