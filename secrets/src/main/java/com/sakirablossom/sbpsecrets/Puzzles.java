/*
 * Skyblock Progression Secrets
 * Copyright (C) 2026 SakiraBlossom
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details: the file LICENSE, or <https://www.gnu.org/licenses/>.
 *
 * Where the boards, levers and buttons of these three puzzles are inside their rooms, the answers of the quiz and
 * the lever times of the Water Board (watertimes.json) come from Skyblocker (LGPL-3.0); the numbers of fairy souls are counted
 * from the NotEnoughUpdates data repository (MIT),
 * see assets/skyblock-progression-secrets/dungeons/catacombs/NOTICE.md. The code is written for this mod.
 */
package com.sakirablossom.sbpsecrets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Three dungeon puzzles that can only be helped with when the room's plan is known: the Quiz, Ice Path (the silverfish) and the
 * Water Board. This class only works out what to show; the Skyblock Progression GUI mod draws it, and only when its puzzle helpers
 * are switched on. Nothing is ever clicked, pulled or sent.
 * <p>
 * What it hands over, one entry each:
 * a line of text for the dungeon corner ("text", words, color, a moment or 0: until then "{t}" in the words is the time left),
 * a marker in the world ("mark", x, y, z, kind, words, color, the moment it turns to those words or 0),
 * a line in the world ("line", x, y, z, x, y, z, color, whether it ends in an arrow head).
 */
final class Puzzles {
	private Puzzles() {}

	/** Turns a spot of a room's plan into the block of your world and back. */
	interface Turn {
		BlockPos at(int x, int y, int z);
		int planX(int x, int z);
		int planZ(int x, int z);
	}

	private static final int GREEN = 0xFF57E05A, RED = 0xFFFF6B5E, YELLOW = 0xFFFFE96B, ICE = 0xFF6FD3FF;

	static void reset() {
		answers = List.of(); letter = ""; answer = "";
		times = null; waterOver = false; waterStart = 0; waterTurn = null; PULLED.clear(); CLICKED.clear(); beatOf = -1; waterState = "water none";
		fishState = "fish none";
	}

	/** Called a few times a second: what to show right now. room is the room's file name, or null when the room is not known. */
	static List<Object[]> hints(Minecraft mc, String room, Turn turn) {
		List<Object[]> out = new ArrayList<>();
		quiz(mc, out, "trivia-room".equals(room) ? turn : null);
		if ("ice-silverfish-room".equals(room)) icePath(mc, out, turn); else fishState = "fish none";
		if ("water-puzzle".equals(room)) water(mc, out, turn);
		return out;
	}

	// ---------- the Quiz ----------

