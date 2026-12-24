package com.sakirablossom.sbpqol;

import net.minecraft.client.renderer.state.LightmapRenderState;

/**
 * Full brightness: dark places are lit as if you had drunk a Night Vision potion, without the potion. Only the light of the picture
 * changes; nothing about the world or what the server knows. (Hypixel lists brightness and gamma changes as allowed.)
 */
public final class Bright {
	private Bright() {}

	private static final org.joml.Vector3fc WHITE = new org.joml.Vector3f(1f, 1f, 1f);
	/** For the tests: how often the light was raised. */
	public static int testRaised;

	/** Called when the game has worked out its light for this moment. */
	public static void raise(LightmapRenderState light) {
		if (!QolMod.config().bright) return;
		// The game mixes its light from several parts. The part that is there everywhere, also where no lamp and no sky reaches, is
		// set to full white, and the night vision part is turned all the way up with a white tint.
		light.ambientColor = WHITE;
		light.nightVisionColor = WHITE;
		if (light.nightVisionEffectIntensity < 1f) light.nightVisionEffectIntensity = 1f;
		testRaised++;
	}
}
