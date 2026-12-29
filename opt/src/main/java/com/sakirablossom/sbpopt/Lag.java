package com.sakirablossom.sbpopt;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.resources.Identifier;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Says who lags: Hypixel, your connection or your PC. A small sign shows while it happens, and after a dungeon run one line in your own chat sums it up.
 * It only listens to when things arrive. Nothing is sent, not even a ping.
 */
public final class Lag {
	private Lag() {}

	private static volatile boolean listening;
	private static volatile long heard;
	private static final Queue<long[]> STEPS = new ConcurrentLinkedQueue<>();
	private static final Queue<double[]> GAPS = new ConcurrentLinkedQueue<>();
	private static final Rhythm RHYTHM = new Rhythm();

	static double ms(long nano) { return nano / 1e6; }

	/** On the network's own thread, for everything that arrives: so a slow PC does not make it look late. */
	public static void arrived(Packet<?> p) {
		if (!listening) return;
		long now = System.nanoTime();
		heard = now;
		double silent = RHYTHM.arrived(ms(now));
		if (silent > 0) GAPS.add(new double[]{ms(now) - silent, ms(now)});
		if (p instanceof ClientboundSetTimePacket t) STEPS.add(new long[]{now, t.gameTime()});
		else if (p instanceof ClientboundBundlePacket b) for (Packet<?> one : b.subPackets()) if (one instanceof ClientboundSetTimePacket t) STEPS.add(new long[]{now, t.gameTime()});
	}

	private static LagMath math = new LagMath(), run;
	private static Object level;
	private static long levelAt, tickAt, endAt;
	private static double frames, looks; private static int fewest = Integer.MAX_VALUE;
	private static long gcBefore;

	private static long gc() { long t = 0; for (var g : ManagementFactory.getGarbageCollectorMXBeans()) if (!g.getName().contains("Concurrent")) t += Math.max(0, g.getCollectionTime()); return t; }

	static void tick(Minecraft mc) {
		long now = System.nanoTime();
		boolean on = OptMod.onSkyblock() && mc.level != null && (OptMod.config().lagSign || OptMod.config().lagSummary || Check.running());
		// also when it only turns out a moment after joining that this is SkyBlock
		if (mc.level != level || on != listening) { level = mc.level; levelAt = now; heard = 0; tickAt = 0; STEPS.clear(); GAPS.clear(); RHYTHM.clear(); math = new LagMath(); run = null; endAt = 0; listening = on; }
		if (!on) return;
		boolean settled = ms(now - levelAt) > 5000;                                     // joining a world is always bumpy
		double since = tickAt == 0 ? 50 : ms(now - tickAt);
		if (settled && since > 170 && mc.isWindowActive()) hang(ms(tickAt) + 50, ms(now));
		tickAt = now;
		for (long[] s; (s = STEPS.poll()) != null; ) { math.beat(ms(s[0]), s[1]); if (run != null) run.beat(ms(s[0]), s[1]); }
		for (double[] g; (g = GAPS.poll()) != null; ) if (settled) { math.quiet(g[0], g[1]); if (run != null) run.quiet(g[0], g[1]); }
		int before = math.verdicts.size();
		math.settle(ms(now));
		if (run != null) run.settle(ms(now));
		for (int i = before; i < math.verdicts.size(); i++) { var v = math.verdicts.get(i); if (v.long_() >= 300) OptMod.LOG.info("lag: {} for {} s, server speed {}%", v.who(), one(v.long_()), Math.round(100 * math.speed(0))); }
		if (OptMod.dungeon() && run == null && endAt == 0) begin();
		if (run != null && endAt == 0 && ms(now - notedAt) > 30_000) { notedAt = now; OptMod.LOG.info("lag so far: {}, server speed {}%", words(run), Math.round(100 * run.speed(0))); }
		if (run != null && settled && since < 170) { int f = mc.getFps(); if (f > 0) { frames += f; looks++; fewest = Math.min(fewest, f); } }
		if (endAt != 0 && run != null && ms(now - endAt) > LagMath.SETTLE + 1500) { summary(mc); run = null; }
	}
	private static void hang(double from, double to) { math.hang(from, to); if (run != null) run.hang(from, to); }

	private static long notedAt;
	private static void begin() { run = new LagMath(); frames = looks = 0; fewest = Integer.MAX_VALUE; gcBefore = gc(); notedAt = System.nanoTime(); }
	/** The chat says when the run really begins (Mort hands out the map; what was before is only the wait at the door) and when it is over. */
	static void chat(String text) {
		if (run == null || endAt != 0) return;
		String s = text.replaceAll("\u00A7.", "").trim();
		if (s.startsWith("[NPC] Mort: Here, I found this map")) { OptMod.LOG.info("lag before the start: {}", words(run)); begin(); }
		else if (s.startsWith("Team Score:")) endAt = System.nanoTime();
	}
	/** For the tests: chat lines, and what was counted for the run after them. */
	public static String testChat(String... lines) { if (run == null) begin(); run.beat(0, 0); run.beat(1000, 20); int before = run.testBeats(); for (String l : lines) chat(l); String s = before + ">" + run.testBeats() + (endAt != 0 ? " over" : ""); endAt = 0; run = null; return s; }

