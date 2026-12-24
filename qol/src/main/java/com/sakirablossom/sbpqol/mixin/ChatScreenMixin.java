package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.ChatSwitch;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Puts the chat buttons on the chat screen and lets them be clicked. */
@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {
	@Shadow protected EditBox input;

	private ChatScreenMixin(Component title) { super(title); }

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void sbpqol$buttons(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
		ChatSwitch.draw(g, mouseX, mouseY, this.width, this.height, input == null ? "" : input.getValue());
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void sbpqol$click(MouseButtonEvent e, boolean again, CallbackInfoReturnable<Boolean> cir) {
		if (ChatSwitch.click(e.x(), e.y(), e.button(), this.height, input == null ? "" : input.getValue())) cir.setReturnValue(true);
	}
}
