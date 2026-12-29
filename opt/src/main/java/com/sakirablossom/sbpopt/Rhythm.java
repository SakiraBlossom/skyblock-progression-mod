package com.sakirablossom.sbpopt;

/**
 * Notices when things stop arriving. In a busy place, like a dungeon, something comes about twenty times a second, so a third of a second of silence means
 * something. On an empty island a whole second of silence is normal. That is why a gap only counts when it was busy right before it.
 * All times are in milliseconds.
 */
final class Rhythm {
	static final double GAP = 350;
	private static final int MOMENTS = 30;
	private static final double WITHIN = 2500;
	private final double[] last = new double[MOMENTS];
	private int at, known;

	/** Something arrived. Answers how long it was silent before, or 0 when that means nothing. */
	synchronized double arrived(double now) {
		double before = known == 0 ? now : last[(at + MOMENTS - 1) % MOMENTS], gap = now - before;
		if (known > 0 && gap < 12) return 0;                                                 // the same moment: things come in bundles
		double counts = gap > GAP && busy() ? gap : 0;
		last[at] = now; at = (at + 1) % MOMENTS; known = Math.min(MOMENTS, known + 1);
		return counts;
	}
	/** Was it busy when the last thing arrived? */
	private boolean busy() { return known == MOMENTS && last[(at + MOMENTS - 1) % MOMENTS] - last[at] < WITHIN; }
	/** How long it has been silent now, or 0 when that means nothing. */
	synchronized double silent(double now) { return known > 0 && busy() ? now - last[(at + MOMENTS - 1) % MOMENTS] : 0; }
	synchronized void clear() { at = known = 0; }
}
