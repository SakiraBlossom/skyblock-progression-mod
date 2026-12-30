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
	static void reset() { now = Channel.ALL; ChatView.reset(); }

	static boolean on() { return QolMod.config().chatButtons && QolMod.onHypixel(); }

	/** The chats there are right now: the co-op chat only exists in SkyBlock. */
	static List<Channel> channels() {
		List<Channel> l = new ArrayList<>(List.of(Channel.ALL, Channel.PARTY));
		if (QolMod.onSkyblock()) l.add(Channel.COOP);
		return l;
	}

	/** Once a second: outside SkyBlock there is no co-op chat to talk in. */
	static void check() { if (now == Channel.COOP && !QolMod.onSkyblock()) now = Channel.ALL; ChatView.check(); }

	/** The "Show" button, a little apart from the others: {x, y, width}. */
	private static int[] viewBox(Minecraft mc, int screenHeight) {
		int[][] b = boxes(mc, screenHeight);
		int[] last = b[b.length - 1];
		return new int[]{last[0] + last[2] + 8, last[1], mc.font.width(ChatView.label()) + PAD * 2};
	}

	/** The "Hide chat" button behind it: {x, y, width}. */
	private static int[] hideBox(Minecraft mc, int screenHeight) {
		int[] v = viewBox(mc, screenHeight);
		return new int[]{v[0] + v[2] + GAP, v[1], mc.font.width(ChatView.hideLabel()) + PAD * 2};
	}
	private static boolean in(int[] b, double x, double y) { return x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + H; }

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
		if (ChatView.on()) {
			int[] v = viewBox(mc, screenHeight);
			boolean lit = ChatView.now() != ChatView.View.ALL, over = mouseX >= v[0] && mouseX < v[0] + v[2] && mouseY >= v[1] && mouseY < v[1] + H;
			g.fill(v[0], v[1], v[0] + v[2], v[1] + H, lit ? 0xE0101016 : over ? 0xB0303038 : 0x90101016);
			if (lit) g.fill(v[0], v[1] + H - 1, v[0] + v[2], v[1] + H, ChatView.now().color);
			g.text(mc.font, ChatView.label(), v[0] + PAD, v[1] + 2, lit ? ChatView.now().color : over ? 0xFFFFFFFF : 0xFFA4A4B0, false);
		}
		if (ChatView.on()) {
			int[] v = hideBox(mc, screenHeight);
			boolean lit = ChatView.hidden(), over = in(v, mouseX, mouseY);
			g.fill(v[0], v[1], v[0] + v[2], v[1] + H, lit ? 0xE0101016 : over ? 0xB0303038 : 0x90101016);
			if (lit) g.fill(v[0], v[1] + H - 1, v[0] + v[2], v[1] + H, 0xFFFFC64A);
			g.text(mc.font, ChatView.hideLabel(), v[0] + PAD, v[1] + 2, lit ? 0xFFFFC64A : over ? 0xFFFFFFFF : 0xFFA4A4B0, false);
		}
		// the chat box itself carries the color of the chat you talk in, so you see it while you type
		if (now != Channel.ALL) g.fill(2, screenHeight - 14, 4, screenHeight - 2, now.color);
	}

	/** A left click on the chat screen. True when it hit a button. */
	public static boolean click(double mouseX, double mouseY, int button, int screenHeight, String typed) {
		Minecraft mc = Minecraft.getInstance();
		// the game's own numbers for the buttons: they are not the same on every Minecraft version
		boolean leftClick = button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, rightClick = button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
		if (!on() || !leftClick && !rightClick || typed.startsWith("/")) return false;
		if (ChatView.on()) {                                               // the Show button: left click the next chat, right click back to all
			int[] v = viewBox(mc, screenHeight);
			if (mouseX >= v[0] && mouseX < v[0] + v[2] && mouseY >= v[1] && mouseY < v[1] + H) {
				if (leftClick) ChatView.next(); else ChatView.reset();
				AbstractWidget.playButtonClickSound(mc.getSoundManager());
				return true;
			}
		}
		if (!leftClick) return false;
		if (ChatView.on() && in(hideBox(mc, screenHeight), mouseX, mouseY)) {
			ChatView.hide(!ChatView.hidden());
			AbstractWidget.playButtonClickSound(mc.getSoundManager());
			return true;
		}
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

	/** For the tests: the middle of the Show button. */
	public static int[] testViewSpot(int screenHeight) { int[] v = viewBox(Minecraft.getInstance(), screenHeight); return new int[]{v[0] + v[2] / 2, v[1] + H / 2}; }

	public static int[] testHideSpot(int screenHeight) { int[] v = hideBox(Minecraft.getInstance(), screenHeight); return new int[]{v[0] + v[2] / 2, v[1] + H / 2}; }

	/** For the tests: where the button of a chat is ({x, y} of its middle), or null. */
	public static int[] testSpot(Channel c, int screenHeight) {
		List<Channel> list = channels();
		int[][] b = boxes(Minecraft.getInstance(), screenHeight);
		for (int i = 0; i < b.length; i++) if (list.get(i) == c) return new int[]{b[i][0] + b[i][2] / 2, b[i][1] + H / 2};
		return null;
	}
}
