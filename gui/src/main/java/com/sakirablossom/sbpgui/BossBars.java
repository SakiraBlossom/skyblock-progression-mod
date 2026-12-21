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
	static final int HEIGHT = 38;
	private static final int MAX = 3;
	private static final long TRAIL_WAITS = 500;
	private static final int DARK = 0x140E1A, QDARK = 0x10282D, RAGE = 0xFF5A4A;

	private static final long OPENS = 650, CLOSES = 900;
	/** Remembers a bar a little longer than the game does, so it can close nicely. */
	private static final class Trail { float shown, last; long hitAt, since, gone; int fill, color; Component name; boolean boss; }
	private static final Map<UUID, Trail> TRAILS = new HashMap<>();
	private static long lastFrame = 0;
	/** The bars that were Hypixel's compass. */
	private static final Set<UUID> COMPASS = new HashSet<>();

	private BossBars() {}
	/** For the automatic tests: how many degrees the compass covers. */
	public static void testName(String first, String full) { Compass.name(first, full); }
	public static boolean testHead(String first) { return Compass.head(first); }
	public static boolean testCompass() { return Compass.shown(); }
	public static boolean testFight() { return fighting; }
	public static float testSpan() { return Compass.span(); }

	/** The Watcher has let you pass. */
	private static boolean watched = false;
	/** Only read, never changed. */
	public static void chat(String text) {
		String s = text.replaceAll("\u00A7.", "").trim();
		if (s.startsWith("[BOSS] The Watcher: You have proven yourself")) watched = true;
		else if (s.startsWith("[BOSS] The Watcher:")) watched = false;
	}

	/** A boss is there: its bar takes the place of the quest box. */
	static boolean fighting = false;

	public static void draw(GuiGraphicsExtractor g, Collection<? extends BossEvent> events) {
		long now = System.currentTimeMillis();
		float dt = Math.min(.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		if (HudView.bagOpen()) return;                 // the quick buttons are there now
		if (events.isEmpty() && TRAILS.isEmpty()) { fighting = false; return; }
		boolean fight = false;

		Set<UUID> alive = new HashSet<>();
		int w = Math.min(204, g.guiWidth() / 2 - 60), x = g.guiWidth() - w - 10, y = g.guiHeight() - HEIGHT - 6 - GoalBox.taken(), n = 0;
		for (BossEvent e : events) {
			String plain = e.getName().getString().replaceAll("\u00A7.", "").trim();
			if (plain.startsWith("Objective: ")) { GoalBox.hypixel(plain.substring(11)); if (GoalBox.wanted()) { TRAILS.remove(e.getId()); continue; } }
			remember(e.getName().getString());
			float p = Math.clamp(e.getProgress(), 0f, 1f);
			Trail t = TRAILS.get(e.getId());
			String raw = e.getName().getString().replaceAll("\u00A7.", "");
			// once a bar was the compass it stays the compass, even when Hypixel changes how full it is or what is in it (after the Watcher)
			if (Compass.is(raw, p) || COMPASS.contains(e.getId()) && Compass.still(raw)) { COMPASS.add(e.getId()); Compass.feed(e.getName()); TRAILS.remove(e.getId()); continue; }
			if (watched && plain.contains("The Watcher")) { TRAILS.remove(e.getId()); continue; }      // beaten, but Hypixel leaves its bar on the screen
			if (pointless(plain, p) && (t == null || !t.boss)) { TRAILS.remove(e.getId()); continue; }
			alive.add(e.getId());
			if (t == null) { t = new Trail(); t.shown = t.last = p; t.since = now; TRAILS.put(e.getId(), t); }
			t.gone = 0; t.fill = filling(e.getColor()); t.color = color(e.getColor()); t.name = tidy(e.getName()); t.boss |= p < .999f || known(plain); fight |= t.boss && isBoss(t.name.getString()); if (t.boss && isBoss(t.name.getString()) && !plain.contains("The Watcher")) Compass.bossSeen();
			if (p < t.last - .0005f) t.hitAt = now;
			t.last = p;
			if (p >= t.shown) t.shown = p;
			else if (now - t.hitAt > TRAIL_WAITS) t.shown = Math.max(p, t.shown - .5f * dt);
			if (n++ < MAX) { stage(g, t, p, x, y, w, now, ease(Math.min(1, (now - t.since) / (float) OPENS))); y -= HEIGHT + 4; }
		}
		if (fighting != fight) fighting = fight;
		// bars that just ended: a beaten boss empties and closes
		for (var it = TRAILS.entrySet().iterator(); it.hasNext(); ) {
			var en = it.next();
			Trail t = en.getValue();
			if (alive.contains(en.getKey())) continue;
			if (t.gone == 0) t.gone = now;
			float k = 1 - (now - t.gone) / (float) CLOSES;
			if (k <= 0) { it.remove(); continue; }
			fighting |= t.boss;                            // until the beaten boss's bar has closed
			if (n++ < MAX) { t.shown = Math.max(0, t.shown - 1.2f * dt); stage(g, t, t.last < .3f ? 0 : t.last, x, y, w, now, ease(k)); y -= HEIGHT + 4; }
		}
	}

	private static float ease(float t) { return 1 - (1 - t) * (1 - t) * (1 - t); }

	/** Opens from the right edge and closes back into it. */
	private static void stage(GuiGraphicsExtractor g, Trail t, float p, int x, int y, int w, long now, float open) {
		int cut = Math.round((w + 14) * open);
		if (cut < 3) return;
		g.enableScissor(x + w + 8 - cut, y - 4, x + w + 10, y + HEIGHT + 4);
		if (t.boss && isBoss(t.name.getString())) bar(g, t.name, t.fill, p, t.shown, x, y, w, now); else quest(g, t.name, t.color, p, t.shown, x, y, w, now);
		g.disableScissor();
	}

	/** Names of bosses we know, even while they still have all their health. */
	private static boolean known(String n) { return emblem(n) > 0 || n.contains("\u2764") || n.toLowerCase(java.util.Locale.ROOT).matches(".*\\b(watcher|priest|warden|king|queen|emperor|duke|outlaw|bladesoul|corleone|jawbus|thunder|goblin|boss)\\b.*"); }

	/** In dungeons Hypixel keeps a full bar on the screen that is no boss: empty, with the name of a player, or with something unknown. */
	private static boolean pointless(String name, float p) {
		String n = tidy(Component.literal(name)).getString();
		if (n.isEmpty()) return true;
		if (p < .999f) return false;
		var net = Minecraft.getInstance().getConnection();
		if (net != null && n.length() >= 3 && n.indexOf(' ') < 0) for (var q : net.getListedOnlinePlayers()) {
			if (q.getProfile().name().toLowerCase(java.util.Locale.ROOT).startsWith(n.toLowerCase(java.util.Locale.ROOT))) return true;
			if (q.getTabListDisplayName() != null && q.getTabListDisplayName().getString().replaceAll("\u00A7.", "").toLowerCase(java.util.Locale.ROOT).contains(" " + n.toLowerCase(java.util.Locale.ROOT))) return true;
		}
		return Side.dungeon && !known(n);
	}

	/** Hypixel fills some names up with blanks, which would make the text tiny. One blank is enough. */
	private static Component tidy(Component name) {
		net.minecraft.network.chat.MutableComponent out = Component.empty();
		boolean[] gap = {true, false};                                    // at a blank right now? is one waiting?
		name.visit((style, s) -> {
			net.minecraft.network.chat.Style now = style;
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < s.length(); ) {
				int c = s.codePointAt(i); i += Character.charCount(c);
				if (c == 0xA7 && i < s.length()) {                      // old color codes become real styles, so the outline can follow them
					var f = net.minecraft.ChatFormatting.getByCode(s.charAt(i)); i++;
					if (f == null) continue;
					if (!b.isEmpty()) { out.append(Component.literal(b.toString()).withStyle(now)); b.setLength(0); }
					now = f == net.minecraft.ChatFormatting.RESET ? style : now.applyLegacyFormat(f);
					continue;
				}
				if (Compass.blank(c)) { if (!gap[0]) gap[1] = true; gap[0] = true; continue; }
				if (gap[1]) { b.append(' '); gap[1] = false; }
				b.appendCodePoint(c); gap[0] = false;
			}
			if (!b.isEmpty()) out.append(Component.literal(b.toString()).withStyle(now));
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
		return out;
	}


	private static final java.util.LinkedHashSet<String> LAST = new java.util.LinkedHashSet<>();
	private static void remember(String s) { if (LAST.add(s)) GuiMod.LOG.info("Bar at the top: {}", escape(s)); if (LAST.size() > 30) LAST.removeFirst(); }
	/** For /sbpgui bars: the last texts exactly as they came, unusual characters as numbers. */
	static java.util.List<String> last() {
		java.util.List<String> out = new java.util.ArrayList<>();
		for (String s : LAST) out.add(escape(s));
		return out;
	}
	private static String escape(String s) { StringBuilder b = new StringBuilder(); for (char c : s.toCharArray()) b.append(c >= 32 && c < 127 ? String.valueOf(c) : String.format("[%04X]", (int) c)); return b.toString(); }

	/** Hypixel also uses boss bars for objectives, events and timers. Those have a word with a colon, or name an event. */
	private static boolean isBoss(String n) { return !n.replaceAll("\u00A7.", "").matches("(?is).*(:|objective|quest|event|passive|active in|starts in|ends in|festival|contest).*"); }

	/** The very first bar design (GUI 0.1.1), for objectives and events. */
	static void quest(GuiGraphicsExtractor g, Component name, int color, float p, float trail, int x, int y, int w, long now) {
		Font font = Minecraft.getInstance().font;
		boolean low = p < .25f;
		float pulse = low ? .5f + .5f * (float) Math.sin(now / 160.0) : 0;
		int accent = low ? Bars.mix(color, RAGE, .4f + .6f * pulse) : color;

		// big percentage on the left
		String pct = p >= 1 ? "100%" : p < .1f ? String.format(java.util.Locale.ROOT, "%.1f%%", p * 100) : Math.round(p * 100) + "%";
		int nw = font.width(name);
		// Notices are always full, so they don't need the percentage.
		boolean notice = p >= 1;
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
		fill(g, l + 4, y + 18, r - 4, y + 21, QDARK);
		fill(g, l + 5, y + 19, r - 5, y + 20, accent);
		for (int i = 0; i < 6; i++) { int in = Math.abs(i * 2 - 5) / 2 + 1; fill(g, l - 6 + in, by + i, r + 6 - in, by + i + 1, QDARK); }
		fill(g, l - 1, by - 1, r + 1, by + 7, QDARK);
		for (int i = 1; i < 5; i++) { int in = i == 1 || i == 4 ? 3 : 1; fill(g, l - 5 + in, by + i, l, by + i + 1, low ? accent : 0x4C9298); fill(g, r, by + i, r + 5 - in, by + i + 1, low ? accent : 0x4C9298); }
		fill(g, l, by, r, by + 6, 0x1C1622);
		int full = r - l - 2, a = l + 1 + Math.round(full * p), b = l + 1 + Math.round(full * trail);
		if (p > 0) {
			a = Math.max(a, l + 2);
			fill(g, l + 1, by + 1, a, by + 5, accent);
			fill(g, l + 1, by + 1, a, by + 2, Bars.mix(accent, 0xFFFFFF, .5f));
			fill(g, l + 1, by + 4, a, by + 5, Bars.mix(accent, 0, .35f));
		}
		if (b > a) { fill(g, a, by + 1, b, by + 5, 0xF0503C); fill(g, a, by + 1, b, by + 2, 0xFFA08C); }
		if (p > 0 && p < 1) fill(g, a - 1, by, a, by + 6, 0xFFFFFF);
		for (int i = 1; i < 10; i++) { int tx = l + 1 + full * i / 10; fill(g, tx, by + 4, tx + 1, by + 5, 0x1C1622); }
	}

	/** Emblem that fits the boss, by words in its name. */
	private static int emblem(String n) {
		n = n.toLowerCase(java.util.Locale.ROOT);
		String[] words = {"zombie|revenant|ghoul|crypt|golem", "skelet|bonzo|scarf|professor|thorn|livid|sadan|lord|headless|bone", "wither|necron|storm|goldor|maxor", "dragon|drake", "spider|tarantula|brood|arachne", "ender|void|endstone|watcher", "blaze|inferno|demon|magma|ashfang|kuudra|vanquisher|flame"};
		for (int i = 0; i < words.length; i++) for (String w : words[i].split("\\|")) if (n.contains(w)) return i + 1;
		return 0;
	}

	private static void bar(GuiGraphicsExtractor g, Component name, int fill, float p, float trail, int x, int y, int w, long now) {
		Font font = Minecraft.getInstance().font;
		Skin k = Skin.now();
		boolean low = p < .25f;
		float pulse = low ? .5f + .5f * (float) Math.sin(now / 260.0) : 0;
		int white = low ? Bars.mix(0xFFFFFF, RAGE, pulse) : 0xFFFFFF, fy = y + 14, l = x + 13, r = x + w - 25;

		// tab with the percentage next to the emblem on the right
		String pct = p >= 1 ? "100%" : String.format(java.util.Locale.ROOT, "%.1f%%", p * 100);
		int nw = font.width(name), pw = font.width("88.8%") + 24, tx = x + w - 24 - pw;
		k.bossTab(g, tx, y, pw);
		g.pose().pushMatrix(); g.pose().translate(tx + (pw - font.width(pct)) / 2, y + 5); outlined(g, font, Component.literal(pct), white); g.pose().popMatrix();

		// name on the left, made smaller when it is long
		int room = w - 34 - pw;
		float s = nw > room ? (float) room / nw : 1;
		g.pose().pushMatrix();
		g.pose().translate(x + 8, y + 13 - 8 * s);
		g.pose().scale(s, s);
		outlined(g, font, name, white);
		g.pose().popMatrix();

		// it empties toward the emblem: liquid first, then the damage you just did, then the dark glass
		int by = fy + 5;
		float full = r - l, a = r - full * p, b = r - full * trail, time = now % 6_400_000 / 180f;
		fill(g, l, by, r, by + 10, DARK);
		if (p > 0) {
			Skin.liquid(g, l, by, r - l, fill, -time, 1);
			Skin.cracks(g, Math.round(a), r, by, Skin.broken((.5f - p) / .45f));             // breaks more and more below half
		}
		Skin.grid(g, l, b, by, by + 10, 0xFF000000 | DARK); Skin.grid(g, l, b, by + 7, by + 10, 0xFF2A1220);
		Skin.grid(g, b, a, by, by + 10, 0xFFE8503C); Skin.grid(g, b, a, by + 1, by + 2, 0xFFFFB08A); Skin.grid(g, b, a, by + 8, by + 10, 0xFF9A2430);
		k.bossFrame(g, x, fy, w - 26);
		if (p > 0 && p < 1) { k.bossMarker(g, Math.round(a) - 4, fy + 2); }
		k.bossMedal(g, x + w - 28, fy - 3);
		Skin.vital(g, x + w - 21, fy + 2, 128 + emblem(name.getString()) * 32, 112, 32, 32, 1);
	}

	private static void outlined(GuiGraphicsExtractor g, Font font, Component t, int rgb) {
		// the outline has the same bold and italic letters as the text, only dark; otherwise the two don't line up
		net.minecraft.network.chat.MutableComponent plain = Component.empty();
		t.visit((style, s) -> { plain.append(Component.literal(s).withStyle(style.withColor(DARK))); return java.util.Optional.empty(); }, net.minecraft.network.chat.Style.EMPTY);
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