	private static String one(double ms) { return String.format(Locale.ROOT, "%.1f", ms / 1000); }
	/** "Hypixel 6.4 s (3 times, longest 2.1 s), your connection 0 s, your PC 0.3 s" */
	static String words(LagMath m) {
		double hypixel = Math.max(m.hypixel(), m.sum[0]);
		boolean slow = hypixel - m.sum[0] > 2000;
		String how = (m.times[0] > 0 ? "stood still " + times(m.times[0]) + ", longest " + one(m.longest[0]) + " s" : "") + (slow ? m.times[0] > 0 ? ", slow for the rest" : "ran slowly" : "");
		String s = "Hypixel " + one(hypixel) + " s" + (how.isEmpty() ? "" : " (" + how + ")");
		s += ", your connection " + one(m.sum[1]) + " s" + (m.times[1] > 0 ? " (" + times(m.times[1]) + ")" : "");
		return s + ", your PC " + one(m.sum[2]) + " s" + (m.times[2] > 0 ? " (" + times(m.times[2]) + ")" : "");
	}
	private static String times(int n) { return n == 1 ? "once" : n + " times"; }
	private static void summary(Minecraft mc) {
		String fps = looks == 0 ? "" : ", " + Math.round(frames / looks) + " FPS on average, lowest " + fewest;
		OptMod.LOG.info("lag of this run: {}{}, garbage collection {} ms, memory {} of {} MB", words(run), fps, gc() - gcBefore, (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20, Runtime.getRuntime().maxMemory() >> 20);
		if (!OptMod.config().lagSummary || mc.player == null) return;
		boolean calm = Math.max(run.hypixel(), run.sum[0]) + run.sum[1] + run.sum[2] < 500;
		mc.player.sendSystemMessage(Component.literal("\u00A7b[Optimizations] \u00A7f" + (calm ? "No lag worth mentioning in this run" : "Lag in this run: " + words(run)) + "\u00A77" + fps + "."));
	}

	// ---------- the sign ----------

	static void register() { HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyblock-progression-optimizations", "lag"), (g, t) -> draw(g)); }
	/** What the sign says right now, or nothing. */
	static String sign(double now) {
		if (!listening || heard == 0 || ms(System.nanoTime() - levelAt) < 5000) return "";
		double quiet = RHYTHM.silent(now);
		if (quiet > 700) return "Nothing comes from Hypixel: " + one(quiet) + " s";
		if (!math.verdicts.isEmpty()) {
			var v = math.verdicts.getLast();
			double ago = now - v.at() - (v.who() == LagMath.Who.PC ? 0 : LagMath.SETTLE + 1100);
			if (ago < 3500 && v.long_() >= 450) return switch (v.who()) { case HYPIXEL -> "Hypixel stood still for " + one(v.long_()) + " s"; case CONNECTION -> "Your connection hung for " + one(v.long_()) + " s"; case PC -> "Your PC hung for " + one(v.long_()) + " s"; };
		}
		double speed = math.speed(now);
		return speed < .85 ? "Hypixel is slow: " + Math.round(speed * 100) + "% speed" : "";
	}
	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!OptMod.config().lagSign || mc.player == null) return;
		String s = testSign != null ? testSign : sign(ms(System.nanoTime()));
		if (s.isEmpty()) return;
		// with the GUI mod the middle of the lower edge is free (your hotbar is at the top left there)
		boolean gui = FabricLoader.getInstance().isModLoaded("skyblock-progression-gui");
		int w = mc.font.width(s) + 12, x = (g.guiWidth() - w) / 2, y = gui ? g.guiHeight() - 20 : 6, color = s.startsWith("Your PC") ? 0xFF8FD8F0 : s.startsWith("Your conn") ? 0xFFFFD75A : 0xFFFF9A7A;
		g.fill(x, y, x + w, y + 14, 0xB0101016); g.fill(x, y, x + 1, y + 14, color); g.fill(x + w - 1, y, x + w, y + 14, color);
		g.text(mc.font, s, x + 6, y + 3, color, false);
	}

	// ---------- for the tests ----------
	public static String testSign;
	/** Plays a made-up run: how it reads in the end. kind 0: calm, 1: the server stands still for 2 s, 2: the line hangs for 1 s, 3: the PC hangs for 0.5 s, 4: the server runs at 70%. */
	public static String testRun(int kind) {
		LagMath m = new LagMath();
		double lost = 0;
		for (int s = 0; s <= 60; s++) {
			double at = s * 1000 + (s % 3) * 12;                                          // a little jitter
			if (kind == 1 && s >= 30) at += 2000;
			if (kind == 2 && s == 30) at += 900;
			if (kind == 4) lost = s * 300;
			m.beat(at, 1000 + Math.round((s * 1000 - lost) / 50));
			if (kind == 1 && s == 30) m.quiet(at - 2080, at - 40);
			if (kind == 2 && s == 30) m.quiet(at - 1000, at - 10);
			if (kind == 3 && s == 30) { m.hang(at - 500, at); m.quiet(at - 480, at - 10); }
			m.settle(at);
		}
		return words(m) + " | " + Math.round(m.speed(0) * 100) + "%";
	}
	/** A busy place and then silence, an empty island, and one bundle a second: only the first silence means something. */
	public static String testRhythm() {
		StringBuilder out = new StringBuilder();
		for (int kind = 0; kind < 3; kind++) {
			Rhythm r = new Rhythm();
			double t = 1000; int gaps = 0;
			for (int i = 0; i < 200; i++) {
				t += kind == 0 ? i == 100 ? 900 : 50 : kind == 1 ? 400 + i % 7 * 90 : i % 20 == 0 ? 980 : 1;
				if (r.arrived(t) > 0) gaps++;
			}
			out.append(gaps).append(r.silent(t + 1000) > 0 ? "+" : "-");
		}
		return out.toString();
	}
	/** For the tests: silences that were taken for lag. */
	public static int testVerdicts() { int n = 0; for (var v : math.verdicts) if (v.who() != LagMath.Who.PC) n++; return n; }
	/** For the tests: how many beats of the server's step counter were heard, or -1 when nothing arrives. */
	public static int testBeats() { return heard == 0 ? -1 : math.testBeats(); }
}
