package com.sakirablossom.sbpopt.mixin;

import com.sakirablossom.sbpopt.Sparks;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a burst of particles: the ones over the limit are not added. */
@Mixin(ParticleEngine.class)
abstract class ParticleAddMixin {
	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void sbpopt$limit(Particle particle, CallbackInfo ci) {
		if (Sparks.drop(particle)) ci.cancel();
	}
}
