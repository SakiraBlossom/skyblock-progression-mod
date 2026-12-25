package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.PauseLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On the pause screen a button gets the face of a sign instead of stone; its icon or text stays the game's. */
@Mixin(AbstractButton.class)
abstract class ButtonFaceMixin {
	@Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
	private void sbpgui$sign(GuiGraphicsExtractor g, CallbackInfo ci) { if (PauseLook.sign(g, (AbstractButton) (Object) this)) ci.cancel(); }
}
