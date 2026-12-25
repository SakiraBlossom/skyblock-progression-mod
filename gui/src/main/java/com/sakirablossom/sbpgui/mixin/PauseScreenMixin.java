package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.PauseLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The beam and the chains behind the buttons of the pause screen, and the crest in front of them. */
@Mixin(PauseScreen.class)
abstract class PauseScreenMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sbpgui$behind(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) { PauseLook.behind(g, (Screen) (Object) this); }

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void sbpgui$front(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) { PauseLook.front(g, (Screen) (Object) this); }
}
