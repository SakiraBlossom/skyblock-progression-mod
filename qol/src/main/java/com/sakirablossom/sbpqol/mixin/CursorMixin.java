package com.sakirablossom.sbpqol.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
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

	// The system remembers where its cursor was when the game took it, and that is the middle, because the game puts it there first. It moves it back there as soon as the
	// game lets go, after everything the game asked for. So the game asks a second time, now that the cursor is free: that one counts. (Up to 26.2; later versions have another method here.)
	@WrapOperation(method = "releaseMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/InputConstants;grabOrReleaseMouse(Lcom/mojang/blaze3d/platform/Window;IDD)V"), require = 0)
	private void sbpqol$again(Window window, int mode, double atX, double atY, Operation<Void> game) {
		game.call(window, mode, atX, atY);
		if (sbpqol$at != null) { game.call(window, mode, atX, atY); Cursor.put++; }
	}

	// Since 26.3 the system itself puts the cursor back to where it was when the game took hold of the mouse, a moment after the lines above. So there the game takes hold of it where it is, not in the middle.
	@ModifyExpressionValue(method = "grabMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getScreenWidth()I"), require = 0)
	private int sbpqol$holdX(int width) { return Cursor.holds() ? (int) Math.round(xpos * 2) : width; }

	@ModifyExpressionValue(method = "grabMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getScreenHeight()I"), require = 0)
	private int sbpqol$holdY(int height) { return Cursor.holds() ? (int) Math.round(ypos * 2) : height; }
}
