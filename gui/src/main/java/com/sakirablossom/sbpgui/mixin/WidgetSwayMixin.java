package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.PauseLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The signs of the pause screen are drawn a little to the side while the wind blows. Where you click stays the same. */
@Mixin(AbstractWidget.class)
abstract class WidgetSwayMixin {
	@Unique private boolean sbpgui$moved;

	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void sbpgui$push(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
		float side = PauseLook.sway(this);
		sbpgui$moved = side != 0;
		if (sbpgui$moved) { g.pose().pushMatrix(); g.pose().translate(side, 0); }
	}

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void sbpgui$pop(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (sbpgui$moved) { g.pose().popMatrix(); sbpgui$moved = false; }
	}
}
