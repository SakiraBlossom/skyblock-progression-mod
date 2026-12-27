package com.sakirablossom.sbpqol;

/**
 * Keeps the cursor where it was when one menu closes and the next one opens. In between the game takes hold of the mouse for a moment, as it does while
 * you play, and puts the cursor in the middle of the window when it lets go again. Nothing is clicked and nothing is sent.
 */
public final class Cursor {
	private Cursor() {}

	/**
	 * A menu that opens later than this after the last one closed is a new start: then the cursor begins in the middle, as always. When the server
	 * takes longer and you have not looked around or walked in the meantime, it is still the next menu of the same click.
	 */
	private static final long SOON_MS = 1200, SLOW_MS = 6000;
	private static double x, y;
	private static double[] stood = {};
	private static long left = -1;
	/** For the tests: how often it was put back. */
	public static int kept = 0, put = 0;

	/** Minecraft 26.3 and later, where the system gives the cursor back at the place where it was taken. */
	private static final boolean LATER = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").map(m -> {
		try { return m.getMetadata().getVersion().compareTo(net.fabricmc.loader.api.Version.parse("26.3")) >= 0; } catch (net.fabricmc.loader.api.VersionParsingException e) { return false; }
	}).orElse(false);
	public static boolean holds() { return LATER && QolMod.config().cursor; }

	/** The game takes the mouse: the cursor was here. */
	public static void taken(double atX, double atY) { x = atX; y = atY; left = System.nanoTime() / 1_000_000; stood = stand(); }

	private static double[] stand() { var p = net.minecraft.client.Minecraft.getInstance().player; return p == null ? new double[0] : new double[]{p.getX(), p.getZ(), p.getYRot(), p.getXRot()}; }
	private static boolean still() {
		double[] now = stand();
		return now.length == 4 && stood.length == 4 && Math.hypot(now[0] - stood[0], now[1] - stood[1]) < .5 && Math.abs(now[2] - stood[2]) < .5 && Math.abs(now[3] - stood[3]) < .5;
	}

	/** The game gives the cursor back. Where it should be, or null: in the middle, as the game does it. */
	public static double[] given() {
		long since = System.nanoTime() / 1_000_000 - left;
		if (!QolMod.config().cursor || left < 0 || since > SOON_MS && (since > SLOW_MS || !still())) return null;
		kept++;
		return new double[]{x, y};
	}
}
