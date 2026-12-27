package com.sakirablossom.sbpgui;

import net.fabricmc.loader.api.FabricLoader;

import java.util.List;
import java.util.function.Supplier;

/**
 * Things an add-on mod can hand to the HUD: marks for the compass, lines for the dungeon corner and small labels for the
 * dungeon map. The add-on names a method for each in its fabric.mod.json; this mod knows nothing else about it.
 */
final class Extras {
	private static Supplier<Object> marks, lines, labels, hints, way;

	private Extras() {}

	@SuppressWarnings("unchecked")
	private static Supplier<Object> find(String key) {
		try {
			var found = FabricLoader.getInstance().getEntrypoints(key, Supplier.class);
			if (!found.isEmpty()) return (Supplier<Object>) found.getFirst();
		} catch (RuntimeException e) { GuiMod.LOG.warn("An add-on's {} can't be used", key, e); }
		return () -> List.of();
	}

	@SuppressWarnings("unchecked")
	private static List<Object[]> get(Supplier<Object> from) {
		try { return from.get() instanceof List<?> l ? (List<Object[]>) l : List.of(); } catch (RuntimeException e) { return List.of(); }
	}

	/** x, y, z in the world, a color and a name; the nearest first. */
	static List<Object[]> marks() { if (marks == null) marks = find("skyblock-progression:compass-marks"); return get(marks); }
	/** The goal of the step you follow in the quest book, when it is a spot in the world: x, y, z, what it is, words. Shown without any finder switched on: you asked for the way. */
	static List<Object[]> way() { if (way == null) way = find("skyblock-progression:way-marks"); return get(way); }
	/** A line of text and its color. */
	static List<Object[]> lines() { if (lines == null) lines = find("skyblock-progression:dungeon-lines"); return get(lines); }
	/**
	 * For a room of Hypixel's dungeon map (x and y from 0 to 127, the room's width as a fifth value puts it in the room's middle): a short text and its color.
	 * A plain number is the secrets still left in that room and is drawn large; a check mark says none are left.
	 */
	static List<Object[]> labels() { if (testLabels != null) return testLabels; if (labels == null) labels = find("skyblock-progression:map-labels"); return get(labels); }
	/**
	 * Hints for a dungeon puzzle that only an add-on can work out, because it knows the room's plan. Each one starts with what it is:
	 * "text", words, color, a moment in milliseconds or 0: a line for the dungeon corner; "{t}" in the words becomes the time left until that moment.
	 * "mark", x, y, z, kind ("answer" or "lever"), words, color, a moment in milliseconds: a marker in the world with the words over it; until that moment a countdown is shown in their place (0: no countdown).
	 * "line", x, y, z, x, y, z, color, whether it ends in an arrow head: a line in the world.
	 * They are only shown while the puzzle helpers are switched on.
	 */
	static List<Object[]> hints() { if (hints == null) hints = find("skyblock-progression:world-hints"); return get(hints); }
	/** Only for the tests: labels as an add-on would hand them over. */
	static List<Object[]> testLabels;
}
