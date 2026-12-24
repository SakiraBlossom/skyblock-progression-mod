package com.sakirablossom.sbpqol;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.util.function.Predicate;

/**
 * Which chat you read. The "Show" button beside the chat buttons steps through All, Party, Co-op, Guild and Private; while one of
 * them is picked, the chat only shows the lines of that chat. Nothing is thrown away: back on All every line is there again.
 * Told apart by how Hypixel starts the line ("Party > ", "Co-op > ", "Guild > ", "From " and "To ").
 *
 * So that nothing is missed by accident, a small tag by the chat says so for as long as lines are hidden.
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
	/** The chat of the game (set by the mixin when the game makes it), and the game's own rule for which lines show. */
	public static Hook chat;
	public static Predicate<GuiMessage> base;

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
	/** Once a second: when the button is gone (not on Hypixel, switched off), nothing stays hidden. */
	static void check() { if (now != View.ALL && (!on() || now == View.COOP && !QolMod.onSkyblock())) set(View.ALL); }

	static String label() { return "Show: " + now.label; }

	/** The tag at the left edge under the chat while lines are hidden and the chat box is closed. */
	static void tag(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (now == View.ALL || !on() || mc.gui.screen() != null) return;
		String s = "Only " + now.label + " chat is shown";
		int y = g.guiHeight() - 26;
		g.fill(2, y, 2 + mc.font.width(s) + 8, y + 11, 0x90101016);
		g.fill(2, y, 4, y + 11, now.color);
		g.text(mc.font, s, 7, y + 2, now.color, false);
	}

	static void register() {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblock-progression-qol", "chat_view"), (g, t) -> tag(g));
	}
}
