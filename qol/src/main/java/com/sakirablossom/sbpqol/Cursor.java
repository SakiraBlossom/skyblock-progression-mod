package com.sakirablossom.sbpqol;

/**
 * Keeps the cursor where it was when one menu closes and the next one opens. In between the game takes hold of the mouse for a moment, as it does while
 * you play, and puts the cursor in the middle of the window when it lets go again. Nothing is clicked and nothing is sent.
 */
public final class Cursor {
	private Cursor() {}

	/** A menu that opens later than this after the last one closed is a new start: then the cursor begins in the middle, as always. */
	private static final long SOON_MS = 1200;
	private static double x, y;
	private static long left = -1;
	/** For the tests: how often it was put back. */
	public static int kept = 0;

	/** Minecraft 26.3 and later, where the system gives the cursor back at the place where it was taken. */
	private static final boolean LATER = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").map(m -> {
		try { return m.getMetadata().getVersion().compareTo(net.fabricmc.loader.api.Version.parse("26.3")) >= 0; } catch (net.fabricmc.loader.api.VersionParsingException e) { return false; }
	}).orElse(false);
	public static boolean holds() { return LATER && QolMod.config().cursor; }

	/** The game takes the mouse: the cursor was here. */
	public static void taken(double atX, double atY) { x = atX; y = atY; left = System.nanoTime() / 1_000_000; }

	/** The game gives the cursor back. Where it should be, or null: in the middle, as the game does it. */
	public static double[] given() {
		if (!QolMod.config().cursor || left < 0 || System.nanoTime() / 1_000_000 - left > SOON_MS) return null;
		kept++;
		return new double[]{x, y};
	}
}
