package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.ChatLong;
import com.sakirablossom.sbpqol.ChatView;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/**
 * The chat keeps more lines, a line that repeats the one before it is folded into it with a count, and the "Show" button can
 * leave only one chat's lines on screen (the others are kept and come back).
 */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements ChatView.Hook {
	@Shadow @Final private List<GuiMessage> allMessages;
	@Shadow private void refreshTrimmedMessages() {}
	@Shadow @Final private List<GuiMessage.Line> trimmedMessages;
	@Shadow public abstract void resetChatScroll();

	@Inject(method = "<init>", at = @At("TAIL"))
	private void sbpqol$made(CallbackInfo ci) { ChatView.chat = this; }

	/**
	 * A line of a chat that is not shown right now is kept, only not put on screen. (The game's own rule for which lines show is not
	 * used for this: a line it turns away is thrown away for good.)
	 */
	@Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true)
	private void sbpqol$view(GuiMessage message, CallbackInfo ci) { if (!ChatView.shows(message)) ci.cancel(); }

	@Override public void sbpqol$refresh() { resetChatScroll(); refreshTrimmedMessages(); }

	@Override public int sbpqol$visible() { return trimmedMessages.size(); }

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100), require = 2)
	private int sbpqol$longer(int hundred) { return ChatLong.keep(); }

	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component sbpqol$fold(Component message) { return ChatLong.fold(message, allMessages, this::refreshTrimmedMessages); }
}
