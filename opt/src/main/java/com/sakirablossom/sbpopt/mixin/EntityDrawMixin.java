package com.sakirablossom.sbpopt.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.sakirablossom.sbpopt.Boost;
import com.sakirablossom.sbpopt.Crowd;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In a crowd: a player beyond the nearest ones is not drawn.
 * The entity is picked out by its type, because the rest of what this method takes differs between Minecraft 26.2 and 26.3.
 */
@Mixin(EntityRenderDispatcher.class)
abstract class EntityDrawMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void sbpopt$crowd(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) Entity entity) {
		if (Crowd.hide(entity) || Boost.hide(entity)) cir.setReturnValue(false);
	}
}
