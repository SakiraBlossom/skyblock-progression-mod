package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Pick a theme. Five are free, one more comes with every rank on the chart. */
public final class ThemeScreen extends Screen {
	private static final int W = 356, CARD_W = 82, CARD_H = 46;
	private final Screen before;
	private int left, top;

	public ThemeScreen(Screen before) { super(Component.literal("Themes")); this.before = before; }

	private int x(int i) { return left + 11 + i % 4 * (CARD_W + 2); }
	private int y(int i) { return top + 30 + i / 4 * (CARD_H + 4); }

	@Override
	protected void init() {
		left = (width - W) / 2; top = Math.max(8, height / 2 - 130);
		addRenderableWidget(new SkinButton(width / 2 - 45, top + 230, 90, 18, () -> "Done", this::onClose));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		Skin now = Skin.now(), k = now;
		for (Skin s : Skin.values()) { int i = s.ordinal(); if (mx >= x(i) && my >= y(i) && mx < x(i) + CARD_W && my < y(i) + CARD_H) k = s; }   // the whole page shows the theme you point at
		k.panel(g, left, top, W, 256);
		k.plate(g, width / 2 - 60, top - 5, 120);
		g.text(font, title, (width - font.width(title)) / 2, top - 1, k.ribbonText(), false);
		int rank = Ranks.now();
		String t = "Your rank: " + Ranks.NAMES[rank] + (rank < 9 ? ". Next theme at " + Ranks.NAMES[rank + 1] + "." : ". Everything unlocked!");
		g.text(font, t, (width - font.width(t)) / 2, top + 17, k.soft, k.dark);
		Skin[] all = Skin.values();
		Skin tip = null;
		for (int i = 0; i < all.length; i++) {
			Skin s = all[i];
			int x = x(i), y = y(i);
			boolean open = Ranks.unlocked(s), hot = mx >= x && my >= y && mx < x + CARD_W && my < y + CARD_H;
			s.plainPanel(g, x + 2, y + 2, CARD_W - 4, CARD_H - 4);
			for (int n = 0; n < 2; n++) s.bigSlot(g, x + 17 + n * 26, y + 9, n == 0);
			if (!open) { g.fill(x, y, x + CARD_W, y + CARD_H, 0xA0100C16); Skin.icon(g, Skin.Icon.LOCK, x + CARD_W / 2 - 8, y + 9); }
			String name = open ? s.label : Ranks.NAMES[s.rank];
			int w = font.width(name);
			g.fill(x + (CARD_W - w) / 2 - 3, y + 31, x + (CARD_W + w) / 2 + 3, y + 42, 0xD0140F1A);
			g.text(font, name, x + (CARD_W - w) / 2, y + 33, s == now ? 0xFFFFE96B : open ? 0xFFFFFFFF : 0xFFB8AFC0, false);
			if (s == now) Skin.icon(g, Skin.Icon.CHECK, x + CARD_W - 17, y + 2);
			if (hot) { g.outline(x, y, CARD_W, CARD_H, open ? 0xFFFFE96B : 0xFF8A8092); if (!open) tip = s; }
		}
		if (tip != null) g.setTooltipForNextFrame(font, Component.literal(tip.label + ": reach the rank " + Ranks.NAMES[tip.rank] + " on the chart"), mx, my);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		Skin[] all = Skin.values();
		for (int i = 0; i < all.length; i++)
			if (e.x() >= x(i) && e.y() >= y(i) && e.x() < x(i) + CARD_W && e.y() < y(i) + CARD_H && Ranks.unlocked(all[i])) {
				GuiMod.config().skin = all[i];
				Skin.use(all[i]);
				minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.1f));
				GuiMod.config().save();
				return true;
			}
		return super.mouseClicked(e, doubled);
	}

	@Override public void onClose() { minecraft.gui.setScreen(before); }
	@Override public boolean isPauseScreen() { return false; }
}
