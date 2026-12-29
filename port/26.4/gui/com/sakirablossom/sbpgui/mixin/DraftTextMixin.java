package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.PauseLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.reporting.DraftIconButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft 26.4, where "Disconnect" is a button of its own kind: its text gets the theme's color too. With an unsent report it keeps the game's look, which shows that. */
@Mixin(DraftIconButton.class)
abstract class DraftTextMixin {
	@Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
	private void sbpgui$text(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (Minecraft.getInstance().getReportingContext().hasDraftReport()) return;
		if (PauseLook.plain(g, (AbstractButton) (Object) this)) ci.cancel();
	}
}
