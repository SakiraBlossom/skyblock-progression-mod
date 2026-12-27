package com.sakirablossom.sbpqol.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.sakirablossom.sbpqol.Cursor;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * From one menu to the next the cursor stays where it was (see Cursor). When the game lets go of the mouse it puts the cursor at half the window's width
 * and height; here it is told twice the place where the cursor was instead, so that half of it is that place. If a version of the game does it differently, nothing changes.
 */
@Mixin(MouseHandler.class)
abstract class CursorMixin {
	@Shadow private double xpos;
	@Shadow private double ypos;
	@Shadow private boolean mouseGrabbed;
	@Unique private double[] sbpqol$at;

	@Inject(method = "grabMouse", at = @At("HEAD"))
	private void sbpqol$taken(CallbackInfo ci) { if (!mouseGrabbed) Cursor.taken(xpos, ypos); }

	@Inject(method = "releaseMouse", at = @At("HEAD"))
	private void sbpqol$given(CallbackInfo ci) { sbpqol$at = mouseGrabbed ? Cursor.given() : null; }

	@ModifyExpressionValue(method = "releaseMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getScreenWidth()I"), require = 0)
	private int sbpqol$x(int width) { return sbpqol$at == null ? width : (int) Math.round(sbpqol$at[0] * 2); }

	@ModifyExpressionValue(method = "releaseMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getScreenHeight()I"), require = 0)
	private int sbpqol$y(int height) { return sbpqol$at == null ? height : (int) Math.round(sbpqol$at[1] * 2); }
}
