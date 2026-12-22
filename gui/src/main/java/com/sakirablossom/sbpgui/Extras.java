package com.sakirablossom.sbpgui;

import net.fabricmc.loader.api.FabricLoader;

import java.util.List;
import java.util.function.Supplier;

/**
 * Things an add-on mod can hand to the HUD: marks for the compass, lines for the dungeon corner and small labels for the
 * dungeon map. The add-on names a method for each in its fabric.mod.json; this mod knows nothing else about it.
 */
final class Extras {
	private static Supplier<Object> marks, lines, labels;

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
	/** A line of text and its color. */
	static List<Object[]> lines() { if (lines == null) lines = find("skyblock-progression:dungeon-lines"); return get(lines); }
	/**
	 * For a room of Hypixel's dungeon map (x and y from 0 to 127, the room's width as a fifth value puts it in the room's middle): a short text and its color.
	 * A plain number is the secrets still left in that room and is drawn large; a check mark says none are left.
	 */
	static List<Object[]> labels() { if (testLabels != null) return testLabels; if (labels == null) labels = find("skyblock-progression:map-labels"); return get(labels); }
	/** Only for the tests: labels as an add-on would hand them over. */
	static List<Object[]> testLabels;
}
