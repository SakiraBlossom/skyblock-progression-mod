package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.Experiments;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Tells the experiment notes when the server changed an item in the open menu. Only looks; changes nothing. */
@Mixin(AbstractContainerMenu.class)
abstract class MenuMixin {
	@Inject(method = "setItem", at = @At("RETURN"))
	private void sbpgui$one(int slot, int state, ItemStack stack, CallbackInfo ci) { Experiments.changed((AbstractContainerMenu) (Object) this); }

	@Inject(method = "initializeContents", at = @At("RETURN"))
	private void sbpgui$all(int state, List<ItemStack> items, ItemStack carried, CallbackInfo ci) { Experiments.changed((AbstractContainerMenu) (Object) this); }
}
