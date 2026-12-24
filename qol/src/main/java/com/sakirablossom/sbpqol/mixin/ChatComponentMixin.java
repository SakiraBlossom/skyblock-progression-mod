package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.ChatLong;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** The chat keeps more lines, and a line that repeats the one before it is folded into it with a count. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	@Shadow @Final private List<GuiMessage> allMessages;
	@Shadow private void refreshTrimmedMessages() {}

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100), require = 2)
	private int sbpqol$longer(int hundred) { return ChatLong.keep(); }

	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component sbpqol$fold(Component message) { return ChatLong.fold(message, allMessages, this::refreshTrimmedMessages); }
}
