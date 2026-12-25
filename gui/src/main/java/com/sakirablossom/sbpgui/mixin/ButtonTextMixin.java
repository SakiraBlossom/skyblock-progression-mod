package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.PauseLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The text on the signs of the pause screen gets the theme's color, so it can be read on light and dark signs. */
@Mixin(targets = "net.minecraft.client.gui.components.Button$Plain")
abstract class ButtonTextMixin {
	@Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
	private void sbpgui$text(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) { if (PauseLook.plain(g, (AbstractButton) (Object) this)) ci.cancel(); }
}
