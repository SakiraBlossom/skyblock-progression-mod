package com.sakirablossom.sbpqol;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Hold the zoom key and the world comes closer; the mouse wheel brings it closer still or lets it go back. Let go and all is as before; the next time it is as close as you left it, or always the same (a setting).
 * Only the picture changes (the field of view), and the mouse turns as much slower as things are closer, so aiming feels the same.
 */
public final class Zoom {
	private Zoom() {}

	static final double LEAST = 1.5, MOST = 40;
	static KeyMapping key;
	/** For the tests: as if the key were held. */
	public static boolean testHeld;
	private static boolean was, wheeled;
	/** How many times closer it should be while the key is held, and how close it is right now and was one tick ago (it glides). */
	private static double wanted = 4;
	private static float now = 1, before = 1;

	static boolean held(Minecraft mc) {
		return QolMod.config().zoom && mc.player != null && mc.gui.screen() == null && (testHeld || key != null && key.isDown());
	}

	/** Once per game tick. */
	static void tick(Minecraft mc) {
		boolean held = held(mc);
		if (held && !was) wanted = Math.clamp(QolMod.config().zoomTimes, LEAST, MOST);      // every new press starts where the last one ended, or always at the same
		if (!held && was && wheeled) { wheeled = false; QolMod.config().save(); }
		was = held;
		before = now;
		float to = held ? (float) wanted : 1f;
		now += (to - now) * .45f;
		if (Math.abs(to - now) < .01f) now = to;
	}

	/** The mouse wheel while zooming: one notch is a fifth closer or further. True when the wheel was used up here (the hotbar then stays where it is). */
	public static boolean scroll(double notches) {
		Minecraft mc = Minecraft.getInstance();
		if (notches == 0 || !held(mc)) return false;
		wanted = Math.clamp(wanted * Math.pow(1.2, notches), LEAST, MOST);
		if (QolMod.config().zoomKeeps) { QolMod.config().zoomTimes = wanted; wheeled = true; }      // kept for the next time, also after a restart
		return true;
	}

	/** How many times closer the picture is at this moment between two ticks. 1 is no zoom. */
	public static float times(float partialTick) { return before + (now - before) * Math.clamp(partialTick, 0f, 1f); }

	/** The field of view the game worked out, made narrower by the zoom. */
	public static float fov(float fov, float partialTick) {
		float t = times(partialTick);
		if (t <= 1.001f || fov <= 0 || fov >= 179) return fov;
		return (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(fov) / 2) / t));
	}

	/** The mouse lock: while it is on, moving the mouse does not turn your view (for farming in a straight line). A key of yours switches it. */
	public static boolean locked;
	static KeyMapping lockKey;

	/** For the tests. */
	public static String testState() { return String.format(java.util.Locale.ROOT, "zoom %.2f wanted %.2f", now, wanted); }
}
