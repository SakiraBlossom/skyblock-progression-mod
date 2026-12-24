package com.sakirablossom.sbpqol;

import net.minecraft.client.renderer.state.LightmapRenderState;

/**
 * Full brightness: dark places are lit as if you had drunk a Night Vision potion, without the potion. Only the light of the picture
 * changes; nothing about the world or what the server knows. (Hypixel lists brightness and gamma changes as allowed.)
 */
public final class Bright {
	private Bright() {}

	/** For the tests: how often the light was raised. */
	public static int testRaised;

	/** Called when the game has worked out its light for this moment. */
	public static void raise(LightmapRenderState light) {
		if (!QolMod.config().bright) return;
		if (light.nightVisionEffectIntensity < 1f) light.nightVisionEffectIntensity = 1f;
		testRaised++;
	}
}
