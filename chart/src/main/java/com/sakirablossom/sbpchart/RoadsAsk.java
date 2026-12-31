package com.sakirablossom.sbpchart;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** "Help us map the roads?": asked once on SkyBlock, and again whenever you type /sbpchart roads. Without a yes nothing is noted or sent. */
public final class RoadsAsk extends Screen {
	private static final String INTRO = "The trail still gets lost sometimes. You can help us fix that just by playing: the mod notes where you walk and sends it to us.";
	private static final String[] WHAT = {"Every few minutes: the name of the island and the points of your way. It looks like this:", "Hub: (-3, 70, -68) (2, 70, -61) (9, 71, -60)",
		"It goes to skyblockprogression.com and is saved with the day, nothing else. Nobody can see who walked there. Like every website, the server sees your internet address while it answers, but that is not saved with the roads.", "We build the roads for the trail out of it, for everybody."};
	private static final int W = 310, BW = 135, BH = 22;
	private static final String[] POINTS = {"Anonymous: no name, no account, no chat", "Only the island and the points where you walked", "Never your own island, your Garden or dungeons"};
	private final Progress pro = ChartMod.progress();
	/** The second page: what exactly is sent. */
	private boolean more;
	private int x, y, h, linkY;

	public RoadsAsk() { super(Component.literal("Help us map the roads?")); }
	@Override public boolean isPauseScreen() { return false; }

	private List<FormattedCharSequence> wrap(String s, int w) { return font.split(Component.literal(s), w); }
	/** As high as the longer of the two pages needs it, so nothing jumps when you change the page. */
	private int tall() {
		int tw = W - 40, a = 14 + 27 + wrap(INTRO, tw).size() * 10 + 5, b = 14;
		for (String s : POINTS) a += wrap(s, tw - 14).size() * 10 + 2;
		for (String s : WHAT) b += wrap(s, tw).size() * 10 + 3;
		return 17 + Math.max(a, b) + 4 + 57;
	}
	private String state() { return pro.roads() == null ? "You can change your mind any time: /sbpchart roads" : pro.roads() ? String.format(java.util.Locale.ROOT, "Right now you help. Sent so far: %,.0f blocks. Thank you!", pro.roadsSent()) : "Right now you don't help."; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fillGradient(0, 0, width, height, 0xA0100C16, 0xC0100C16);
		Skin k = Skin.now();
		h = tall(); x = (width - W) / 2; y = (height - h) / 2;
		k.panel(g, x, y, W, h);
		int tx = x + 20, tw = W - 40, yy = y + 17;
		center(g, more ? "What exactly is sent?" : "Help us map the roads?", yy, k.accent);
		yy += 14;
		if (more) {
			for (String s : WHAT) {
				boolean sample = s.startsWith("Hub:");
				for (var l : wrap(s, tw)) { g.text(font, l, tx + (sample ? 8 : 0), yy, sample ? k.accent : k.text, k.dark); yy += 10; }
				yy += 3;
			}
		} else {
			road(g, tx + 6, yy, tw - 12); yy += 27;
			for (var l : wrap(INTRO, tw)) { g.text(font, l, tx, yy, k.text, k.dark); yy += 10; }
			yy += 5;
			for (String s : POINTS) { tick(g, tx, yy); for (var l : wrap(s, tw - 14)) { g.text(font, l, tx + 14, yy, k.text, k.dark); yy += 10; } yy += 2; }
		}
		linkY = y + h - 57;
		String link = more ? "Back" : "What exactly is sent?";
		int lw = font.width(link), lx = x + (W - lw) / 2;
		boolean over = over(mx, my, lx - 4, linkY - 2, lw + 8, 12);
		g.text(font, link, lx, linkY, over ? k.accent : k.soft, k.dark); g.fill(lx, linkY + 9, lx + lw, linkY + 10, over ? k.accent : k.soft);
		// both answers look the same: it is your choice
		int by = y + h - 43;
		answer(g, k, x + 16, by, "No, thanks", mx, my); answer(g, k, x + W - 16 - BW, by, "Yes, I'll help", mx, my);
		String st = state();
		g.pose().pushMatrix(); g.pose().translate(x + W / 2f, y + h - 17f); g.pose().scale(.75f, .75f); g.text(font, st, -font.width(st) / 2, 0, k.soft, k.dark); g.pose().popMatrix();
	}
	private void answer(GuiGraphicsExtractor g, Skin k, int bx, int by, String t, int mx, int my) { k.button(g, bx, by, BW, BH, over(mx, my, bx, by, BW, BH)); g.text(font, t, bx + (BW - font.width(t)) / 2, by + 7, k.text, k.dark); }
	private void center(GuiGraphicsExtractor g, String s, int yy, int c) { g.text(font, s, x + (W - font.width(s)) / 2, yy, c, Skin.now().dark); }
	private static boolean over(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }
	/** A small green check mark. */
	private static void tick(GuiGraphicsExtractor g, int x, int y) { for (int[] p : new int[][]{{0, 4}, {1, 5}, {2, 6}, {3, 5}, {4, 4}, {5, 3}, {6, 2}, {7, 1}}) { g.fill(x + p[0], y + p[1], x + p[0] + 1, y + p[1] + 2, 0xFF3F9F55); } }
	/** A winding road of dots, with a blossom at every bend. */
	private static void road(GuiGraphicsExtractor g, int x, int y, int w) {
		for (int i = 0; i <= w - 6; i += 5) { int yy = y + 10 + (int) Math.round(Math.sin(i / 21.0) * 6); g.fill(x + i, yy + 1, x + i + 3, yy + 4, 0x50000000); g.fill(x + i, yy, x + i + 3, yy + 3, i / 5 % 2 == 0 ? 0xFFFF9CCB : 0xFFFFC4DF); }
		for (double b = 21 * Math.PI / 2; b < w - 6; b += 21 * Math.PI) Skin.flower(g, x + (int) b - 4, y + 7 + (int) Math.round(Math.sin(b / 21.0) * 6));
	}

	private void say(boolean yes) {
		pro.roads(yes);
		if (!yes) Walks.forget();
		if (yes) Sounds.track(); else Sounds.page();
		onClose();
		if (minecraft.player != null) minecraft.player.sendSystemMessage(Component.literal(yes ? "Thank you! Just play like always, the mod does the rest. To stop: /sbpchart roads" : "All right, nothing is noted or sent.").withColor(0xFFB6D9));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		double mx = e.x(), my = e.y();
		int by = y + h - 43;
		if (over(mx, my, x + 16, by, BW, BH)) { say(false); return true; }
		if (over(mx, my, x + W - 16 - BW, by, BW, BH)) { say(true); return true; }
		if (over(mx, my, x + W / 2 - 60, linkY - 2, 120, 12)) { more = !more; Sounds.page(); return true; }
		return super.mouseClicked(e, doubled);
	}
	/** For the tests: the middle of "no", "yes" and the link. */
	public int[] testSpots() { int by = y + h - 43 + BH / 2; return new int[]{x + 16 + BW / 2, by, x + W - 16 - BW / 2, by, x + W / 2, linkY + 4}; }
}