	private static final Pattern QUESTION = Pattern.compile("^ +([A-Za-z,' ]*\\?)$"), CHOICE = Pattern.compile("^ +([\u24D0\u24D1\u24D2]) ([a-zA-Z0-9 ]+)$"),
		ORUO = Pattern.compile("^\\[STATUE] Oruo the Omniscient: (\\w+ answered Question #\\d correctly!|I bestow upon you all the power of a hundred years!|Yikes)$");
	/**
	 * A question and the answers that are right. The numbers of fairy souls are counted from the list of the NotEnoughUpdates data
	 * repository (December 2026). Should Hypixel change a number, none of the three answers fits any more and nothing is shown.
	 */
	private static final Map<String, List<String>> ANSWERS = new HashMap<>();
	static {
		ANSWERS.put("What is the status of The Watcher?", List.of("Stalker"));
		ANSWERS.put("What is the status of Bonzo?", List.of("New Necromancer"));
		ANSWERS.put("What is the status of Scarf?", List.of("Apprentice Necromancer"));
		ANSWERS.put("What is the status of The Professor?", List.of("Professor"));
		ANSWERS.put("What is the status of Thorn?", List.of("Shaman Necromancer"));
		ANSWERS.put("What is the status of Livid?", List.of("Master Necromancer"));
		ANSWERS.put("What is the status of Sadan?", List.of("Necromancer Lord"));
		for (String who : new String[]{"Maxor", "Goldor", "Storm", "Necron", "Maxor, Storm, Goldor, and Necron"}) ANSWERS.put("What is the status of " + who + "?", List.of("The Wither Lords"));
		ANSWERS.put("Which brother is on the Spider's Den?", List.of("Rick"));
		ANSWERS.put("What is the name of Rick's brother?", List.of("Pat"));
		ANSWERS.put("glass?", List.of("Wool Weaver"));
		ANSWERS.put("What is the name of the person that upgrades pets?", List.of("Kat"));
		ANSWERS.put("What is the name of the lady of the Nether?", List.of("Elle"));
		ANSWERS.put("Which villager in the Village gives you a Rogue Sword?", List.of("Jamie"));
		ANSWERS.put("How many unique minions are there?", List.of("69 Minions"));
		ANSWERS.put("Which of these enemies does not spawn in the Spider's Den?", List.of("Zombie Spider", "Cave Spider", "Wither Skeleton", "Dashing Spooder", "Broodfather", "Night Spider"));
		ANSWERS.put("Which of these monsters only spawns at night?", List.of("Zombie Villager", "Ghast"));
		String[][] souls = {{"total Fairy Souls are there", "295"}, {"Fairy Souls are there in Hub", "81"}, {"Fairy Souls are there in The Hub", "81"}, {"Fairy Souls are there in Spider's Den", "19"},
			{"Fairy Souls are there in The End", "12"}, {"Fairy Souls are there in The Park", "12"}, {"Fairy Souls are there in The Farming Islands", "20"}, {"Fairy Souls are there in Crimson Isle", "29"},
			{"Fairy Souls are there in Deep Caverns", "22"}, {"Fairy Souls are there in Gold Mine", "15"}, {"Fairy Souls are there in Golemforge", "15"}, {"Fairy Souls are there in Jerry's Workshop", "5"},
			{"Fairy Souls are there in Dungeon Hub", "7"}};
		for (String[] q : souls) ANSWERS.put("How many " + q[0] + "?", List.of(q[1] + " Fairy Souls"));
		ANSWERS.put("Which of these is not a dragon in The End?", List.of("Zoomer Dragon", "Weak Dragon", "Stonk Dragon", "Holy Dragon", "Boomer Dragon", "Booger Dragon", "Older Dragon", "Elder Dragon", "Stable Dragon", "Professor Dragon"));
	}
	/** Where the three answers are in the quiz room: a block with a button next to it. */
	private static final int[][] CHOICES = {{20, 70, 6}, {15, 70, 9}, {10, 70, 6}};
	private static List<String> answers = List.of();
	private static String letter = "", answer = "";

	/** SkyBlock's calendar started on 11 June 2019; one of its years lasts 124 hours. */
	private static int year() { return (int) Math.floorDiv(System.currentTimeMillis() - 1560275700000L, 446400000L) + 1; }

	/** A line of chat. Oruo asks a question and then lists three answers; the right one is remembered until he speaks again. */
	static void chat(String raw) {
		String text = raw.replaceAll("\u00A7.", "");
		if (ORUO.matcher(text).matches()) { letter = ""; answer = ""; answers = List.of(); return; }
		Matcher m = QUESTION.matcher(text);
		if (m.matches()) {
			String q = m.group(1).trim();
			answers = q.equals("What SkyBlock year is it?") ? List.of("Year " + year()) : ANSWERS.getOrDefault(q, List.of());
			letter = ""; answer = "";
			return;
		}
		m = CHOICE.matcher(text);
		if (m.matches() && answers.contains(m.group(2).trim())) { letter = m.group(1); answer = m.group(2).trim(); }
	}

