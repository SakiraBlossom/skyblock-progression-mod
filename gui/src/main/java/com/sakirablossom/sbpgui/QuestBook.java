package com.sakirablossom.sbpgui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Bridge to the chart mod, which brings the quest book. Works without it too. */
final class QuestBook {
	private QuestBook() {}

	static void open() {
		var found = FabricLoader.getInstance().getEntrypoints("skyblock-progression:questbook", Runnable.class);
		if (!found.isEmpty()) { found.getFirst().run(); return; }
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.sendSystemMessage(Component.literal("The quest book comes with the Skyblock Progression Chart mod."));
	}

	/** The quest book at the page of the step you follow. An older chart mod only opens the book. */
	static void openTracked() {
		var found = FabricLoader.getInstance().getEntrypoints("skyblock-progression:open-tracked", Runnable.class);
		if (found.isEmpty()) open(); else found.getFirst().run();
	}

	/** The step you picked with "Track this", or empty. */
	@SuppressWarnings("unchecked")
	static String tracked() {
		var found = FabricLoader.getInstance().getEntrypoints("skyblock-progression:tracked", Supplier.class);
		return found.isEmpty() ? "" : String.valueOf(((Supplier<Object>) found.getFirst()).get());
	}

	/** Island of the step you follow, when you are somewhere else. */
	@SuppressWarnings("unchecked")
	static String where() {
		var found = FabricLoader.getInstance().getEntrypoints("skyblock-progression:where", Supplier.class);
		return found.isEmpty() ? "" : String.valueOf(((Supplier<Object>) found.getFirst()).get());
	}

	/** Name of your next step, if the chart mod is there. */
	@SuppressWarnings("unchecked")
	static String next() {
		var found = FabricLoader.getInstance().getEntrypoints("skyblock-progression:next", Supplier.class);
		return found.isEmpty() ? "No goal right now" : String.valueOf(((Supplier<Object>) found.getFirst()).get());
	}
}
