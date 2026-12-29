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
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server tells everybody near when somebody picks an item up (that is why it flies to them). Only looked at: a secret item that is taken needs no marker any more. */
@Mixin(ClientPacketListener.class)
abstract class PickupMixin {
	@Inject(method = "handleTakeItemEntity", at = @At("HEAD"), require = 0)
	private void sbpsecrets$picked(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.isSameThread() && mc.level != null) SecretsMod.picked(mc.level.getEntity(packet.getItemId()));
	}
}
