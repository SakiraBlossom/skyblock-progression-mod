package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** The small box at the bottom right: where you are and, next to the flower, the step you follow in the quest book. */
final class GoalBox {
	private GoalBox() {}

	/** Without the quest book: Hypixel's own objective. */
	private static String goal() { return QuestBook.here() || Side.goal.isEmpty() ? QuestBook.next() : Side.goal; }

	static String cut(Font f, String s, int w) { return f.width(s) <= w ? s : f.plainSubstrByWidth(s, w - f.width("...")) + "..."; }

	/** One line, or two when it is long and there is room. */
	private static List<String> lines(int w) {
		Minecraft mc = Minecraft.getInstance();
		String t = goal();
		if (mc.font.width(t) <= w || mc.getWindow().getGuiScaledHeight() < 300) return List.of(cut(mc.font, t, w));
		String first = mc.font.plainSubstrByWidth(t, w);
		int space = first.lastIndexOf(' ');
		if (space > 0 && t.charAt(Math.min(first.length(), t.length() - 1)) != ' ') first = first.substring(0, space);
		return List.of(first, cut(mc.font, t.substring(first.length()).trim(), w));
	}

	private static boolean tall() { return Minecraft.getInstance().getWindow().getGuiScaledHeight() >= 300; }
	static int height(int w) { return 21 + lines(w - 26).size() * 10 + (tall() && !QuestBook.where().isEmpty() ? 10 : 0); }

	static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, String right) {
		Font f = Minecraft.getInstance().font;
		Skin k = Skin.now();
		k.soft(g, x, y, w, h);
		int room = w - 14;
		if (!right.isEmpty()) {
			room -= f.width(right) + 16;
			g.text(f, right, x + w - 7 - f.width(right), y + 6, k.text, k.dark);
			g.pose().pushMatrix();
			g.pose().translate(x + w - 19 - f.width(right), y + 4);
			Skin.icon(g, Skin.Icon.COIN, -2, -2);
			g.pose().popMatrix();
		}
		g.text(f, cut(f, Side.area.isEmpty() ? "SkyBlock" : Side.area, room), x + 7, y + 6, k.text, k.dark);
		Skin.flower(g, x + 7, y + 17);
		List<String> all = lines(w - 26);
		for (int i = 0; i < all.size(); i++) if (22 + i * 10 < h) g.text(f, all.get(i), x + 20, y + 17 + i * 10, k.accent, k.dark);
		int y2 = 17 + all.size() * 10;
		String away = tall() ? QuestBook.where() : "";
		if (!away.isEmpty() && y2 + 13 < h) g.text(f, cut(f, "on: " + away, w - 26), x + 20, y + y2, k.soft, k.dark);
	}

	// ---------- while you play ----------
	private static final int W = 150;
	/** How much room it takes at the bottom of the screen, so the boss bars can sit above it. */
	static int taken() { return shown() ? height(W) + 4 : 0; }
	private static boolean shown() { return GuiMod.active() && GuiMod.config().goalBox && !(Minecraft.getInstance().gui.screen() instanceof SbScreen<?>); }
	static void hud(GuiGraphicsExtractor g) {
		if (!shown()) return;
		int h = height(W);
		draw(g, g.guiWidth() - W - 6, g.guiHeight() - h - 6, W, h, Side.purse);
	}
}
