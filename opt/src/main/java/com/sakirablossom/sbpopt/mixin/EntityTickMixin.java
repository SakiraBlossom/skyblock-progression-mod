package com.sakirablossom.sbpopt.mixin;

import com.sakirablossom.sbpopt.Boost;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Damage numbers that are not drawn need not be moved either (Dungeon boost: Heavy). */
@Mixin(ClientLevel.class)
abstract class EntityTickMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true, require = 0)
	private void sbpopt$rest(Entity entity, CallbackInfo ci) { if (Boost.rest(entity)) ci.cancel(); }
}
