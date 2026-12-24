package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Locks;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The drop key on Minecraft 26.2: a locked item in your hand stays there. Only your own key press is held back; nothing is sent.
 * (On 26.3 the game drops from another place, see DropItemMixin; whichever of the two is not there is simply left out.)
 */
@Mixin(LocalPlayer.class)
abstract class DropMixin {
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true, require = 0)
	private void sbpqol$keep(boolean all, CallbackInfoReturnable<Boolean> cir) {
		LocalPlayer me = (LocalPlayer) (Object) this;
		if (Locks.stopsDrop(me.getInventory().getSelectedItem())) cir.setReturnValue(false);
	}
}
