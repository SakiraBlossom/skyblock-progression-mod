package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

/**
 * The pause screen on SkyBlock: signs that hang from two chains under a beam (SakiraBlossom's pick). It is still the game's own screen with all of
 * its buttons, also those of other mods; only what they look like is ours.
 */
public final class PauseLook {
	private PauseLook() {}

	public static boolean on() {
		return GuiMod.active() && GuiMod.config().pauseSigns && Minecraft.getInstance().gui.screen() instanceof PauseScreen;
	}

	/** The block of wide buttons in the middle: left, top, right, bottom, and the top of the lowest one. null: there are none (F3 + Esc). */
	private static int[] block(Screen s) {
		int[] b = null;
		for (var c : s.children()) {
			if (!(c instanceof AbstractButton w) || !w.visible || w.getWidth() < 60 || w.getX() > s.width / 2 + 110 || w.getX() + w.getWidth() < s.width / 2 - 110) continue;
			int x = w.getX(), y = w.getY(), r = x + w.getWidth(), e = y + w.getHeight();
			if (b == null) b = new int[]{x, y, r, e, y};
			else { b[0] = Math.min(b[0], x); b[1] = Math.min(b[1], y); b[2] = Math.max(b[2], r); b[3] = Math.max(b[3], e); b[4] = Math.max(b[4], y); }
		}
		return b;
	}

	/** Behind the buttons: the beam with the title and the two chains. */
	public static void behind(GuiGraphicsExtractor g, Screen s) {
		if (!on()) return;
		int[] b = block(s);
		for (var c : s.children()) if (c instanceof StringWidget t) t.visible = b == null;      // the title is on the beam
		if (b == null) return;
		Skin k = Skin.now();
		int w = Math.min(170, b[2] - b[0] - 34), x = (b[0] + b[2] - w) / 2, y = Math.max(4, b[1] - 30);
		k.chain(g, b[0] + 18, y + 10, b[4] - y - 10);
		k.chain(g, b[2] - 23, y + 10, b[4] - y - 10);
		k.beam(g, x, y, w);
		var font = Minecraft.getInstance().font;
		String t = s.getTitle().getString();
		g.text(font, t, x + (w - font.width(t)) / 2, y + 4, k.ribbonText(), false);
	}

	/** In front of the buttons: the crest of the theme at the lowest sign. */
	public static void front(GuiGraphicsExtractor g, Screen s) {
		int[] b = on() ? block(s) : null;
		if (b != null) Skin.now().pendant(g, b[0], b[2] - b[0], b[3]);
	}

	/** The face of a button. false: not ours, the game draws its own. */
	public static boolean sign(GuiGraphicsExtractor g, AbstractButton b) {
		if (!on()) return false;
		Skin k = Skin.now();
		int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
		k.button(g, x, y, w, h, b.active && b.isHoveredOrFocused());
		if (w >= 40 && h == 20) { k.cap(g, x, y); k.cap(g, x + w - 4, y); }
		if (!b.active) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x80100C16);
		return true;
	}

	/** Face and text of a normal button. A text that is too long for the sign stays with the game, which lets it scroll. */
	public static boolean plain(GuiGraphicsExtractor g, AbstractButton b) {
		var font = Minecraft.getInstance().font;
		String t = b.getMessage().getString();
		int wide = font.width(t);
		if (!on() || wide > b.getWidth() - 10) return false;
		sign(g, b);
		Skin k = Skin.now();
		g.text(font, t, b.getX() + (b.getWidth() - wide + 1) / 2, b.getY() + (b.getHeight() - 8) / 2, b.active ? k.text : k.soft, k.dark);
		return true;
	}
}
