package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hypixel's own dungeon compass, drawn nicer. Hypixel sends it as a boss bar whose name is a long line of blanks with the first
 * three letters of your teammates and signs for closed doors in it. Everything here comes from that line; we never look for
 * players or doors ourselves. Between two updates the marks move with your view, so the compass runs smoothly.
 */
final class Compass {
	private static final class Mark {
		String text; Style style; float at, bearing, yaw; double shown; long seen, since; String full; Identifier face; long looked;
	}
	private static final List<Mark> MARKS = new ArrayList<>();
	private static final Map<String, Identifier> FACES = new HashMap<>();
	private static final Map<String, String> NAMES = new HashMap<>();
	/** How many degrees the whole line covers. Learned from how the marks move when you turn. */
	private static float span = 180;
	private static final List<Float> TRIES = new ArrayList<>();
	private static String last = "";
	private static long fed = 0, frame = 0;

	private Compass() {}

	static boolean blank(int c) { return Character.isWhitespace(c) || Character.isSpaceChar(c) || c == 0x2800 || c == 0x3164 || Character.getType(c) == Character.FORMAT || Character.getType(c) == Character.CONTROL; }

	/** A full bar with lots of blanks and only very short words in it. */
	static boolean is(String plain, float p) {
		if (p < .999f) return false;
		int blanks = 0, word = 0, longest = 0;
		for (int c : plain.codePoints().toArray()) if (blank(c)) { blanks++; word = 0; } else longest = Math.max(longest, ++word);
		return blanks >= 8 && longest <= 5 && (longest > 0 || Side.dungeon);
	}

	/** Takes over the newest line. Called every frame; only does something when the line has changed. */
	static void feed(Component line) {
		long now = System.currentTimeMillis();
		if (now - fed > 5000) { MARKS.clear(); last = ""; }
		fed = now;
		String s = line.getString();
		Minecraft mc = Minecraft.getInstance();
		if (s.equals(last) || mc.player == null) return;
		last = s;
		float yaw = mc.player.getYRot();
		List<Mark> old = new ArrayList<>(MARKS);
		for (Mark m : parse(mc.font, line)) {
			Mark best = null;
			for (Mark o : old) if (o.text.equals(m.text) && (best == null || Math.abs(o.at - m.at) < Math.abs(best.at - m.at))) best = o;
			if (best == null) { best = m; best.since = now; MARKS.add(best); best.bearing = yaw + (m.at - .5f) * span; best.shown = best.bearing; }
			else {
				old.remove(best);
				learn(wrap(yaw - best.yaw), m.at - best.at);
				best.bearing = yaw + (m.at - .5f) * span;
			}
			best.at = m.at; best.yaw = yaw; best.seen = now; best.style = m.style;
		}
	}

	private static void learn(float turned, float moved) {
		if (Math.abs(turned) < 6 || Math.abs(moved) < .03f || Math.abs(turned) > 120) return;
		float s = -turned / moved;
		if (s < 60 || s > 400) return;                    // the teammate walked, that says nothing about the scale
		TRIES.add(s);
		if (TRIES.size() > 25) TRIES.removeFirst();
		if (TRIES.size() >= 5) { List<Float> l = new ArrayList<>(TRIES); l.sort(null); span = l.get(l.size() / 2); }
	}

	private static float wrap(float d) { d %= 360; return d > 180 ? d - 360 : d < -180 ? d + 360 : d; }

	private static List<Mark> parse(Font font, Component line) {
		List<Mark> out = new ArrayList<>();
		float[] x = {0}, from = {0};
		StringBuilder word = new StringBuilder();
		Style[] st = {Style.EMPTY};
		Runnable end = () -> {
			if (word.isEmpty()) return;
			Mark m = new Mark();
			m.text = word.toString(); m.style = st[0]; m.at = (from[0] + x[0]) / 2;
			out.add(m); word.setLength(0);
		};
		line.visit((style, s) -> {
			Style now = style;
			for (int i = 0; i < s.length(); ) {
				int c = s.codePointAt(i); i += Character.charCount(c);
				if (c == 0xA7 && i < s.length()) {              // old color codes inside the text
					var f = net.minecraft.ChatFormatting.getByCode(s.charAt(i)); i++;
					if (f != null) { end.run(); now = f == net.minecraft.ChatFormatting.RESET ? style : now.applyFormat(f); }
					continue;
				}
				String one = new String(Character.toChars(c));
				float w = font.width(Component.literal(one).withStyle(now));
				if (blank(c)) end.run();
				else { if (word.isEmpty()) { from[0] = x[0]; st[0] = now; } word.append(one); }
				x[0] += w;
			}
			return Optional.empty();
		}, Style.EMPTY);
		end.run();
		for (Mark m : out) m.at = Math.clamp(m.at / Math.max(1, x[0]), 0f, 1f);
		return out;
	}

