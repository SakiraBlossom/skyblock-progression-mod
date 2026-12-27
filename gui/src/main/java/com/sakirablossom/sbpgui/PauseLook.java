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

	// ---------- the wind ----------
	/** For the tests: a fixed moment in seconds instead of the clock (negative: the clock). */
	public static double testTime = -1;
	/** How far the lowest sign moves to each side in the strongest gust, in GUI pixels. */
	private static final double REACH = 2.6;
	private static Screen swayIn;
	private static int[] swayBlock;
	private static int swayTop;
	private static double time;

	/**
	 * How far to the side something that hangs at this height is right now. A sign on two chains of the same length stays level and only moves to
	 * the side, so nothing is turned. The further down, the wider the swing and the later it follows; soft gusts come and go.
	 */
	private static double side(int y) {
		if (swayBlock == null || y <= swayTop) return 0;
		double deep = Math.min(1.1, (y - swayTop) / (double) (swayBlock[4] + 10 - swayTop)), t = time - .4 * deep, gust = Math.sin(t * Math.PI / 13);
		double swing = .8 * Math.sin(t * Math.PI * 2 / 3.6) + .2 * Math.sin(t * Math.PI * 2 / 2.1 + 1);
		int scale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		return Math.round(REACH * deep * (.4 + .6 * gust * gust) * swing * scale) / (double) scale;      // whole pixels of the screen, so the pixel art stays sharp
	}

	/** How far this widget is to the side: the signs, and the small buttons of other mods beside them. */
	public static float sway(Object widget) {
		if (swayBlock == null || !(widget instanceof AbstractButton b) || Minecraft.getInstance().gui.screen() != swayIn || !on()) return 0;
		int[] k = swayBlock;
		if (b.getY() < k[1] - 2 || b.getY() + b.getHeight() > k[3] + 2 || b.getX() < k[0] - 30 || b.getX() + b.getWidth() > k[2] + 30) return 0;
		return (float) side(b.getY() + b.getHeight() / 2);
	}

	/** Behind the buttons: the beam with the title and the two chains. */
	public static void behind(GuiGraphicsExtractor g, Screen s) {
		swayBlock = null;
		if (!on()) return;
		int[] b = block(s);
		for (var c : s.children()) if (c instanceof StringWidget t) t.visible = b == null;      // the title is on the beam
		if (b == null) return;
		Skin k = Skin.now();
		int w = Math.min(170, b[2] - b[0] - 34), x = (b[0] + b[2] - w) / 2, y = Math.max(4, b[1] - 30);
		if (GuiMod.config().pauseWind) {
			swayIn = s; swayBlock = b; swayTop = y + 10;
			time = testTime >= 0 ? testTime : System.nanoTime() / 1e9 % 46800;
			k.chain(g, b[0] + 18, y + 10, b[4] - y - 10, PauseLook::side);
			k.chain(g, b[2] - 23, y + 10, b[4] - y - 10, PauseLook::side);
		} else {
			k.chain(g, b[0] + 18, y + 10, b[4] - y - 10);
			k.chain(g, b[2] - 23, y + 10, b[4] - y - 10);
		}
		k.beam(g, x, y, w);
		var font = Minecraft.getInstance().font;
		String t = s.getTitle().getString();
		g.text(font, t, x + (w - font.width(t)) / 2, y + 4, k.ribbonText(), false);
	}

	/** In front of the buttons: the crest of the theme at the lowest sign. */
	public static void front(GuiGraphicsExtractor g, Screen s) {
		int[] b = on() ? block(s) : null;
		if (b == null) return;
		g.pose().pushMatrix();
		g.pose().translate((float) side(b[3]), 0);
		Skin.now().pendant(g, b[0], b[2] - b[0], b[3]);
		g.pose().popMatrix();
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
