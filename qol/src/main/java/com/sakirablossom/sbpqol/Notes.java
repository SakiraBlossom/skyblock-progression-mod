package com.sakirablossom.sbpqol;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small list at the left edge with what you would otherwise look up again and again: your commissions and how far each is (from the
 * player list, where Hypixel writes them), your slayer quest (from the board at the side), and how long your fishing line has been
 * out. Everything on it is something the game already shows you somewhere; it is only put where you can see it while you play.
 */
public final class Notes {
	private Notes() {}

	/** One row: its words, its color, and how full its bar is (0 to 1, or -1 for none). */
	record Row(String text, int color, float bar) {}

	private static final Pattern COMMISSION = Pattern.compile("^(.+): (\\d+(?:\\.\\d+)?%|DONE)$"), PROGRESS = Pattern.compile("^\\(?[\\d,.kKmM]+/[\\d,.kKmM]+\\)? .+$");
	private static final int TITLE = 0xFFFFD75A, TEXT = 0xFFE8E8EE, GOOD = 0xFF57E05A, BAD = 0xFFFF6B6B;
	private static final boolean WITH_GUI = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyblock-progression-gui");
	/** Where the list starts when it stands under the GUI mod's bars: that mod says how far down they reach (the mana vat hangs lower than the mana bar). */
	private static int underBars() {
		Object bottom = net.fabricmc.loader.api.FabricLoader.getInstance().getObjectShare().get("skyblock-progression-gui:bars-bottom");
		return Math.max(66, bottom instanceof Integer b ? b + 4 : 66);
	}
	private static List<Row> rows = List.of();
	private static long castAt, bossAt, bossTook, miniUntil;
	private static String miniName = "";
	private static final Pattern MINI = Pattern.compile("^SLAYER MINI-BOSS (.+) has spawned!$");

