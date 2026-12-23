/*
 * Skyblock Progression Secrets
 * Copyright (C) 2026 SakiraBlossom
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details: the file LICENSE, or <https://www.gnu.org/licenses/>.
 */
package com.sakirablossom.sbpsecrets.mixin;

import com.sakirablossom.sbpsecrets.SecretsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hypixel sends one small "ping" with every tick of its own clock. Counting them tells how much time has passed for the server, which is
 * what the water of the Water Board runs by: when the server is slow, the water is slow too. Only counts; the game answers the ping as always.
 */
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class PingMixin {
	@Inject(method = "handlePing", at = @At("HEAD"), require = 0)
	private void sbpsecrets$serverTick(ClientboundPingPacket packet, CallbackInfo ci) {
		if (Minecraft.getInstance().isSameThread()) SecretsMod.serverTick();
	}
}
