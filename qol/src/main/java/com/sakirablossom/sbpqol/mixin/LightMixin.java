package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Bright;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Full brightness: after the game has worked out its light, the night vision part of it is turned all the way up. */
@Mixin(LightmapRenderStateExtractor.class)
abstract class LightMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void sbpqol$bright(LightmapRenderState light, float partialTick, CallbackInfo ci) {
		Bright.raise(light);
	}
}