	/** A line arrives in the chat: Hypixel says so when a slayer mini-boss has spawned. The list shows it for a few seconds, with a ring. */
	static void chat(String line) {
		if (!QolMod.config().noteSlayer || !QolMod.onSkyblock()) return;
		Matcher m = MINI.matcher(plain(line).trim());
		if (!m.find()) return;
		miniName = m.group(1);
		miniUntil = System.currentTimeMillis() + 8000;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, .7f));
	}
	private static boolean bite, rang, dungeon;
	/** For the tests: the player list and the board at the side as they would be on Hypixel, and a fishing line that is out since this time. */
	public static List<String> testTab, testSide;
	public static long testCast, testNow;
	public static boolean testBite;

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyblock-progression-qol", "notes"), (g, t) -> draw(g));
	}

	private static String plain(String s) { return s.replaceAll("\u00A7.", ""); }
	/** "0:07", "1:23". */
	static String minutes(long seconds) { return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60; }

	static List<String> tab(Minecraft mc) {
		if (testTab != null) return testTab;
		List<String> out = new ArrayList<>();
		if (mc.getConnection() == null) return out;
		List<PlayerInfo> all = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
		all.sort(Comparator.comparing((PlayerInfo p) -> p.getTeam() == null ? "" : p.getTeam().getName()).thenComparing(p -> p.getProfile().name(), String.CASE_INSENSITIVE_ORDER));      // the order you see them in
		for (PlayerInfo p : all) if (p.getTabListDisplayName() != null) out.add(plain(p.getTabListDisplayName().getString()));
		return out;
	}

	static List<String> side(Minecraft mc) {
		if (testSide != null) return testSide;
		List<String> out = new ArrayList<>();
		if (mc.level == null) return out;
		var sb = mc.level.getScoreboard();
		Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (obj == null) return out;
		record Line(int score, String text) {}
		List<Line> all = new ArrayList<>();
		for (ScoreHolder h : sb.getTrackedPlayers()) {
			var scores = sb.listPlayerScores(h);
			if (!scores.containsKey(obj)) continue;
			PlayerTeam team = sb.getPlayersTeam(h.getScoreboardName());
			String t = team == null ? h.getScoreboardName() : team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString();
			all.add(new Line(scores.getInt(obj), plain(t).trim()));
		}
		all.sort((a, b) -> b.score() - a.score());
		for (Line l : all) if (!l.text().isEmpty()) out.add(l.text());
		return out;
	}

	/** Twice a second: read the lists. Every tick: the fishing line. */
	static void tick(Minecraft mc, boolean slow) {
		Config c = QolMod.config();
		if (mc.player == null || !QolMod.onSkyblock()) { rows = List.of(); castAt = 0; bite = rang = false; return; }
		// the fishing line: out since when, and is Hypixel's "!!!" standing over it?
		boolean out = c.noteFishing && (testCast > 0 || mc.player.fishing != null);
		if (!out) { castAt = 0; bite = rang = false; }
		else {
			if (castAt == 0) castAt = testCast > 0 ? testCast : System.currentTimeMillis();
			boolean now = testBite;
			if (!now && mc.player.fishing != null && mc.level != null)
				for (Entity e : mc.level.entitiesForRendering())
					if (e instanceof ArmorStand a && a.getCustomName() != null && a.distanceToSqr(mc.player.fishing) < 9 && plain(a.getCustomName().getString()).contains("!!!")) { now = true; break; }
			bite = now;
			if (bite && !rang) { rang = true; mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.6f)); }
			if (!bite) rang = false;
		}
		if (!slow) return;
		List<Row> list = new ArrayList<>();
		boolean inDungeon = false;
		for (String l : side(mc)) if (l.contains("The Catacombs")) inDungeon = true;
		dungeon = inDungeon;
		if (c.noteCommissions) {
			List<String> tab = tab(mc);
			boolean in = false, title = false;
			for (String s : tab) {
				if (in) {
					if (!s.startsWith(" ")) break;
					Matcher m = COMMISSION.matcher(s.trim());
					if (!m.matches()) continue;
					if (!title) { title = true; list.add(new Row("Commissions", TITLE, -1)); }
					boolean done = m.group(2).equals("DONE");
					float part = done ? 1 : Math.clamp(Float.parseFloat(m.group(2).replace("%", "")) / 100f, 0f, 1f);
					list.add(new Row(" " + m.group(1) + "  " + (done ? "done" : m.group(2)), done ? GOOD : TEXT, part));
				} else if (s.trim().startsWith("Commissions")) in = true;
			}
		}
		if (c.noteSlayer) {
			List<String> side = side(mc);
			for (int i = 0; i + 1 < side.size(); i++) {
				if (!side.get(i).equals("Slayer Quest")) continue;
				list.add(new Row(side.get(i + 1), TITLE, -1));
				String p = i + 2 < side.size() ? side.get(i + 2) : "";
				// the fight is timed: from the moment the board says "Slay the boss!" until it says "Boss slain!"
				long now = System.currentTimeMillis();
				if (p.equals("Slay the boss!")) { if (bossAt == 0) bossAt = now; bossTook = 0; list.add(new Row(" " + p + " " + minutes((now - bossAt) / 1000), BAD, -1)); }
				else if (p.equals("Boss slain!")) { if (bossAt > 0) { bossTook = Math.max(1, (now - bossAt) / 1000); bossAt = 0; } list.add(new Row(" " + p + (bossTook > 0 ? " in " + minutes(bossTook) : ""), GOOD, -1)); }
				else { bossAt = 0; bossTook = 0; if (PROGRESS.matcher(p).matches()) list.add(new Row(" " + p, TEXT, -1)); }
				break;
			}
		}
		if (c.noteSlayer && System.currentTimeMillis() < miniUntil) list.add(new Row("Mini-boss: " + miniName, BAD, -1));
		long clock = testNow > 0 ? testNow : System.currentTimeMillis() / 1000;
		if (c.noteClock) list.add(new Row(Events.dateAndTime(clock), TEXT, -1));
		if (c.noteEvents > 0 && !dungeon) {                                  // in a dungeon run nobody needs the calendar
			List<String[]> coming = Events.lines(testNow > 0 ? testNow : System.currentTimeMillis() / 1000, c.noteEvents);
			if (!coming.isEmpty() && c.noteEvents >= 2) list.add(new Row("Coming up", TITLE, -1));
			for (String[] e : coming) list.add(new Row((c.noteEvents >= 2 ? " " : "") + e[0], e[1].equals("1") ? GOOD : e[1].equals("2") ? TITLE : TEXT, -1));
		}
		rows = list;
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Config c = QolMod.config();
		if (mc.player == null || !QolMod.onSkyblock()) return;
		List<Row> list = new ArrayList<>(rows);
		if (c.noteFishing && castAt > 0) {
			double s = (System.currentTimeMillis() - castAt) / 1000.0;
			if (bite) list.add(new Row("!!! Reel in", BAD, -1));
			else list.add(new Row(String.format(java.util.Locale.ROOT, "Fishing %.1fs", s), s >= 20 ? TITLE : TEXT, -1));
		}
		if (Zoom.locked) list.add(new Row("Mouse locked", BAD, -1));
		if (c.noteAngles) list.add(new Row(String.format(java.util.Locale.ROOT, "Yaw %.1f  Pitch %.1f", net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot()), TEXT, -1));
		if (list.isEmpty()) return;
		int wide = 0;
		for (Row r : list) wide = Math.max(wide, mc.font.width(r.text()));
		// Where it sits. With the GUI mod the left edge holds your hotbar, effects and pickups and the right edge is free under the bars;
		// without it the top left corner is free and the right edge holds Hypixel's board.
		// In a dungeon the GUI mod's map and team stand under the bars, so there the list moves to the middle of the left edge.
		int place = c.notePlace == 1 || c.notePlace == 2 ? c.notePlace : WITH_GUI ? dungeon ? 3 : 2 : 1;
		int high = list.size() * 11 + 4, x = place == 2 ? g.guiWidth() - wide - 13 : place == 3 ? 8 : 4, y = place == 2 ? (WITH_GUI ? underBars() : 44) : place == 3 ? (g.guiHeight() - high) / 2 : 4;
		g.fill(x, y, x + wide + 9, y + high, 0x90101016);
		if (place == 2) g.fill(x + wide + 8, y, x + wide + 9, y + high, 0xFFE58CC2); else g.fill(x, y, x + 1, y + high, 0xFFE58CC2);
		for (int i = 0; i < list.size(); i++) {
			Row r = list.get(i);
			int ry = y + 3 + i * 11;
			g.text(mc.font, r.text(), x + 5, ry, r.color(), false);
			if (r.bar() >= 0) { g.fill(x + 9, ry + 9, x + 5 + wide, ry + 10, 0xFF2A2A34); g.fill(x + 9, ry + 9, x + 9 + Math.round((wide - 4) * r.bar()), ry + 10, r.bar() >= 1 ? GOOD : TITLE); }
		}
	}

	/** For /sbpqol status: how much the list could read just now. */
	static String status(Minecraft mc) {
		return "player list " + tab(mc).size() + " lines, board at the side " + side(mc).size() + " lines, list " + rows.size() + " rows" + (dungeon ? ", in a dungeon" : "");
	}

	/** For the tests: the mini-boss line goes away at once. */
	public static void testQuiet() { miniUntil = 0; }

	/** For the tests: the rows as text. */
	public static String testRows() {
		StringBuilder b = new StringBuilder();
		for (Row r : rows) b.append(r.text().trim()).append(" | ");
		if (castAt > 0) b.append(bite ? "bite" : "fishing");
		return b.toString().trim();
	}
}
