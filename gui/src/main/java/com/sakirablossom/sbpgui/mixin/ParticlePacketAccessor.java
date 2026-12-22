package com.sakirablossom.sbpgui.mixin;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads where a glitter from the server is and of what kind. The game names these differently from version to version; the fields are the same. */
@Mixin(ClientboundLevelParticlesPacket.class)
public interface ParticlePacketAccessor {
	@Accessor("x") double sbpgui$getX();
	@Accessor("y") double sbpgui$getY();
	@Accessor("z") double sbpgui$getZ();
	@Accessor("particle") ParticleOptions sbpgui$getParticle();
}
