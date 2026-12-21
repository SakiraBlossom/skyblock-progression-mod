package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Boss bars at the bottom right: big percentage, name, and a red trail that shows the damage you just did. */
public final class BossBars {
	private static final int HEIGHT = 36, MAX = 3;
	private static final long TRAIL_WAITS = 500;
	private static final int DARK = 0x10282D, EDGE = 0x4C9298, HOLE = 0x1C1622, TRAIL = 0xF0503C, RAGE = 0xFF5A4A;

	private static final class Trail { float shown, last; long hitAt; }
	private static final Map<UUID, Trail> TRAILS = new HashMap<>();
	private static long lastFrame = 0;

	private BossBars() {}

	public static void draw(GuiGraphicsExtractor g, Collection<? extends BossEvent> events) {
		long now = System.currentTimeMillis();
		float dt = Math.min(.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		if (HudView.bagOpen()) return;                 // the quick buttons are there now
		if (events.isEmpty()) { TRAILS.clear(); return; }

		Set<UUID> alive = new HashSet<>();
		int w = Math.min(190, g.guiWidth() / 2 - 70), x = g.guiWidth() - w - 10, y = g.guiHeight() - HEIGHT - 6, n = 0;
		for (BossEvent e : events) {
			alive.add(e.getId());
			Trail t = TRAILS.get(e.getId());
			float p = Math.clamp(e.getProgress(), 0f, 1f);
			if (t == null) { t = new Trail(); t.shown = t.last = p; TRAILS.put(e.getId(), t); }
			if (p < t.last - .0005f) t.hitAt = now;
			t.last = p;
			if (p >= t.shown) t.shown = p;
			else if (now - t.hitAt > TRAIL_WAITS) t.shown = Math.max(p, t.shown - .5f * dt);
			if (n++ < MAX) { bar(g, e, p, t.shown, x, y, w, now); y -= HEIGHT + 4; }
		}
		TRAILS.keySet().retainAll(alive);
	}

	private static void bar(GuiGraphicsExtractor g, BossEvent e, float p, float trail, int x, int y, int w, long now) {
		Font font = Minecraft.getInstance().font;
		int color = color(e.getColor());
		boolean low = p < .25f;
		float pulse = low ? .5f + .5f * (float) Math.sin(now / 160.0) : 0;
		int accent = low ? Bars.mix(color, RAGE, .4f + .6f * pulse) : color;

		// big percentage on the left
		String pct = p >= 1 ? "100%" : p < .1f ? String.format(java.util.Locale.ROOT, "%.1f%%", p * 100) : Math.round(p * 100) + "%";
		Component name = e.getName();
		int nw = font.width(name);
		// Notices (always full) with a long text don't need the percentage.
		boolean notice = p >= 1 && nw > w - 26 - font.width(pct) * 2;
		int pw = notice ? 0 : font.width(pct) * 2;
		g.pose().pushMatrix();
		g.pose().translate(x + 8, y);
		g.pose().scale(2, 2);
		if (!notice) outlined(g, font, Component.literal(pct), low ? Bars.mix(0xFFFFFF, RAGE, pulse) : 0xFFFFFF);
		g.pose().popMatrix();

		// name on the right, made smaller when it is long
		int room = w - (notice ? 18 : 26 + pw);
		float s = nw > room ? (float) room / nw : 1;
		g.pose().pushMatrix();
		g.pose().translate(x + w - 10 - nw * s, y + 15 - 8 * s);
		g.pose().scale(s, s);
		outlined(g, font, name, low ? Bars.mix(0xFFFFFF, RAGE, pulse) : 0xFFFFFF);
		g.pose().popMatrix();

		// thin colored line, then the bar with pointed ends
		int by = y + 23, l = x + 6, r = x + w - 8;
		fill(g, l + 4, y + 18, r - 4, y + 21, DARK);
		fill(g, l + 5, y + 19, r - 5, y + 20, accent);
		for (int i = 0; i < 6; i++) { int in = Math.abs(i * 2 - 5) / 2 + 1; fill(g, l - 6 + in, by + i, r + 6 - in, by + i + 1, DARK); }
		fill(g, l - 1, by - 1, r + 1, by + 7, DARK);
		for (int i = 1; i < 5; i++) { int in = i == 1 || i == 4 ? 3 : 1; fill(g, l - 5 + in, by + i, l, by + i + 1, low ? accent : EDGE); fill(g, r, by + i, r + 5 - in, by + i + 1, low ? accent : EDGE); }
		fill(g, l, by, r, by + 6, HOLE);
		int full = r - l - 2, a = l + 1 + Math.round(full * p), b = l + 1 + Math.round(full * trail);
		if (p > 0) {
			a = Math.max(a, l + 2);
			fill(g, l + 1, by + 1, a, by + 5, accent);
			fill(g, l + 1, by + 1, a, by + 2, Bars.mix(accent, 0xFFFFFF, .5f));
			fill(g, l + 1, by + 4, a, by + 5, Bars.mix(accent, 0, .35f));
		}
		if (b > a) { fill(g, a, by + 1, b, by + 5, TRAIL); fill(g, a, by + 1, b, by + 2, 0xFFA08C); }
		if (p > 0 && p < 1) fill(g, a - 1, by, a, by + 6, 0xFFFFFF);
		for (int i = 1; i < 10; i++) { int tx = l + 1 + full * i / 10; fill(g, tx, by + 4, tx + 1, by + 5, HOLE); }
	}

	private static void outlined(GuiGraphicsExtractor g, Font font, Component t, int rgb) {
		Component plain = Component.literal(t.getString().replaceAll("\u00A7.", ""));
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(font, plain, d[0], d[1], 0xFF000000 | DARK, false);
		g.text(font, t, 0, 0, 0xFF000000 | rgb, false);
	}

	private static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb) {
		if (x1 > x0) g.fill(x0, y0, x1, y1, 0xFF000000 | rgb);
	}

	private static int color(BossEvent.BossBarColor c) {
		return switch (c.name()) {
			case "PINK" -> 0xFF7FB4;
			case "BLUE" -> 0x4AA3F5;
			case "RED" -> 0xE8435A;
			case "GREEN" -> 0x7CCB4A;
			case "YELLOW" -> 0xF2BD2E;
			case "PURPLE" -> 0x9A6BF0;
			default -> 0xE6E9EE;
		};
	}
}
