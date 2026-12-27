package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Bags;
import com.sakirablossom.sbpqol.Locks;
import com.sakirablossom.sbpqol.SlotLevels;
import com.sakirablossom.sbpqol.Wiki;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
 * In every menu: the level numbers and padlocks on the slots, the wiki key and the lock key for the item under the mouse, and the
 * clicks a lock stops. Nothing is ever clicked or sent by this; a lock only keeps one of your own clicks from going out.
 */
@Mixin(AbstractContainerScreen.class)
abstract class MenuScreenMixin implements Bags.Hovered {
	@Shadow protected Slot hoveredSlot;
	@Shadow @Final protected AbstractContainerMenu menu;
	@Shadow protected int leftPos;
	@Shadow protected int topPos;

	@Override public Slot sbpqol$hovered() { return hoveredSlot; }
	@Override public int[] sbpqol$corner() { return new int[]{leftPos, topPos}; }

	@Inject(method = "extractSlot", at = @At("TAIL"))
	private void sbpqol$level(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		SlotLevels.draw(g, slot.getItem(), slot.x, slot.y);
		Locks.draw(g, slot.getItem(), slot.x, slot.y);
		Bags.draw(g, (net.minecraft.client.gui.screens.Screen) (Object) this, slot);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void sbpqol$wiki(KeyEvent e, CallbackInfoReturnable<Boolean> cir) {
		if (hoveredSlot != null && hoveredSlot.hasItem() && (Wiki.pressed(e, hoveredSlot.getItem()) || Locks.pressed(e, hoveredSlot.getItem()))) cir.setReturnValue(true);
	}

	// by its full signature: Minecraft 26.3 has a second method of this name (for the mouse), which hands over to this one
	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
	private void sbpqol$lock(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		if (Locks.stops(menu, ((net.minecraft.client.gui.screens.Screen) (Object) this).getTitle().getString(), slot, slotId, button, input)) ci.cancel();
	}
}
