package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Zoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While zooming: the mouse wheel changes the zoom instead of the hotbar slot, and the view turns as much slower as things are closer. */
@Mixin(MouseHandler.class)
abstract class MouseMixin {
	@Shadow private double accumulatedDX;
	@Shadow private double accumulatedDY;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void sbpqol$wheel(long window, double sideways, double notches, CallbackInfo ci) {
		if (Zoom.scroll(notches)) ci.cancel();
	}

	@Inject(method = "turnPlayer", at = @At("HEAD"))
	private void sbpqol$slower(double time, CallbackInfo ci) {
		if (Zoom.locked) { accumulatedDX = 0; accumulatedDY = 0; return; }
		float times = Zoom.times(1f);
		if (times > 1.001f) { accumulatedDX /= times; accumulatedDY /= times; }
	}
}
