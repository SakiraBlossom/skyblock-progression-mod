package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Our item description box: icon, name and rarity on top, the text below. It always fits on the screen:
 * long lines wrap, the box moves away from the edges, big texts get smaller, and very long ones scroll with the mouse wheel.
 */
final class ItemTip {
	private static final int LINE = 10, HEAD = 27, PAD = 8;
	private ItemStack stack = ItemStack.EMPTY, scrolled = ItemStack.EMPTY;
	private List<Component> text = List.of();
	private int mx, my, scroll = 0, hidden = 0;

	void show(ItemStack st, List<Component> lines, int mouseX, int mouseY) { stack = st; text = lines; mx = mouseX; my = mouseY; }
	void clear() { stack = ItemStack.EMPTY; }
	boolean canScroll() { return !stack.isEmpty() && hidden > 0; }
	void scroll(double by) { scroll = Math.clamp(scroll - (int) Math.signum(by) * 2, 0, hidden); }

	void draw(GuiGraphicsExtractor g, Font font) {
		if (stack.isEmpty() || text.isEmpty()) return;
		if (!ItemStack.isSameItemSameComponents(stack, scrolled)) { scrolled = stack.copy(); scroll = 0; }
		Skin k = Skin.now();
		Rarity r = Items.rarity(stack);
		int sw = g.guiWidth() - 8, sh = g.guiHeight() - 8;

		// the rarity line moves into the header
		List<Component> body = new ArrayList<>(text.subList(1, text.size()));
		if (r != null) for (int i = body.size() - 1; i >= 0; i--) if (Rarity.of(List.of(plain(body.get(i)))) != null) { body.remove(i); break; }
		while (!body.isEmpty() && plain(body.getLast()).isBlank()) body.removeLast();
		while (!body.isEmpty() && plain(body.getFirst()).isBlank()) body.removeFirst();

		String kind = kind();
		int want = font.width(text.getFirst()) + 24;
		if (!kind.isEmpty()) want = Math.max(want, font.width(kind) + 24);
		for (Component c : body) want = Math.max(want, font.width(c));
		// Try a normal box, then a wider one, then smaller text.
		float scale = 1;
		int inner = 0, h = 0;
		List<FormattedCharSequence> lines = List.of();
		for (float[] t : new float[][]{{230, 1}, {320, 1}, {320, .8f}, {420, .7f}}) {
			scale = t[1];
			inner = Math.max(90, Math.min(Math.min(want, (int) t[0]), (int) (sw / scale) - 2 * PAD));
			lines = new ArrayList<>();
			for (Component c : body) { if (plain(c).isBlank()) lines.add(FormattedCharSequence.EMPTY); else lines.addAll(font.split(c, inner)); }
			h = HEAD + PAD + lines.size() * LINE + (lines.isEmpty() ? 1 : 7);
			if (h * scale <= sh) break;
		}
		// Still too long? Show a part of it and scroll.
		int room = Math.max(3, (int) ((sh / scale - HEAD - PAD - 7 - LINE) / LINE));
		hidden = h * scale > sh ? Math.max(0, lines.size() - room) : 0;
		scroll = Math.clamp(scroll, 0, hidden);
		int from = scroll, to = hidden > 0 ? Math.min(lines.size(), from + room) : lines.size();
		if (hidden > 0) h = HEAD + PAD + 7 + (room + 1) * LINE;

		List<FormattedCharSequence> title = font.split(text.getFirst(), inner - 22);
		int w = inner + 2 * PAD, rw = (int) Math.ceil(w * scale), rh = (int) Math.ceil(h * scale);
		int x = mx + 12 + rw <= g.guiWidth() - 4 ? mx + 12 : mx - 12 - rw;
		x = Math.clamp(x, 4, Math.max(4, g.guiWidth() - 4 - rw));
		int y = Math.clamp(my - 14, 4, Math.max(4, g.guiHeight() - 4 - rh));

		g.nextStratum();
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		int edge = r == null ? k.accent : 0xFF000000 | r.color, dark = 0xFF000000 | Skin.mix(edge & 0xFFFFFF, 0x120E18, .72f);
		int in2 = 0xF6000000 | Skin.mix(edge & 0xFFFFFF, 0x140F1A, .93f);
		// box: dark outline, colored frame, calm inside
		g.fill(1, -1, w - 1, h + 1, 0xFF0C0910); g.fill(-1, 1, w + 1, h - 1, 0xFF0C0910); g.fill(0, 0, w, h, 0xFF0C0910);
		g.fill(1, 1, w - 1, h - 1, edge);
		g.fill(2, 2, w - 2, h - 2, dark);
		g.fill(3, 3, w - 3, h - 3, in2);
		g.fillGradient(3, 3, w - 3, HEAD + 1, 0xC0000000 | Skin.mix(edge & 0xFFFFFF, 0x140F1A, .45f), 0x60000000 | Skin.mix(edge & 0xFFFFFF, 0x140F1A, .75f));
		g.fill(3, HEAD + 1, w - 3, HEAD + 2, edge);
		int gem = 0xFF000000 | Skin.mix(edge & 0xFFFFFF, 0xFFFFFF, .55f);
		if (r != null) for (int[] c : new int[][]{{0, 0}, {w - 1, 0}, {0, h - 1}, {w - 1, h - 1}}) {
			int s = r.ordinal() >= Rarity.LEGENDARY.ordinal() ? 2 : r.ordinal() >= Rarity.RARE.ordinal() ? 1 : 0;
			for (int d = -s; d <= s; d++) g.fill(c[0] - (s - Math.abs(d)), c[1] + d, c[0] + 1 + (s - Math.abs(d)), c[1] + d + 1, gem);
		}
		// header
		g.fill(6, 6, 24, 24, 0x80000000);
		if (r != null) r.slot(g, 7, 7);
		g.item(stack, 7, 7);
		boolean two = !kind.isEmpty();
		g.text(font, title.getFirst(), 29, two ? 6 : 11, 0xFFFFFFFF, true);
		if (two) g.text(font, kind, 29, 16, r == null ? 0xFFB9AFC4 : 0xFF000000 | Skin.mix(r.color, 0xFFFFFF, .25f), false);
		// text
		int ty = HEAD + 7;
		for (int i = from; i < to; i++, ty += LINE) g.text(font, lines.get(i), PAD, ty, 0xFFFFFFFF, true);
		if (hidden > 0) {
			String t = scroll < hidden ? "Scroll for more" : "End";
			g.text(font, t, (w - font.width(t)) / 2, h - 11, 0xFFB9AFC4, false);
			int track = h - HEAD - 8, bar = Math.max(8, track * (to - from) / lines.size());
			g.fill(w - 5, HEAD + 4, w - 4, HEAD + 4 + track, 0x50FFFFFF);
			g.fill(w - 5, HEAD + 4 + (track - bar) * scroll / hidden, w - 4, HEAD + 4 + (track - bar) * scroll / hidden + bar, edge);
		}
		g.pose().popMatrix();
	}

	/** "Legendary sword" for the second header line. */
	private String kind() {
		for (Component c : text.reversed()) {
			String s = plain(c).trim();
			Rarity r = Rarity.of(List.of(s));
			if (r == null) continue;
			String rest = s.replaceAll("^\\S (?=[A-Z]{4})|(?<=[A-Z]) \\S$", "").replace(r.name().replace('_', ' '), "").trim().toLowerCase(java.util.Locale.ROOT);
			return r.label + (rest.isEmpty() ? "" : " " + rest);
		}
		return "";
	}

	private static String plain(Component c) { return c.getString().replaceAll("\u00A7.", ""); }
}
