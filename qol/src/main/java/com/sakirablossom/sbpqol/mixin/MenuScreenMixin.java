package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.SlotLevels;
import com.sakirablossom.sbpqol.Wiki;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In every menu: the level numbers on the slots, and the wiki key for the item under the mouse. Only looks; nothing is clicked or sent. */
@Mixin(AbstractContainerScreen.class)
abstract class MenuScreenMixin {
	@Shadow protected Slot hoveredSlot;

	@Inject(method = "extractSlot", at = @At("TAIL"))
	private void sbpqol$level(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		SlotLevels.draw(g, slot.getItem(), slot.x, slot.y);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void sbpqol$wiki(KeyEvent e, CallbackInfoReturnable<Boolean> cir) {
		if (hoveredSlot != null && hoveredSlot.hasItem() && Wiki.pressed(e, hoveredSlot.getItem())) cir.setReturnValue(true);
	}
}
