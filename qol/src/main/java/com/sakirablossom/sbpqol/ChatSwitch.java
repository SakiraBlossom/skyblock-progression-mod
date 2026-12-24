package com.sakirablossom.sbpqol;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Small buttons over the chat box: All, Party and (in SkyBlock) Co-op. The one you clicked is where your next messages go, until you
 * click another. Nothing is sent when you click: when you press Enter, your own message goes out as Hypixel's own command for that
 * chat (/pc for the party, /cc for the co-op), exactly as if you had typed it in front yourself.
 */
public final class ChatSwitch {
	private ChatSwitch() {}

	public enum Channel {
		ALL("All", null, 0xFFE8E8EE), PARTY("Party", "pc", 0xFF6FA0FF), COOP("Co-op", "cc", 0xFF55F0F0);
		final String label, command;
		final int color;
		Channel(String label, String command, int color) { this.label = label; this.command = command; this.color = color; }
	}

	private static Channel now = Channel.ALL;
	/** For the tests: the last message that went out as a command, as it was sent. */
	public static String testSent = "";
	private static final int H = 12, GAP = 2, PAD = 5;

	public static Channel now() { return now; }
	static void reset() { now = Channel.ALL; }

	static boolean on() { return QolMod.config().chatButtons && QolMod.onHypixel(); }

	/** The chats there are right now: the co-op chat only exists in SkyBlock. */
	static List<Channel> channels() {
		List<Channel> l = new ArrayList<>(List.of(Channel.ALL, Channel.PARTY));
		if (QolMod.onSkyblock()) l.add(Channel.COOP);
		return l;
	}

	/** Once a second: outside SkyBlock there is no co-op chat to talk in. */
	static void check() { if (now == Channel.COOP && !QolMod.onSkyblock()) now = Channel.ALL; }

	/** Where the buttons are: {x, y, width} each, in a row just over the chat box. */
	private static int[][] boxes(Minecraft mc, int screenHeight) {
		List<Channel> list = channels();
		int[][] b = new int[list.size()][];
		int x = 2, y = screenHeight - 14 - GAP - H;
		for (int i = 0; i < b.length; i++) { int wide = mc.font.width(list.get(i).label) + PAD * 2; b[i] = new int[]{x, y, wide}; x += wide + GAP; }
		return b;
	}

	/** Drawn with the chat screen. While you type a command (it starts with /) the buttons step aside for the game's suggestions. */
	public static void draw(GuiGraphicsExtractor g, int mouseX, int mouseY, int screenWidth, int screenHeight, String typed) {
		Minecraft mc = Minecraft.getInstance();
		if (!on() || typed.startsWith("/")) return;
		List<Channel> list = channels();
		int[][] b = boxes(mc, screenHeight);
		for (int i = 0; i < b.length; i++) {
			Channel c = list.get(i);
			boolean lit = c == now, over = mouseX >= b[i][0] && mouseX < b[i][0] + b[i][2] && mouseY >= b[i][1] && mouseY < b[i][1] + H;
			g.fill(b[i][0], b[i][1], b[i][0] + b[i][2], b[i][1] + H, lit ? 0xE0101016 : over ? 0xB0303038 : 0x90101016);
			if (lit) g.fill(b[i][0], b[i][1] + H - 1, b[i][0] + b[i][2], b[i][1] + H, c.color);
			g.text(mc.font, c.label, b[i][0] + PAD, b[i][1] + 2, lit ? c.color : over ? 0xFFFFFFFF : 0xFFA4A4B0, false);
		}
		// the chat box itself carries the color of the chat you talk in, so you see it while you type
		if (now != Channel.ALL) g.fill(2, screenHeight - 14, 4, screenHeight - 2, now.color);
	}

	/** A left click on the chat screen. True when it hit a button. */
	public static boolean click(double mouseX, double mouseY, int button, int screenHeight, String typed) {
		Minecraft mc = Minecraft.getInstance();
		if (!on() || button != 0 || typed.startsWith("/")) return false;
		List<Channel> list = channels();
		int[][] b = boxes(mc, screenHeight);
		for (int i = 0; i < b.length; i++) {
			if (mouseX < b[i][0] || mouseX >= b[i][0] + b[i][2] || mouseY < b[i][1] || mouseY >= b[i][1] + H) continue;
			now = list.get(i);
			AbstractWidget.playButtonClickSound(mc.getSoundManager());
			return true;
		}
		return false;
	}

	/**
	 * Your message is about to go out as ordinary chat. In the All chat it goes as it is (true). Otherwise it goes out as the command
	 * for the chat you picked, and the ordinary message is held back (false). One message you sent, one thing on the wire.
	 */
	static boolean send(String message) {
		Minecraft mc = Minecraft.getInstance();
		if (!on() || now == Channel.ALL || mc.player == null || message.isBlank()) return true;
		String out = now.command + " " + message;
		if (out.length() > 256) out = out.substring(0, 256);                // the longest a command may be
		testSent = out;
		mc.player.connection.sendCommand(out);
		return false;
	}

	/** For the tests: where the button of a chat is ({x, y} of its middle), or null. */
	public static int[] testSpot(Channel c, int screenHeight) {
		List<Channel> list = channels();
		int[][] b = boxes(Minecraft.getInstance(), screenHeight);
		for (int i = 0; i < b.length; i++) if (list.get(i) == c) return new int[]{b[i][0] + b[i][2] / 2, b[i][1] + H / 2};
		return null;
	}
}