	/** The whole name and the head to three letters, from the player list. */
	private static void who(Minecraft mc, Mark m, long now) {
		if (m.face != null && m.full != null || now - m.looked < 1000 || mc.getConnection() == null || !m.text.matches("\\w{2,3}")) return;
		m.looked = now;
		String key = m.text.toLowerCase(Locale.ROOT);
		m.full = NAMES.get(key); m.face = FACES.get(key);
		String me = mc.player.getGameProfile().name();
		Pattern word = Pattern.compile("(?<!\\w)(" + Pattern.quote(m.text) + "\\w*)");
		for (var p : mc.getConnection().getOnlinePlayers()) {
			String n = p.getProfile().name();
			if (n.matches("\\w+") && n.startsWith(m.text) && !n.equals(me)) { m.full = n; m.face = p.getSkin().body().texturePath(); }
			else if (m.full == null && p.getTabListDisplayName() != null) { Matcher f = word.matcher(p.getTabListDisplayName().getString().replaceAll("\u00A7.", "")); if (f.find() && f.group(1).length() > 3 && !f.group(1).equals(me)) m.full = f.group(1); }
		}
		if (m.full != null) NAMES.put(key, m.full);
		if (m.face != null) FACES.put(key, m.face);
	}

	static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		if (now - fed > 400 || mc.player == null) return;
		float dt = Math.min(.1f, (now - frame) / 1000f), yaw = mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
		frame = now;
		Skin k = Skin.now();
		int mid = g.guiWidth() / 2, free = Math.min(mid - HudView.HOTBAR_END - 6, g.guiWidth() - 205 - mid), w = Math.clamp(free * 2, 120, 260) / 2 * 2, y = 3;
		if (free < 60) y = 36;                                // no room between hotbar and bars: below them
		int x = mid - w / 2, l = x + 9, r = x + w - 9;
		// dark glass, a bit lighter in the middle, with little lines that move when you turn
		g.fill(l, y + 6, r, y + 16, 0xF0140E1A);
		for (int i = 0; i < 4; i++) { int in = (r - l) / 8 * (i + 1); g.fill(l + in, y + 6, r - in, y + 16, 0x10FFFFFF); }
		float each = (r - l) / span;
		for (int d = (int) Math.ceil((yaw - span / 2) / 15) * 15; d <= yaw + span / 2; d += 15) {
			int tx = Math.round(mid + (d - yaw) * each);
			if (tx <= l || tx >= r) continue;
			boolean big = Math.floorMod(d, 45) == 0;
			g.fill(tx, y + (big ? 12 : 14), tx + 1, y + 16, big ? 0x90FFFFFF : 0x50FFFFFF);
		}
		k.compass(g, x, y, w);
		MARKS.removeIf(m -> now - Math.max(m.seen, fed == now ? m.seen : 0) > 60000);
		List<Mark> live = new ArrayList<>();
		for (Mark m : MARKS) if (last.contains(m.text) && m.seen >= newest()) live.add(m);
		MARKS.removeIf(m -> !live.contains(m));
		live.sort((a, b) -> Float.compare(Math.abs(b.at - .5f), Math.abs(a.at - .5f)));      // whoever is straight ahead is on top
		int lastName = Integer.MIN_VALUE;
		for (Mark m : live) {
			who(mc, m, now);
			m.shown += wrap((float) (m.bearing - m.shown)) * (1 - Math.exp(-dt / .09));
			float rel = wrap((float) (m.shown - yaw));
			boolean side = Math.abs(rel) > span / 2;              // further around than the line reaches: waits at the edge
			int mx = Math.clamp(Math.round(mid + rel * each), l + 6, r - 6);
			int color = 0xFF000000 | (m.style.getColor() == null ? 0xFFFFFF : m.style.getColor().getValue());
			boolean person = m.text.matches("\\w{2,3}");
			if (person) {
				g.fill(mx - 5, y + 6, mx + 5, y + 16, side ? color & 0x90FFFFFF : color);
				if (m.face != null) {
					g.blit(RenderPipelines.GUI_TEXTURED, m.face, mx - 4, y + 7, 8, 8, 8, 8, 8, 8, 64, 64);
					g.blit(RenderPipelines.GUI_TEXTURED, m.face, mx - 4, y + 7, 40, 8, 8, 8, 8, 8, 64, 64);
				} else { g.fill(mx - 4, y + 7, mx + 4, y + 15, 0xFF1C1622); String i = m.text.substring(0, 1); g.text(mc.font, i, mx - mc.font.width(i) / 2 + (mc.font.width(i) % 2 == 0 ? 0 : 0), y + 7, color, false); }
				String name = m.full == null ? m.text : m.full;
				float s = Skin.fine();
				int nw = Math.round(mc.font.width(name) * s), nx = Math.clamp(mx - nw / 2, x, x + w - nw);
				g.pose().pushMatrix();
				g.pose().translate(nx, y + 22);
				g.pose().scale(s, s);
				for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(mc.font, name, o[0], o[1], 0xE0140E1A, false);
				g.text(mc.font, name, 0, 0, color, false);
				g.pose().popMatrix();
			} else {
				Component c = Component.literal(m.text).withStyle(m.style);
				g.text(mc.font, c, mx - mc.font.width(c) / 2, y + 7, 0xFFFFFFFF, true);
			}
		}
		k.pointer(g, mid - 5, y + 1);
	}

	private static long newest() { long n = 0; for (Mark m : MARKS) n = Math.max(n, m.seen); return n; }
	/** For the automatic tests. */
	static float span() { return span; }
}
