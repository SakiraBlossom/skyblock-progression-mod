package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.Cookie;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reads the text under the player list, where Hypixel shows how long the Cookie Buff lasts. Changes nothing. */
@Mixin(ClientPacketListener.class)
abstract class TabFooterMixin {
	@Inject(method = "handleTabListCustomisation", at = @At("TAIL"))
	private void sbpgui$footer(ClientboundTabListPacket packet, CallbackInfo ci) { Cookie.footer(packet.footer() == null ? "" : packet.footer().getString()); }
}
