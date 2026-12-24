package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Locks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The drop key on Minecraft 26.3 and newer: a locked item in your hand stays there. Only your own key press is held back. */
@Mixin(MultiPlayerGameMode.class)
abstract class DropItemMixin {
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void sbpqol$keep(LocalPlayer player, boolean all, CallbackInfo ci) {
		if (Locks.stopsDrop(player.getInventory().getSelectedItem())) ci.cancel();
	}
}
