package com.sakirablossom.sbpopt.mixin;

import com.sakirablossom.sbpopt.Lag;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notes when something arrives, on the network's own thread. Nothing is changed or held back. */
@Mixin(Connection.class)
abstract class ArrivalMixin {
	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), require = 0)
	private void sbpopt$arrived(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) { Lag.arrived(packet); }
}
