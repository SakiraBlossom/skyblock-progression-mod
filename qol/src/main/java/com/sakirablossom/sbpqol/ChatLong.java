package com.sakirablossom.sbpqol;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Two comforts for the chat itself. It keeps more lines than the game's hundred, so you can scroll back after a busy fight. And a
 * line that comes again right after itself is not written twice: the one that is there gets a small count, "(x3)".
 */
public final class ChatLong {
	private ChatLong() {}

	private static String lastText = "";
	private static int count = 1;
	/** For the tests: how many lines were folded into the one before them. */
	public static int testFolded;

	/** How many lines the chat keeps: the game's own 100 or more. */
	public static int keep() { return Math.clamp(QolMod.config().chatLines, 100, 5000); }

	/**
	 * A new line is about to be written. When it says exactly what the newest line says, that one is taken out (the caller redraws
	 * the chat) and the new line comes back with a count behind it. Otherwise the line comes back as it is.
	 */
	public static Component fold(Component message, List<GuiMessage> all, Runnable redraw) {
		String text = message.getString();
		if (!QolMod.config().chatFold || text.isBlank() || all.isEmpty() || !text.equals(lastText)) { lastText = text; count = 1; return message; }
		count++;
		testFolded++;
		all.remove(0);                                                    // the newest line is the first in the game's list
		redraw.run();
		return message.copy().append(Component.literal(" (x" + count + ")").withColor(0x9A9AA6));
	}
}
