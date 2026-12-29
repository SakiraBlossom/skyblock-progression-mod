package com.sakirablossom.sbpopt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;

/**
 * Bursts of particles (a dozen players using abilities at once) can halve your pictures per second for a moment. Each game tick may
 * bring a set number of new particles; past that, only the ones close to you still come, and past four times that, none. What the
 * server tells the game about particles is not touched, so anything that reads those messages still works.
 */
public final class Sparks {
	private Sparks() {}

	private static int thisTick, dropped;

	static void tick() { thisTick = 0; }

	/** A new particle is about to join the world: true when it should be left out. */
	public static boolean drop(Particle p) {
		int most = Boost.particles(OptMod.config().particles);
		if (most <= 0 || !OptMod.onSkyblock()) return false;
		if (++thisTick <= most) return false;
		if (thisTick <= most * 4) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gameRenderer.mainCamera().position().distanceToSqr(p.getBoundingBox().getCenter()) <= 12 * 12) return false;
		}
		dropped++;
		return true;
	}

	/** How many particles were left out since the game started. */
	public static int dropped() { return dropped; }
}
