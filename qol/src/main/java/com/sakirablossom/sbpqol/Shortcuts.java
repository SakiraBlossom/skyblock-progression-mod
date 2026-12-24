package com.sakirablossom.sbpqol;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.Locale;

/**
 * Your own short commands and command keys.
 * A short command: you type /dh, and /warp dungeon_hub is what goes out, in place of what you typed. One command typed, one sent.
 * A command key: you press the key you bound in Options > Controls and its command goes out once. Holding the key does nothing more,
 * and nothing is ever sent without a key press of yours.
 */
public final class Shortcuts {
	private Shortcuts() {}

	static final int COMMANDS = 6, KEYS = 4;
	static final KeyMapping[] keys = new KeyMapping[KEYS];
	private static long lastSent;
	/** For the tests: the last command that went out from a key, and the last one a short command turned into. */
	public static String testKey = "", testTyped = "";

	private static String bare(String s) { s = s == null ? "" : s.trim(); while (s.startsWith("/")) s = s.substring(1); return s; }

	/** What a command you typed (without its slash) goes out as. Unchanged when it is none of your short commands. */
	public static String expand(String typed) {
		Config c = QolMod.config();
		if (!c.shortcuts || !QolMod.onHypixel()) return typed;
		String lower = typed.toLowerCase(Locale.ROOT);
		for (int i = 0; i < COMMANDS; i++) {
			String from = bare(c.shortFrom[i]).toLowerCase(Locale.ROOT), to = bare(c.shortTo[i]);
			if (from.isEmpty() || to.isEmpty() || from.contains(" ")) continue;
			if (!lower.equals(from) && !lower.startsWith(from + " ")) continue;
			String out = to + typed.substring(from.length());
			if (out.length() > 256) out = out.substring(0, 256);
			testTyped = out;
			return out;
		}
		return typed;
	}

	/** Once per game tick: a command key that went down sends its command, once, and not more often than twice a second. */
	static void tick(Minecraft mc) {
		for (int i = 0; i < KEYS; i++) {
			if (keys[i] == null) continue;
			boolean pressed = false;
			while (keys[i].consumeClick()) pressed = true;
			if (pressed) press(mc, i);
		}
	}

	/** For the tests too: what a press of command key i does. */
	public static void press(Minecraft mc, int i) {
		Config c = QolMod.config();
		String command = bare(c.keyCommand[i]);
		long now = System.currentTimeMillis();
		if (!c.shortcuts || !QolMod.onHypixel() || mc.player == null || mc.gui.screen() != null || command.isEmpty() || now - lastSent < 500) return;
		lastSent = now;
		if (command.length() > 256) command = command.substring(0, 256);
		testKey = command;
		mc.player.connection.sendCommand(command);
	}
}
