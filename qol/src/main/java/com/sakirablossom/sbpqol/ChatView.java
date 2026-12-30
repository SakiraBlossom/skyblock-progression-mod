package com.sakirablossom.sbpqol;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;


/**
 * Which chat you read. The "Show" button beside the chat buttons steps through All, Party, Co-op, Guild and Private; while one of
 * them is picked, the chat only shows the lines of that chat. Nothing is thrown away: back on All every line is there again.
 * Told apart by how Hypixel starts the line ("Party > ", "Co-op > ", "Guild > ", "From " and "To ").
 *
 * So that nothing is missed by accident, a small tag by the chat says so for a few seconds: each time the chat box closes while
 * lines are hidden. Then it fades away.
 *
 * "Hide chat" beside it puts the whole chat away: no line stands over the game any more. The lines still arrive (the mods go on
 * reading them), and with the chat box open they are all there to read.
 */
public final class ChatView {
	private ChatView() {}

	public enum View {
		ALL("All", 0xFFE8E8EE), PARTY("Party", 0xFF6FA0FF), COOP("Co-op", 0xFF55F0F0), GUILD("Guild", 0xFF4BD66B), PRIVATE("Private", 0xFFF08CF0);
		final String label;
		final int color;
		View(String label, int color) { this.label = label; this.color = color; }
	}

	/** What the chat itself hands over so it can be told to sort its lines again. */
	public interface Hook { void sbpqol$refresh(); int sbpqol$visible(); }

	private static View now = View.ALL;
	private static boolean away;
	/** The chat of the game (set by the mixin when the game makes it). */
	public static Hook chat;

	public static View now() { return now; }
	static boolean on() { return QolMod.config().chatView && QolMod.config().chatButtons && QolMod.onHypixel(); }

	/** Which chat a line belongs to; ALL for everything else. */
	public static View kind(String line) {
		String s = line.replaceAll("\u00A7.", "");
		if (s.startsWith("Party > ") || s.startsWith("P > ")) return View.PARTY;
		if (s.startsWith("Co-op > ")) return View.COOP;
		if (s.startsWith("Guild > ") || s.startsWith("G > ") || s.startsWith("Officer > ") || s.startsWith("O > ")) return View.GUILD;
		if (s.startsWith("From ") || s.startsWith("To ")) return View.PRIVATE;
		return View.ALL;
	}

	/** Does this line show right now? The mod's own lines always do. */
	public static boolean shows(GuiMessage m) {
		if (now == View.ALL || !on()) return true;
		String s = m.content().getString();
		return kind(s) == now || s.replaceAll("\u00A7.", "").startsWith("[QOL] ");
	}

	public static void set(View v) {
		if (v == View.COOP && !QolMod.onSkyblock()) v = View.ALL;
		if (v == now) return;
		now = v;
		if (chat != null) chat.sbpqol$refresh();
	}

	/** The next one in the row (the co-op chat only in SkyBlock). */
	static void next() {
		View[] all = View.values();
		View v = all[(now.ordinal() + 1) % all.length];
		if (v == View.COOP && !QolMod.onSkyblock()) v = all[(v.ordinal() + 1) % all.length];
		set(v);
	}

	static void reset() { set(View.ALL); }

	/** Is the whole chat put away right now? */
	public static boolean hidden() { return away && on(); }
	static void hide(boolean yes) { away = yes; open = System.currentTimeMillis(); }
	static String hideLabel() { return away ? "Chat is hidden" : "Hide chat"; }
	/** Once a second: when the button is gone (not on Hypixel, switched off), nothing stays hidden. */
	static void check() { if (away && !on()) away = false; if (now != View.ALL && (!on() || now == View.COOP && !QolMod.onSkyblock())) set(View.ALL); }

	static String label() { return "Show: " + now.label; }

	/** When the chat box was last open (or a chat was picked), and how long the tag stays after that and takes to fade. */
	private static long open;
	private static final long STAY = 5000, FADE = 600;
	/** How strong the tag is right now: 1 fully there, 0 gone. */
	public static float strength() {
		long left = open + STAY + FADE - System.currentTimeMillis();
		return now == View.ALL && !away || !on() || left <= 0 ? 0 : Math.min(1, left / (float) FADE);
	}
	private static int fade(int color, float k) { return Math.round((color >>> 24) * k) << 24 | color & 0xFFFFFF; }

	/** The tag at the left edge under the chat, for a few seconds after the chat box closed while lines are hidden. */
	static void tag(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen) open = System.currentTimeMillis();
		float k = strength();
		if (k < .05F || mc.gui.screen() != null) return;
		String s = away ? "Chat is hidden" : "Only " + now.label + " chat is shown";
		int color = away ? View.ALL.color : now.color;
		int y = g.guiHeight() - 26;
		g.fill(2, y, 2 + mc.font.width(s) + 8, y + 11, fade(0x90101016, k));
		g.fill(2, y, 4, y + 11, fade(color, k));
		g.text(mc.font, s, 7, y + 2, fade(color, k), false);
	}

	static void register() {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblock-progression-qol", "chat_view"), (g, t) -> tag(g));
		// the lines over the game; with the chat box open the game draws them another way, so there they stay
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT, old -> (g, t) -> { if (!hidden()) old.extractRenderState(g, t); });
	}
}
