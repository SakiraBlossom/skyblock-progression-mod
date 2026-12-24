package com.sakirablossom.sbpopt.mixin;

import com.sakirablossom.sbpopt.Crowd;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In a crowd: a player beyond the nearest ones is not drawn. */
@Mixin(EntityRenderDispatcher.class)
abstract class EntityDrawMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void sbpopt$crowd(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
		if (Crowd.hide(entity)) cir.setReturnValue(false);
	}
}
