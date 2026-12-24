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
import java.util.function.Predicate;

/**
 * The chat keeps more lines, a line that repeats the one before it is folded into it with a count, and the "Show" button can
 * leave only one chat's lines on screen (the game's own rule for which lines show still counts, ours is added to it).
 */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements ChatView.Hook {
	@Shadow @Final private List<GuiMessage> allMessages;
	@Shadow private void refreshTrimmedMessages() {}
	@Shadow @Final private List<GuiMessage.Line> trimmedMessages;
	@Shadow private Predicate<GuiMessage> visibleMessageFilter;
	@Shadow public abstract void setVisibleMessageFilter(Predicate<GuiMessage> filter);

	@Inject(method = "<init>", at = @At("TAIL"))
	private void sbpqol$made(CallbackInfo ci) { ChatView.chat = this; ChatView.base = null; }

	/** Whatever rule the game sets for which lines show, ours is added to it. */
	@ModifyVariable(method = "setVisibleMessageFilter", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Predicate<GuiMessage> sbpqol$view(Predicate<GuiMessage> filter) {
		ChatView.base = filter;
		return m -> filter.test(m) && ChatView.shows(m);
	}

	@Override public void sbpqol$refresh() {
		setVisibleMessageFilter(ChatView.base != null ? ChatView.base : visibleMessageFilter);
		refreshTrimmedMessages();
	}

	@Override public int sbpqol$visible() { return trimmedMessages.size(); }

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100), require = 2)
	private int sbpqol$longer(int hundred) { return ChatLong.keep(); }

	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component sbpqol$fold(Component message) { return ChatLong.fold(message, allMessages, this::refreshTrimmedMessages); }
}
