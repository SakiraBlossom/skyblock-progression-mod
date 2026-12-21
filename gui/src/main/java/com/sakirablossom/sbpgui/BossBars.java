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
	private static final int HEIGHT = 38, MAX = 3;
	private static final long TRAIL_WAITS = 500;
	private static final int DARK = 0x140E1A, RAGE = 0xFF5A4A;

	private static final long OPENS = 650, CLOSES = 900;
	/** Remembers a bar a little longer than the game does, so it can close nicely. */
	private static final class Trail { float shown, last; long hitAt, since, gone; int fill; Component name; }
	private static final Map<UUID, Trail> TRAILS = new HashMap<>();
	private static long lastFrame = 0;

	private BossBars() {}

	public static void draw(GuiGraphicsExtractor g, Collection<? extends BossEvent> events) {
		long now = System.currentTimeMillis();
		float dt = Math.min(.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		if (HudView.bagOpen()) return;                 // the quick buttons are there now
		if (events.isEmpty() && TRAILS.isEmpty()) return;

		Set<UUID> alive = new HashSet<>();
		int w = Math.min(204, g.guiWidth() / 2 - 60), x = g.guiWidth() - w - 10, y = g.guiHeight() - HEIGHT - 6, n = 0;
		for (BossEvent e : events) {
			alive.add(e.getId());
			Trail t = TRAILS.get(e.getId());
			float p = Math.clamp(e.getProgress(), 0f, 1f);
			if (t == null) { t = new Trail(); t.shown = t.last = p; t.since = now; TRAILS.put(e.getId(), t); }
			t.gone = 0; t.fill = filling(e.getColor()); t.name = e.getName();
			if (p < t.last - .0005f) t.hitAt = now;
			t.last = p;
			if (p >= t.shown) t.shown = p;
			else if (now - t.hitAt > TRAIL_WAITS) t.shown = Math.max(p, t.shown - .5f * dt);
			if (n++ < MAX) { stage(g, t, p, x, y, w, now, ease(Math.min(1, (now - t.since) / (float) OPENS))); y -= HEIGHT + 4; }
		}
		// bars that just ended: a beaten boss empties and closes
		for (var it = TRAILS.entrySet().iterator(); it.hasNext(); ) {
			var en = it.next();
			Trail t = en.getValue();
			if (alive.contains(en.getKey())) continue;
			if (t.gone == 0) t.gone = now;
			float k = 1 - (now - t.gone) / (float) CLOSES;
			if (k <= 0) { it.remove(); continue; }
			if (n++ < MAX) { t.shown = Math.max(0, t.shown - 1.2f * dt); stage(g, t, t.last < .3f ? 0 : t.last, x, y, w, now, ease(k)); y -= HEIGHT + 4; }
		}
	}

	private static float ease(float t) { return 1 - (1 - t) * (1 - t) * (1 - t); }

	/** Opens from the right edge and closes back into it. */
	private static void stage(GuiGraphicsExtractor g, Trail t, float p, int x, int y, int w, long now, float open) {
		int cut = Math.round((w + 14) * open);
		if (cut < 3) return;
		g.enableScissor(x + w + 8 - cut, y - 4, x + w + 10, y + HEIGHT + 4);
		bar(g, t.name, t.fill, p, t.shown, x, y, w, now);
		g.disableScissor();
	}

	/** Emblem that fits the boss, by words in its name. */
	private static int emblem(String n) {
		n = n.toLowerCase(java.util.Locale.ROOT);
		String[] words = {"zombie|revenant|ghoul|crypt|golem", "skelet|bonzo|scarf|professor|thorn|livid|sadan|lord|headless|bone", "wither|necron|storm|goldor|maxor", "dragon|drake", "spider|tarantula|brood|arachne", "ender|void|endstone", "blaze|inferno|demon|magma|ashfang|kuudra|vanquisher|flame"};
		for (int i = 0; i < words.length; i++) for (String w : words[i].split("\\|")) if (n.contains(w)) return i + 1;
		return 0;
	}

	private static void bar(GuiGraphicsExtractor g, Component name, int fill, float p, float trail, int x, int y, int w, long now) {
		Font font = Minecraft.getInstance().font;
		Skin k = Skin.now();
		boolean low = p < .25f;
		float pulse = low ? .5f + .5f * (float) Math.sin(now / 160.0) : 0;
		int white = low ? Bars.mix(0xFFFFFF, RAGE, pulse) : 0xFFFFFF, fy = y + 14, l = x + 18, r = x + w - 12;

		// tab with the percentage; notices (always full) with a long text don't need it
		String pct = p >= 1 ? "100%" : String.format(java.util.Locale.ROOT, "%.1f%%", p * 100);
		int nw = font.width(name), pw = font.width(pct) + 28;
		boolean notice = p >= 1 && nw > w - 34 - pw;
		if (notice) pw = 0;
		else { k.bossTab(g, x + 24, y, pw); g.pose().pushMatrix(); g.pose().translate(x + 24 + (pw - font.width(pct)) / 2f, y + 5); outlined(g, font, Component.literal(pct), white); g.pose().popMatrix(); }

		// name on the right, made smaller when it is long
		int room = w - 32 - pw;
		float s = nw > room ? (float) room / nw : 1;
		g.pose().pushMatrix();
		g.pose().translate(x + w - 8 - nw * s, y + 13 - 8 * s);
		g.pose().scale(s, s);
		outlined(g, font, name, white);
		g.pose().popMatrix();

		// glass, damage you just did, then the liquid
		int by = fy + 5, full = r - l - 1, a = l + Math.round(full * p), b = l + Math.round(full * trail);
		fill(g, l, by, r + 1, by + 10, DARK);
		fill(g, l, by + 7, r + 1, by + 10, 0x2A1220);
		if (b > a) { fill(g, a, by, b, by + 10, 0xE8503C); fill(g, a, by + 1, b, by + 3, 0xFFC09A); fill(g, a, by + 8, b, by + 10, 0x9A2430); }
		if (p > 0) {
			Skin.liquid(g, l, by, a - l, fill, (int) (now / 110 % 64), 1);
			if (low) Skin.liquid(g, l, by, a - l, 1, (int) (now / 110 % 64), .35f + .65f * pulse);          // glowing cracks when it is nearly beaten
		}
		for (int i = 1; i < 10; i++) { int tx = l + full * i / 10; g.fill(tx, by + (i == 5 ? 5 : 7), tx + 1, by + 10, 0x90100814); }
		k.bossFrame(g, x + 16, fy, w - 16);
		if (p > 0 && p < 1) k.bossMarker(g, a - 3, fy + 2);
		k.bossMedal(g, x, fy - 3);
		Skin.vital(g, x + 5, fy + 2, 128 + emblem(name.getString()) * 32, 112, 32, 32, 1);
	}

	private static void outlined(GuiGraphicsExtractor g, Font font, Component t, int rgb) {
		Component plain = Component.literal(t.getString().replaceAll("\u00A7.", ""));
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(font, plain, d[0], d[1], 0xFF000000 | DARK, false);
		g.text(font, t, 0, 0, 0xFF000000 | rgb, false);
	}

	private static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb) {
		if (x1 > x0) g.fill(x0, y0, x1, y1, 0xFF000000 | rgb);
	}

	/** Row of the filling in vitals.png. */
	private static int filling(BossEvent.BossBarColor c) {
		return switch (c.name()) { case "PINK" -> 3; case "BLUE" -> 6; case "RED" -> 0; case "GREEN" -> 13; case "YELLOW" -> 2; case "PURPLE" -> 4; default -> 8; };
	}
}