	private static void quiz(Minecraft mc, List<Object[]> out, Turn turn) {
		if (letter.isEmpty()) return;
		int n = letter.charAt(0) - '\u24D0';
		String plain = String.valueOf((char) ('A' + n));
		out.add(new Object[]{"text", "Quiz: " + plain + "  \u00B7  " + answer, GREEN, 0L});
		if (turn == null || n < 0 || n > 2) return;
		BlockPos block = turn.at(CHOICES[n][0], CHOICES[n][1], CHOICES[n][2]), button = null;
		for (Direction d : Direction.Plane.HORIZONTAL) if (mc.level.getBlockState(block.relative(d)).is(BlockTags.BUTTONS)) button = block.relative(d);
		BlockPos p = button != null ? button : block;
		out.add(new Object[]{"mark", p.getX() + .5, p.getY() + (button != null ? .75 : 1.1), p.getZ() + .5, "answer", plain, GREEN, 0L});
	}

	// ---------- Ice Path: the silverfish ----------

	private static String fishState = "fish none";

	/**
	 * The silverfish slides over a board of 17 by 17 squares until it bumps into something, and has to end in the middle of the far row.
	 * Shows the shortest way: every stretch as a line, the first one with an arrow head.
	 */
	private static void icePath(Minecraft mc, List<Object[]> out, Turn turn) {
		boolean[][] wall = new boolean[17][17];
		for (int row = 0; row < 17; row++) for (int col = 0; col < 17; col++) wall[row][col] = !mc.level.getBlockState(turn.at(23 - col, 67, 24 - row)).isAir();
		BlockPos mid = turn.at(15, 67, 16);
		Entity fish = null;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("silverfish") || e.distanceToSqr(mid.getX() + .5, mid.getY(), mid.getZ() + .5) > 14 * 14) continue;
			if (fish == null || e.distanceToSqr(mid.getX() + .5, mid.getY(), mid.getZ() + .5) < fish.distanceToSqr(mid.getX() + .5, mid.getY(), mid.getZ() + .5)) fish = e;
		}
		if (fish == null) { fishState = "fish none"; return; }
		BlockPos f = fish.blockPosition();
		int row = 24 - turn.planZ(f.getX(), f.getZ()), col = 23 - turn.planX(f.getX(), f.getZ());
		if (row < 0 || col < 0 || row > 16 || col > 16) { fishState = "fish off the board"; return; }
		int[] way = slide(wall, row, col);
		if (way == null) { fishState = "fish no way"; return; }
		fishState = "fish " + (way.length - 1) + " pushes";
		for (int i = 0; i + 1 < way.length; i++) {
			BlockPos a = turn.at(23 - way[i] % 17, 67, 24 - way[i] / 17), b = turn.at(23 - way[i + 1] % 17, 67, 24 - way[i + 1] / 17);
			out.add(new Object[]{"line", a.getX() + .5, a.getY() + .12, a.getZ() + .5, b.getX() + .5, b.getY() + .12, b.getZ() + .5, i == 0 ? 0xFFFFFFFF : ICE, i == 0});
		}
	}

	/** The fewest slides from a square to the middle three squares of row 0. A square is row * 17 + column. */
	static int[] slide(boolean[][] wall, int row, int col) {
		int n = wall.length, start = row * n + col;
		int[] before = new int[n * n];
		java.util.Arrays.fill(before, -2);
		before[start] = -1;
		ArrayDeque<Integer> open = new ArrayDeque<>(List.of(start));
		int[][] ways = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
		while (!open.isEmpty()) {
			int at = open.poll(), r = at / n, c = at % n;
			if (r == 0 && c >= 7 && c <= 9) {
				ArrayDeque<Integer> back = new ArrayDeque<>();
				for (int p = at; p >= 0; p = before[p]) back.addFirst(p);
				int[] out = new int[back.size()];
				int i = 0;
				for (int v : back) out[i++] = v;
				return out;
			}
			for (int[] w : ways) {
				int nr = r, nc = c;
				while (nr + w[0] >= 0 && nr + w[0] < n && nc + w[1] >= 0 && nc + w[1] < n && !wall[nr + w[0]][nc + w[1]]) { nr += w[0]; nc += w[1]; }
				int to = nr * n + nc;
				if (before[to] == -2) { before[to] = at; open.add(to); }
			}
		}
		return null;
	}

	// ---------- the Water Board ----------

	/** The seven levers: the block each one moves on the board, where the lever is, and where its first block sits below the water's entrance in each of the four boards. */
	private enum Lever {
		COAL("coal_block", 20, 61, 10, new int[][]{{0, -2, 0}, {2, -1, 1}, null, {5, -1, 0}}),
		GOLD("gold_block", 20, 61, 15, new int[][]{{1, -1, 0}, {3, -2, 0}, {-4, -1, 1}, {1, 0, 0}}),
		QUARTZ("quartz_block", 20, 61, 20, new int[][]{{1, -4, 1}, {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}}),
		DIAMOND("diamond_block", 10, 61, 20, new int[][]{{0, -5, 1}, {-2, -1, 0}, {-1, 0, 1}, {-3, -4, 1}}),
		EMERALD("emerald_block", 10, 61, 15, new int[][]{{-1, -10, 1}, {1, 0, 1}, {-6, 0, 0}, {1, -4, 0}}),
		TERRACOTTA("terracotta", 10, 61, 10, new int[][]{{-1, -1, 1}, {0, -3, 1}, null, {-4, -5, 1}}),
		WATER("", 15, 60, 5, null);

		final String block; final int x, y, z; final int[][] first;
		Lever(String block, int x, int y, int z, int[][] first) { this.block = block; this.x = x; this.y = y; this.z = z; this.first = first; }
	}
	/** Where the water comes in, at the top of the board. */
	private static final int IN_X = 15, IN_Y = 78, IN_Z = 26;

	private static final String[] LEVER_NAMES = {"Coal", "Gold", "Quartz", "Diamond", "Emerald", "Clay", "Water"};
	/**
	 * The server's time in milliseconds: 50 for each of its ticks. Every two seconds it is checked whether the server's ticks really come in
	 * (at least 24 of the 40 there should be); where they don't, as in a world of your own, your own ticks count.
	 */
	private static long serverMs = 1_000_000;
	private static boolean byServer;
	private static int heard, own;

	static void serverTick() { heard++; if (byServer) serverMs += 50; }

	private static JsonObject waterTimes;
	private static EnumMap<Lever, List<Double>> times;
	private static final EnumMap<Lever, Boolean> PULLED = new EnumMap<>(Lever.class);
	private static boolean waterOver;
	private static long waterStart;
	private static Turn waterTurn;
	private static String waterState = "water none";
	/** Your own click on a lever, by the server's clock. The times of a plan count from the click on the water lever to the click on each lever, not from the moments the server answers. */
	private static final EnumMap<Lever, Long> CLICKED = new EnumMap<>(Lever.class);
	/** How long the server takes to answer a click, measured on your own pulls: taken off when somebody else pulled a lever. */
	private static long answerMs = 150;
	/** The count-in for the next pull: which pull it belongs to, and the last beat that was played (3, 2, 1, then 0 for "now"). */
	private static long beatOf = -1;
	private static int beatDone = 4;

	private static String name(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }

	/** The three doors that are still shut, of five: "012" for the first three. */
	private static String doors(Minecraft mc, Turn turn) {
		StringBuilder shut = new StringBuilder();
		for (int i = 0; i < 5; i++) if (!mc.level.getBlockState(turn.at(15, 57, 19 - i)).isAir()) shut.append(i);
		return shut.toString();
	}

	/**
	 * The Water Board: there are four boards, and three of five doors are shut. For every such case there is a list of moments at which to
	 * pull each lever so that one run of the water opens all three doors. Each lever gets a marker: PULL when it is its turn, WAIT on the
	 * water lever while others must be set first and START once it is the water's turn, "at 7.9s" on a lever whose turn comes later, and a
	 * countdown once the water runs. Lines of text say in plain words which step you are at, which lever is next and how many pulls are
	 * still to come. The countdowns go by the server's clock (see serverTick), because that is what the water runs by.
	 */
	private static void water(Minecraft mc, List<Object[]> out, Turn turn) {
		if (waterOver) return;
		if (times == null) {
			waterTurn = turn;
			Set<String> near = new HashSet<>();
			for (int x = -1; x <= 1; x++) for (int y = -1; y <= 0; y++) for (int z = 0; z <= 1; z++) near.add(name(mc.level.getBlockState(turn.at(IN_X + x, IN_Y + y, IN_Z + z))));
			int board = near.contains("gold_block") && near.contains("terracotta") ? 1 : near.contains("emerald_block") && near.contains("quartz_block") ? 2
				: near.contains("quartz_block") && near.contains("diamond_block") ? 3 : near.contains("gold_block") && near.contains("quartz_block") ? 4 : 0;
			if (board == 0) { waterState = "water board not known"; return; }                 // perhaps not everything is there yet: look again next time
			String shut = doors(mc, turn);
			if (shut.isEmpty()) { waterOver = true; waterState = "water solved"; return; }
			// water that still runs (a try that went wrong, or somebody was faster): wait for it to run out, then there is a new plan
			for (int x = 6; x <= 24; x++) for (int y = 58; y <= 81; y++) if (name(mc.level.getBlockState(turn.at(x, y, 26))).equals("water")) {
				waterState = "water already runs";
				out.add(new Object[]{"text", "Water: switch the water off and let it run out, then you get a new plan", YELLOW, 0L});
				return;
			}
			if (shut.length() != 3) {
				waterState = "water doors " + shut;
				out.add(new Object[]{"text", "Water: " + shut.length() + " of 5 doors are shut. There is only a plan for 3, so this one is by hand", 0xFFB8B2C4, 0L});
				return;
			}
			try {
				if (waterTimes == null) try (Reader r = new InputStreamReader(Puzzles.class.getResourceAsStream("/assets/skyblock-progression-secrets/dungeons/watertimes.json"), StandardCharsets.UTF_8)) {
					waterTimes = JsonParser.parseReader(r).getAsJsonObject();
				}
				JsonObject plan = waterTimes.getAsJsonObject(String.valueOf(board)).getAsJsonObject(shut);
				EnumMap<Lever, List<Double>> made = new EnumMap<>(Lever.class);
				for (Lever l : Lever.values()) {
					List<Double> t = new ArrayList<>();
					if (plan.has(l.name().toLowerCase(Locale.ROOT))) for (JsonElement e : plan.getAsJsonArray(l.name().toLowerCase(Locale.ROOT))) t.add(e.getAsDouble());
					// a lever that somebody has pulled already has to be pulled once more, or once less
					int[] o = l.first == null ? null : l.first[board - 1];
					if (o != null && !name(mc.level.getBlockState(turn.at(IN_X + o[0], IN_Y + o[1], IN_Z + o[2]))).equals(l.block)) { if (t.isEmpty() || t.getFirst() != 0.0) t.addFirst(0.0); else t.removeFirst(); }
					made.put(l, t);
				}
				times = made;
				PULLED.clear();
				SecretsMod.LOG.info("Water Board: board {}, doors {} shut, plan {}", board, shut, made);
				waterState = "water board " + board + " doors " + shut;
			} catch (Exception e) { waterOver = true; waterState = "water no times"; SecretsMod.LOG.warn("Couldn't read the lever times of the Water Board", e); return; }
		}
		if (waterStart != 0 && doors(mc, turn).isEmpty()) {
			waterOver = true; waterState = "water solved";
			SecretsMod.LOG.info("Water Board: solved {} s after the water started", String.format(Locale.ROOT, "%.2f", (serverMs - waterStart) / 1000.0));
			return;
		}
		boolean setFirst = false;
		for (Lever l : Lever.values()) if (l != Lever.WATER && !times.get(l).isEmpty() && times.get(l).getFirst() == 0.0) setFirst = true;
		// every pull that is still to come once the water runs, the soonest first: a lever can be in here more than once
		List<double[]> later = new ArrayList<>();
		for (Lever l : Lever.values()) if (l != Lever.WATER) for (double t : times.get(l)) if (waterStart != 0 || t != 0.0) later.add(new double[]{t, l.ordinal()});
		later.sort(java.util.Comparator.comparingDouble(a -> a[0]));
		long wall = System.currentTimeMillis();
		// in plain words, what to do right now and what is still to come, so that nobody walks away too early
		if (waterStart == 0) {
			out.add(new Object[]{"text", setFirst ? "Water: step 1, pull every lever marked PULL" : "Water: step 2, pull the water lever (START)", setFirst ? YELLOW : GREEN, 0L});
			if (!later.isEmpty()) {
				StringBuilder then = new StringBuilder("Then " + later.size() + (later.size() == 1 ? " timed pull: " : " timed pulls: "));
				for (int i = 0; i < later.size(); i++) then.append(i > 0 ? ", " : "").append(LEVER_NAMES[(int) later.get(i)[1]]).append(String.format(Locale.ROOT, " %.1fs", later.get(i)[0]));
				out.add(new Object[]{"text", then.toString(), 0xFFB8B2C4, 0L});
			}
		} else if (later.isEmpty()) out.add(new Object[]{"text", "Water: all levers done, just wait", GREEN, 0L});
		else out.add(new Object[]{"text", "Water: next " + LEVER_NAMES[(int) later.getFirst()[1]] + " lever in {t}" + (later.size() > 1 ? "  \u00B7  " + (later.size() - 1) + " more after it" : "  \u00B7  the last one"), YELLOW,
			wall + waterStart + (long) (later.getFirst()[0] * 1000) - serverMs});
		StringBuilder state = new StringBuilder(waterStart == 0 ? "water waiting:" : "water running:");
		for (Lever l : Lever.values()) {
			List<Double> t = times.get(l);
			if (t.isEmpty()) continue;
			double first = t.getFirst();
			String words;
			int color;
			long due = 0;
			if (waterStart != 0) { words = "PULL"; color = GREEN; due = wall + waterStart + (long) (first * 1000) - serverMs; }
			else if (first != 0.0) { words = String.format(Locale.ROOT, "at %.1fs", first); color = 0xFFB8B2C4; }     // its turn comes that long after the water starts
			else if (l == Lever.WATER) { words = setFirst ? "WAIT" : "START"; color = setFirst ? RED : GREEN; }
			else { words = "PULL"; color = GREEN; }
			BlockPos p = turn.at(l.x, l.y, l.z);
			out.add(new Object[]{"mark", p.getX() + .5, p.getY() + .9, p.getZ() + .5, "lever", words, color, due});
			state.append(' ').append(l.name().toLowerCase(Locale.ROOT)).append('=').append(words).append(due != 0 ? "@" + String.format(Locale.ROOT, "%.1f", first) : "");
		}
		waterState = state.toString();
	}

	/** Every tick: has a lever been pulled, by you or by somebody else? A real lever says so itself. */
	static void fast(Minecraft mc) {
		if (!byServer) serverMs += 50;
		if (++own >= 40) { byServer = heard >= 24; heard = 0; own = 0; }
		if (times == null || waterOver || waterTurn == null || mc.level == null) return;
		for (Lever l : Lever.values()) {
			if (times == null) return;                                    // the water was switched off just now: the board is looked at afresh
			BlockState s = mc.level.getBlockState(waterTurn.at(l.x, l.y, l.z));
			if (!s.hasProperty(BlockStateProperties.POWERED)) { PULLED.remove(l); continue; }
			boolean on = s.getValue(BlockStateProperties.POWERED);
			Boolean was = PULLED.put(l, on);
			if (was == null || was == on) continue;
			// your own pull counts from your click; somebody else's from the moment it shows, less the time the server takes to answer
			Long click = CLICKED.remove(l);
			if (click != null && serverMs - click <= 2000) { answerMs = Math.clamp((answerMs * 3 + (serverMs - click)) / 4, 0, 600); pulled(mc, l, click, true); }
			else pulled(mc, l, serverMs - answerMs, false);
		}
		beat(mc);
	}

	/**
	 * The count-in for the next timed pull: three short clicks, half a second apart, and a bright note at the moment itself. Pulling on the
	 * beat is far more exact than waiting for a word to change and then reacting. Only sounds of the game itself, and only for you.
	 */
	private static void beat(Minecraft mc) {
		if (times == null || waterStart == 0 || waterOver) return;
		Lever next = null;
		double first = Double.MAX_VALUE;
		for (Lever l : Lever.values()) if (l != Lever.WATER && !times.get(l).isEmpty() && times.get(l).getFirst() < first) { first = times.get(l).getFirst(); next = l; }
		if (next == null) return;
		long left = waterStart + (long) (first * 1000) - serverMs, id = next.ordinal() * 1_000_000L + (long) (first * 100);
		if (id != beatOf) { beatOf = id; beatDone = 4; }
		int beat = left <= 0 ? 0 : left <= 500 ? 1 : left <= 1000 ? 2 : left <= 1500 ? 3 : 4;
		if (beat >= beatDone) return;
		beatDone = beat;
		if (left < -400) return;                                              // long overdue: no late note on top
		mc.getSoundManager().play(beat == 0 ? net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f)
			: net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f));
	}

	/** You used a block: a lever of the board, perhaps. A real lever says by itself when it has moved; your click only gives the moment. */
	static void used(Minecraft mc, BlockPos at) {
		if (times == null || waterOver || waterTurn == null || mc.level == null) return;
		for (Lever l : Lever.values()) if (waterTurn.at(l.x, l.y, l.z).equals(at)) {
			if (mc.level.getBlockState(at).hasProperty(BlockStateProperties.POWERED)) CLICKED.put(l, serverMs); else pulled(mc, l, serverMs, true);
			return;
		}
	}

	private static void pulled(Minecraft mc, Lever l, long at, boolean yours) {
		if (times == null) return;
		List<Double> t = times.get(l);
		SecretsMod.LOG.info("Water Board: the {} lever was pulled {} ({}); its times were {}; doors shut: {}", LEVER_NAMES[l.ordinal()],
			waterStart == 0 ? "before the water ran" : String.format(Locale.ROOT, "%.2f s after the water started", (at - waterStart) / 1000.0),
			yours ? "by you, counted from your click; the server answers in about " + answerMs + " ms" : "by somebody else", t, doors(mc, waterTurn));
		if (waterStart != 0 && l == Lever.WATER) {
			// the water was switched off: that try is over. The board is looked at afresh, so the next try gets a plan of its own.
			SecretsMod.LOG.info("Water Board: the water was switched off; a new plan comes once it has run out");
			times = null; waterStart = 0; PULLED.clear(); CLICKED.clear(); beatOf = -1; waterState = "water none";
			return;
		}
		if (waterStart == 0 && l != Lever.WATER && (t.isEmpty() || t.getFirst() != 0.0)) { t.addFirst(0.0); return; }       // pulled although it wasn't its turn: it has to go back
		if (!t.isEmpty()) t.removeFirst();
		if (waterStart == 0 && l == Lever.WATER) { waterStart = at; beatOf = -1; SecretsMod.LOG.info("Water Board: the water runs; time is kept by {}", byServer ? "the server's ticks" : "your own clock"); }
	}

	/** For the tests. */
	static String state() { return (letter.isEmpty() ? "quiz none" : "quiz " + letter + " " + answer) + " | " + fishState + " | " + waterState; }
}
