package com.sakirablossom.sbpopt.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.sakirablossom.sbpopt.Boost;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Heads on dungeon walls, far away (Dungeon boost: Heavy). */
@Mixin(BlockEntityRenderDispatcher.class)
abstract class HeadDrawMixin {
	@Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
	private void sbpopt$far(CallbackInfoReturnable<Object> cir, @Local(argsOnly = true) BlockEntity head) { if (Boost.hide(head)) cir.setReturnValue(null); }
}
