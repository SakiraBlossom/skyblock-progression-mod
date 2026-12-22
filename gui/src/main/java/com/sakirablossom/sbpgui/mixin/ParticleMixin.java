package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.Finders;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the finders where the server showed a glitter (the kind you can see yourself). Only looks; changes nothing. */
@Mixin(ClientPacketListener.class)
abstract class ParticleMixin {
	@Inject(method = "handleParticleEvent", at = @At("TAIL"))
	private void sbpgui$glitter(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
		ParticlePacketAccessor p = (ParticlePacketAccessor) (Object) packet;
		Finders.seen(p.sbpgui$getParticle().getType(), p.sbpgui$getX(), p.sbpgui$getY(), p.sbpgui$getZ());
	}
}
