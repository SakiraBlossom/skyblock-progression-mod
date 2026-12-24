package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The zoom: the field of view the game worked out for the world is made narrower. Your hand and the rest of the screen stay as they are. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void sbpqol$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
		float fov = cir.getReturnValueF(), zoomed = Zoom.fov(fov, partialTick);
		if (zoomed != fov) cir.setReturnValue(zoomed);
	}
}
