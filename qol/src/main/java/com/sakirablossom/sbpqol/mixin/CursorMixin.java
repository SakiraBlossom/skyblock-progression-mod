package com.sakirablossom.sbpqol.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.sakirablossom.sbpqol.Cursor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** From one menu to the next the cursor stays where it was (see Cursor). */
@Mixin(MouseHandler.class)
abstract class CursorMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow private double xpos;
	@Shadow private double ypos;
	@Shadow private boolean mouseGrabbed;
	@Unique private boolean sbpqol$held;

	@Inject(method = "grabMouse", at = @At("HEAD"))
	private void sbpqol$taken(CallbackInfo ci) { if (!mouseGrabbed) Cursor.taken(xpos, ypos); }

	@Inject(method = "releaseMouse", at = @At("HEAD"))
	private void sbpqol$held(CallbackInfo ci) { sbpqol$held = mouseGrabbed; }

	@Inject(method = "releaseMouse", at = @At("RETURN"))
	private void sbpqol$given(CallbackInfo ci) {
		double[] at = sbpqol$held ? Cursor.given() : null;
		sbpqol$held = false;
		if (at == null) return;
		xpos = at[0]; ypos = at[1];
		InputConstants.releaseMouse(minecraft.getWindow(), xpos, ypos);
	}
}
