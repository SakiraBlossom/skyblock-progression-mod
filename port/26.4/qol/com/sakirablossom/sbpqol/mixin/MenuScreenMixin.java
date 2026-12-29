package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Bags;
import com.sakirablossom.sbpqol.Locks;
import com.sakirablossom.sbpqol.Wiki;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 26.4. In every menu: the wiki key and the lock key for the item under the mouse, and the clicks a lock stops. Nothing is ever clicked
 * or sent by this; a lock only keeps one of your own clicks from going out. (What is drawn on the slots: SlotDrawMixin.)
 */
@Mixin(AbstractContainerScreen.class)
abstract class MenuScreenMixin implements Bags.Hovered {
	@Shadow protected abstract SlotWidget getHoveredSlot();
	@Shadow @Final protected AbstractContainerMenu menu;
	@Shadow protected int leftPos;
	@Shadow protected int topPos;

	@Override public Slot sbpqol$hovered() { SlotWidget at = getHoveredSlot(); return at == null ? null : at.slot(); }
	@Override public int[] sbpqol$corner() { return new int[]{leftPos, topPos}; }

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void sbpqol$wiki(KeyEvent e, CallbackInfoReturnable<Boolean> cir) {
		Slot at = sbpqol$hovered();
		if (at != null && at.hasItem() && (Wiki.pressed(e, at.getItem()) || Locks.pressed(e, at.getItem()))) cir.setReturnValue(true);
	}

	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void sbpqol$lock(SlotWidget at, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		if (Locks.stops(menu, ((Screen) (Object) this).getTitle().getString(), at == null ? null : at.slot(), slotId, button, input)) ci.cancel();
	}
}
