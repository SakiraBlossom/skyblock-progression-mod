package com.sakirablossom.sbpgui;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What score a dungeon run stands at right now, worked out by Hypixel's own rules from what the player list and the board at the
 * side already show you: rooms done, secrets, time, crypts, deaths and puzzles. Hypixel only tells you the score at the end; this is
 * the same sum, earlier. It is an estimate: early in a run the number of rooms is not sure yet, so it can move by a few points.
 *
 * This class knows nothing of the game, so the sums can be tried on their own.
 */
final class Score {
	private Score() {}

	private static final Pattern HOURS = Pattern.compile("(\\d+)h"), MINUTES = Pattern.compile("(\\d+)m"), SECONDS = Pattern.compile("(\\d+)s");

	/** How many percent of the secrets a floor asks for, and how many seconds it gives you before the speed points drop. */
	static int[] floor(String name) {
		return switch (name) {
			case "E" -> new int[]{30, 1200};
			case "F1" -> new int[]{30, 600};
			case "F2" -> new int[]{40, 600};
			case "F3" -> new int[]{50, 600};
			case "F4" -> new int[]{60, 720};
			case "F5" -> new int[]{70, 600};
			case "F6" -> new int[]{85, 720};
			case "F7" -> new int[]{100, 840};
			case "M1", "M2", "M3", "M4", "M5" -> new int[]{100, 480};
			case "M6" -> new int[]{100, 600};
			case "M7" -> new int[]{100, 840};
			default -> null;
		};
	}

	/** "05m 12s" or "1h 02m 03s" as seconds. */
	static int seconds(String time) {
		int s = 0;
		Matcher m = HOURS.matcher(time);
		if (m.find()) s += Integer.parseInt(m.group(1)) * 3600;
		m = MINUTES.matcher(time);
		if (m.find()) s += Integer.parseInt(m.group(1)) * 60;
		m = SECONDS.matcher(time);
		if (m.find()) s += Integer.parseInt(m.group(1));
		return s;
	}

	/** The points for speed: all hundred inside the floor's time, then fewer the longer you are over it. */
	static int speed(int seconds, int limit) {
		if (seconds < limit) return 100;
		double over = (seconds - limit) * 100.0 / limit;                  // how many percent over the time
		if (over < 20) return 100 - (int) over / 2;
		if (over < 40) return 100 - (int) (10 + (over - 20) / 4);
		if (over < 50) return 100 - (int) (15 + (over - 40) / 5);
		if (over < 60) return 100 - (int) (17 + (over - 50) / 6);
		return Math.clamp(100 - (int) (18 + 2.0 / 3.0 + (over - 60) / 7), 0, 100);
	}

	/**
	 * The whole score, or -1 while it cannot be told yet (no floor, or no room done).
	 * roomsDone and clearedPercent are what the player list and the board say; roomsToCome are the rooms that are sure to be done by
	 * the end but are not counted yet (the blood room and the boss). openPuzzles are the puzzles not solved (failed or not done). extra are the
	 * points on top of the crypts: 2 for the mimic, 1 for a prince, 1 for a bat, 10 while Paul is mayor.
	 */
	static int total(String floor, int seconds, int clearedPercent, int roomsDone, int roomsToCome, double secretsPercent, int crypts, int deaths, int openPuzzles, int extra) {
		int[] f = floor(floor);
		if (f == null || roomsDone <= 0 || clearedPercent <= 0) return -1;
		int rooms = (int) Math.round(roomsDone / (clearedPercent / 100.0));
		if (rooms <= 0) return -1;
		double part = Math.min(1, (roomsDone + roomsToCome) / (double) rooms);
		int skill = 20 + Math.clamp((int) (80 * part) - 10 * openPuzzles - 2 * deaths, 0, 80);
		int explore = Math.clamp((int) (60 * part), 0, 60) + Math.clamp((int) (40 * Math.min(f[0], secretsPercent) / f[0]), 0, 40);
		int bonus = Math.clamp(crypts, 0, 5) + extra;
		int speed = speed(seconds, f[1]);
		if (floor.equals("E")) return Math.round(speed * .7f) + Math.round(explore * .7f) + Math.round(skill * .7f) + Math.round(bonus * .7f);
		return speed + explore + skill + bonus;
	}

	/**
	 * What still costs points, in a few words: secrets under what the floor asks for, puzzles not solved, crypts under five.
	 * Empty when none of that is missing (or the floor is not known).
	 */
	static String missing(String floor, double secretsPercent, int crypts, int openPuzzles) { return missing(floor, secretsPercent, crypts, openPuzzles, 0); }

	/** The same, and the time: once the run is past the time the floor gives, it says by how much. */
	static String missing(String floor, double secretsPercent, int crypts, int openPuzzles, int seconds) {
		int[] f = floor(floor);
		if (f == null) return "";
		StringBuilder b = new StringBuilder();
		if (secretsPercent < f[0]) b.append("secrets ").append((int) secretsPercent).append(" of ").append(f[0]).append('%');
		if (openPuzzles > 0) b.append(b.isEmpty() ? "" : ", ").append(openPuzzles).append(openPuzzles == 1 ? " open puzzle" : " open puzzles");
		if (crypts < 5) b.append(b.isEmpty() ? "" : ", ").append(Math.max(0, crypts)).append(" of 5 crypts");
		if (seconds >= f[1]) { int over = seconds - f[1]; b.append(b.isEmpty() ? "" : ", ").append(over / 60).append(':').append(over % 60 < 10 ? "0" : "").append(over % 60).append(" too slow"); }
		return b.toString();
	}

	/** The letter Hypixel gives a score. */
	static String grade(int score) { return score >= 300 ? "S+" : score >= 270 ? "S" : score >= 230 ? "A" : score >= 160 ? "B" : score >= 100 ? "C" : "D"; }
	static int color(int score) { return score >= 300 ? 0xFFFFD75A : score >= 270 ? 0xFFFFF1B8 : score >= 230 ? 0xFFC79BFF : score >= 160 ? 0xFF8FE36A : 0xFFCFC4DA; }
}
