package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hypixel's own dungeon compass, drawn nicer. Hypixel sends it as a boss bar whose name is a long line of blanks with the first
 * three letters of your teammates and signs for closed doors in it. Everything here comes from that line; we never look for
 * players or doors ourselves. Between two updates the marks move with your view, so the compass runs smoothly.
 * The dial is a half circle: straight ahead is on top, your left and right are at the ends.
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

	private static boolean letter(int c) { return Character.isLetterOrDigit(c) || c == '_'; }

	/** A full bar with lots of blanks and only very short words in it. */
	static boolean is(String plain, float p) {
		if (p < .999f) return false;
		int blanks = 0, word = 0, longest = 0;
		for (int c : plain.codePoints().toArray()) if (blank(c)) { blanks++; word = 0; } else longest = Math.max(longest, ++word);
		if (blanks >= 15 && longest <= 18 && longest % 3 <= 1) return true;      // heads close together: "BasAKTC0s"
		return blanks >= 8 && longest <= 5 && (longest > 0 || Side.dungeon);
	}

	/** A bar that was the compass already: still mostly blanks, but the words may be longer and the bar not full. */
	static boolean still(String plain) {
		int blanks = 0, other = 0;
		for (int c : plain.codePoints().toArray()) if (blank(c)) blanks++; else other++;
		return blanks >= 8 && blanks >= other;
	}

	/**
	 * While the Watcher is there and after it, Hypixel sends no compass until the end of the run. The dial stays with your degrees;
	 * your teammates are not on it then, because we only show what Hypixel tells us.
	 */
	private static Object run;
	static void bossSeen() { run = null; }
	private static boolean stays(Minecraft mc) { return Side.dungeon && run != null && run == mc.level; }

	static boolean shown() { if (stays(Minecraft.getInstance())) return true; return System.currentTimeMillis() - fed < 400; }

	/** Takes over the newest line. Called every frame; only does something when the line has changed. */
	static void feed(Component line) {
		long now = System.currentTimeMillis();
		if (now - fed > 5000) { MARKS.clear(); last = ""; }
		fed = now;
		String s = line.getString();
		Minecraft mc = Minecraft.getInstance();
		run = mc.level;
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
				if (blank(c) || !word.isEmpty() && letter(c) != letter(word.codePointAt(word.length() - 1))) end.run();
				if (!blank(c)) { if (word.isEmpty()) { from[0] = x[0]; st[0] = now; } word.append(one); }
				x[0] += w;
			}
			return Optional.empty();
		}, Style.EMPTY);
		end.run();
		for (Mark m : out) m.at = Math.clamp(m.at / Math.max(1, x[0]), 0f, 1f);
		return out;
	}

	/**
	 * The full name and the head of a teammate, looked up again every second because skins load late. The head comes from, in this order:
	 * the player list under the real name, the row of the player list that starts with the name, the game's own lookup for player heads
	 * by name (the same as for a head item), and else one of Minecraft's default heads.
	 */
	private static void who(Minecraft mc, Mark m, long now) {
		if (m.face != null && now - m.looked < 1000 || mc.getConnection() == null || !m.text.matches("\\w{2,3}")) return;
		m.looked = now;
		String key = m.text.toLowerCase(Locale.ROOT), me = mc.player.getGameProfile().name();
		Pattern word = Pattern.compile("(?<!\\w)(" + Pattern.quote(m.text) + "\\w*)"), row = Pattern.compile("^\\W*(?:\\[[^\\]]*\\]\\W*)*(" + Pattern.quote(m.text) + "\\w*)");
		String real = null, told = null;
		PlayerSkin skin = null, icon = null;
		for (var p : mc.getConnection().getOnlinePlayers()) {
			String n = p.getProfile().name();
			if (n.matches("\\w+") && n.startsWith(m.text) && (!n.equals(me) || GuiMod.pretend)) { real = n; skin = p.getSkin(); continue; }
			if (p.getTabListDisplayName() == null) continue;
			String shown = p.getTabListDisplayName().getString().replaceAll("\u00A7.", "");
			Matcher f = row.matcher(shown);
			if (f.find() && f.group(1).length() >= 3 && !f.group(1).equals(me)) { told = f.group(1); icon = p.getSkin(); }
			else if (told == null && (f = word.matcher(shown)).find() && f.group(1).length() > 3 && !f.group(1).equals(me)) told = f.group(1);
		}
		m.full = real != null ? real : told != null ? told : NAMES.get(key);
		if (m.full != null) NAMES.put(key, m.full);
		if (skin == null && m.full != null && m.full.length() >= 3) {
			PlayerSkin found = mc.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(m.full)).playerSkin();
			if (!plain(found)) skin = found;
		}
		if (skin == null && icon != null && !plain(icon)) skin = icon;
		if (skin != null && !plain(skin)) FACES.put(key, skin.body().texturePath());
		Identifier known = FACES.get(key);
		m.face = known != null ? known : DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8))).body().texturePath();
	}

	/** One of the skins that come with the game: the real one has not loaded yet, or there is none. */
	private static boolean plain(PlayerSkin s) { return s.body().texturePath().getPath().startsWith("textures/entity/player/"); }

	static void name(String first, String full) { NAMES.put(first.toLowerCase(Locale.ROOT), full); }

	/** For the test: whether this teammate has a head of their own. */
	static boolean head(String first) { return FACES.containsKey(first.toLowerCase(Locale.ROOT)); }


	private static final String[] WINDS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"}, LETTERS = {"S", "", "W", "", "N", "", "E", ""};
	/** Half width and height of the line just outside of the ring, and of the middle of the band where the marks sit. */
	private static final double RING_X = 73, RING_Y = 36, BAND_X = 58.5, BAND_Y = 23.5;

	private static long boxAt;
	private static int boxX, boxY;
	/** Where the compass is on the screen right now ({x, y, width, height}), or null while it is not shown. Markers at the edge keep clear of it. */
	static int[] box() { return System.currentTimeMillis() - boxAt < 300 ? new int[]{boxX, boxY, 148, 48} : null; }

	static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		boolean news = now - fed <= 400;
		List<Object[]> spots = mc.player == null || !Side.dungeon ? List.of() : Extras.marks().stream().filter(m -> m.length < 9 || !Boolean.TRUE.equals(m[8])).toList();      // only this room's: the rim would fill up
		if (mc.player == null || !news && !stays(mc) && spots.isEmpty()) return;
		float dt = Math.min(.1f, (now - frame) / 1000f), yaw = wrap(mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
		frame = now;
		// right at the top edge, between the hotbar and the bars; only a very narrow window pushes it below them
		int mid = g.guiWidth() / 2, lo = HudView.HOTBAR_END + 2, hi = g.guiWidth() - 215, y = 1;
		if (mid - 76 < lo || mid + 76 > hi) y = 44;
		int cy = y + 37;
		boxAt = now; boxX = mid - 74; boxY = y;
		Skin.now().dial(g, mid - 74, y);
		// the ring turns with you: a line every 15 degrees, longer ones every 45, and the four directions
		for (int d = (int) Math.ceil((yaw - 88) / 15) * 15; d <= yaw + 88; d += 15) {
			double a = Math.toRadians(d - yaw), sin = Math.sin(a), cos = Math.cos(a);
			int wind = Math.floorMod(Math.round(d / 45f), 8);
			boolean big = Math.floorMod(d, 45) == 0;
			int lx = Integer.MIN_VALUE, ly = 0;
			for (int k = big && LETTERS[wind].isEmpty() ? 9 : 13; k <= 17; k++) {      // from the inside of the band to its edge, every pixel once
				int px = (int) Math.floor(mid + sin * (50 + k)), py = (int) Math.floor(cy - cos * (17 + k * 13 / 17.0));
				if (px != lx || py != ly) g.fill(px, py, px + 1, py + 1, big ? 0xD0FFFFFF : 0x80FFFFFF);
				lx = px; ly = py;
			}
			if (big && !LETTERS[wind].isEmpty() && Math.abs(d - yaw) < 78) {
				int c = LETTERS[wind].equals("N") ? 0xFFFF6B6B : 0xFFFFF2DC;
				g.text(mc.font, LETTERS[wind], (int) Math.round(mid + sin * 56 - 2.5), (int) Math.round(cy - cos * 22 - 3.5), c, true);
			}
		}
		// spots an add-on knows in this room (secrets): small gems on the rim, in the direction they are; the nearest is bigger
		for (int n = spots.size() - 1; n >= 0; n--) {
			Object[] o = spots.get(n);
			double dx = ((Number) o[0]).doubleValue() - mc.player.getX(), dz = ((Number) o[2]).doubleValue() - mc.player.getZ();
			float rel = wrap((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw), at = Math.clamp(rel, -84f, 84f);
			double a = Math.toRadians(at);
			int sx = (int) Math.round(mid + Math.sin(a) * 66), sy = (int) Math.round(cy - Math.cos(a) * 29.5), c = (Integer) o[3], big = n == 0 ? 2 : 1;
			if (Math.abs(rel) > 90) c = c & 0xFFFFFF | 0x80000000;      // behind you
			g.fill(sx - big, sy - big - 1, sx + big + 1, sy + big + 2, 0xE0140E1A);
			g.fill(sx - big - 1, sy - big, sx + big + 2, sy + big + 1, 0xE0140E1A);
			g.fill(sx - big, sy - big, sx + big + 1, sy + big + 1, c);
		}
		// the same degrees as on the F3 screen: 0 south, 90 west, 180 north, -90 east
		int deg = Math.round(yaw);
		if (deg == -180) deg = 180;
		String number = deg + "\u00B0", way = WINDS[Math.floorMod(Math.round(yaw / 45f), 8)];
		int wide = mc.font.width(number) + 4 + mc.font.width(way), left = mid - wide / 2;
		g.text(mc.font, number, left, cy - 11, 0xFFFFFFFF, true);
		g.text(mc.font, way, left + mc.font.width(number) + 4, cy - 11, Skin.now().dark ? Skin.now().soft : 0xFFFFE9B8, true);

		List<Mark> live = new ArrayList<>();
		if (news) for (Mark m : MARKS) if (last.contains(m.text) && m.seen >= newest()) live.add(m);
		MARKS.removeIf(m -> !live.contains(m));
		live.sort((a, b) -> Float.compare(Math.abs(b.at - .5f), Math.abs(a.at - .5f)));      // whoever is straight ahead is on top
		List<int[]> taken = new ArrayList<>();
		for (Mark m : live) {
			who(mc, m, now);
			m.shown += wrap((float) (m.bearing - m.shown)) * (1 - Math.exp(-dt / .09));
			float rel = wrap((float) (m.shown - yaw)), at = Math.clamp(rel, -76f, 76f);
			boolean side = Math.abs(rel) > 90;                  // behind you: waits at the end of the ring
			double a = Math.toRadians(at), sin = Math.sin(a), cos = Math.cos(a);
			int mx = (int) Math.round(mid + sin * BAND_X), my = (int) Math.round(cy - cos * BAND_Y);
			int color = 0xFF000000 | (m.style.getColor() == null ? 0xFFFFFF : m.style.getColor().getValue());
			if (!m.text.matches("\\w{2,3}")) {
				Component c = Component.literal(m.text).withStyle(m.style);
				g.text(mc.font, c, mx - mc.font.width(c) / 2, my - 4, 0xFFFFFFFF, true);
				continue;
			}
			g.fill(mx - 6, my - 6, mx + 6, my + 6, 0xFF140E1A);
			g.fill(mx - 5, my - 5, mx + 5, my + 5, color);
			if (m.face != null) {
				g.blit(RenderPipelines.GUI_TEXTURED, m.face, mx - 4, my - 4, 8, 8, 8, 8, 8, 8, 64, 64);
				g.blit(RenderPipelines.GUI_TEXTURED, m.face, mx - 4, my - 4, 40, 8, 8, 8, 8, 8, 64, 64);
			}
			if (side) g.fill(mx - 5, my - 5, mx + 5, my + 5, 0x70140E1A);
			// the name stands outside of the ring, on the side where the head is
			String name = m.full == null ? m.text : m.full;
			int w = mc.font.width(name), nx, ny = (int) Math.round(cy - cos * RING_Y) - 5;
			nx = (int) Math.round(mid + sin * RING_X) + (at > 0 ? 2 : -w - 2);
			// beside the ring where there is room for it; straight ahead, or when it would run into the hotbar or the bars, under the dial
			if (Math.abs(at) < 40 || y < 40 && (nx < lo || nx + w > hi)) { nx = Math.clamp(mx - w / 2, mid - 74, Math.max(mid - 74, mid + 74 - w)); ny = y + 45; }
			for (int[] t : taken) if (nx < t[1] && nx + w > t[0] && Math.abs(ny - t[2]) < 9) ny = t[2] + 9;
			taken.add(new int[]{nx - 3, nx + w + 3, ny});
			for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(mc.font, name, nx + o[0], ny + o[1], 0xE0140E1A, false);
			g.text(mc.font, name, nx, ny, color, false);
		}
	}

	private static long newest() { long n = 0; for (Mark m : MARKS) n = Math.max(n, m.seen); return n; }
	/** For the automatic tests. */
	static float span() { return span; }
}
