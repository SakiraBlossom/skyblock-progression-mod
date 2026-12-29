package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The mana vat: a round glass of water that hangs under the health bar or the hearts and shows the mana by how high the water stands.
 * The idea is SakiraBlossom's own (their picture of a vat with a holder and a gem). The holder was rebuilt from scratch at their wish, and they
 * picked the parts they liked from three: a ring to hang from, a small collar with the gem, a rim of metal round the glass with a stud at each side, and a pointed drop below. It is drawn with a small
 * kit (tools: the vat folder's kit.py and designs.py) by the rules of pixel art help sheets for gold and glass: one light from the upper left,
 * on a ring the light sits on the outer edge toward the light and on the inner edge on the far side, with the dark right next to it.
 * The vat is an odd number of pixels wide (its tip below is one pixel), and so is the bar's round window, so one hangs exactly under the middle of the other.
 * Light and color of every part were then worked over by the same sheets and by potion sheets (shapes unchanged): the studs are lit as balls, collar and neck as
 * gold tubes, the drop as a cone; the dark line is softer along lit metal. The water's color shows on the metal only where the water lies right next to it.
 * The water inside is made here, in the colors of the first design, so it can stand at any height.
 */
public final class ManaVat {
	public static final int W = 35, H = 49;
	/** The middle pixel of the glass. Its inside reaches INSIDE pixels from there, over the rows TOP to BOTTOM. */
	public static final int CX = 17, CY = 27;
	private static final float INSIDE = 12.6f;
	private static final int TOP = CY - 12, BOTTOM = CY + 12;

	/** The holder and the rim of the glass. # line, o the softer line along lit metal, n the line between rim and glass (it has the color of the glass),
	 * D M L W metal from dark to white, d its darkest tone, g G h H the gem. (B is not used any more: the water's color only shows on the rim right next to the water.) */
	private static final String[] ROWS = {
		"................ooo................",
		"...............oWLL#...............",
		"..............oWWLLM#..............",
		".............oWW###DD#.............",
		".............oLL#.#DD#.............",
		".............oLL###dD#.............",
		"..............#MDDdd#..............",
		"...............#DDD#...............",
		"...............#####...............",
		".............oo#DDd###.............",
		"............oWW#####MM#............",
		"............oLW#Ggg#DD#............",
		"...........oLLWW###DDDM#...........",
		".........oo#DMLLMDDdddd###.........",
		"........oLLd###########DMM#........",
		".......oWddnnn.......nnnMMM#.......",
		"......oWddn.............nMMM#......",
		".....oWdnn...............nnMM#.....",
		"....oWdnn.................nnMM#....",
		"...oLddn...................nMMD#...",
		"...oLdn.....................nMD#...",
		"..oLdn.......................nMD#..",
		"..oLdn.......................nLD#..",
		"..oLdn.......................nLD#..",
		".oLdn.........................nLD#.",
		".##dn.........................nL##.",
		"oWL#n.........................n#WL#",
		"oLMd#.........................oLLM#",
		"#MD#n.........................n#MD#",
		".##Dn.........................nL##.",
		".oLDn.........................nLd#.",
		"..oLDn.......................nLd#..",
		"..oLDn.......................nLd#..",
		"..#MDn.......................nLd#..",
		"...#MMn.....................nLd#...",
		"...#MMMn...................nWLd#...",
		"....#MMnn.................nnWd#....",
		".....#MMnn...............nnWd#.....",
		"......#MMMn.............nWWd#......",
		".......#MMMnnn.......nnnLLd#.......",
		"........#DDMLLnnnnnnnLLLdd#........",
		".........##DDD#######ddd##.........",
		"...........###LWWLMMM###...........",
		".............#DM###dd#.............",
		"..............##LMD##..............",
		"...............oLMD#...............",
		"................#D#................",
		"................#d#................",
		".................#.................",
	};
	private static final String KEYS = "#sDMLWdBongGhH";
	/** The design's own colors: silver. In the game the holder takes the metal of your theme instead, so it matches the frame of the bar it hangs from. */
	private static final int[] COLORS = {0xFF01040C, 0xFF222038, 0xFF484F5C, 0xFF75777D, 0xFF91B1AE, 0xFFEFF7F8, 0xFF43516A, 0xFF336FA0, 0xFF16182A, 0xFF0A1024, 0xFF1A5786, 0xFF4184BE, 0xFF3393C0, 0xFFCDE9F0};
	private static final int GEM_FROM = 10, BACK = 7;
	/** For every theme (in the order of Skin) the colors of its bar frame: line, the two dark tones of the metal, then mid, light and shine. From the same list the frames are painted with. */
	private static final int[][] METAL = {
		{0x261418, 0x553230, 0x895A3C, 0xCB9152, 0xEEB56E, 0xFDE7B6},   // wood,
		{0x2E1822, 0x5F3D31, 0x996F3F, 0xE6B25A, 0xFFD173, 0xFFEFB8},   // blossom,
		{0x261416, 0x63432B, 0xA17934, 0xF2C14A, 0xFFDF63, 0xFFF3B3},   // gold,
		{0x102032, 0x50516A, 0x8594A2, 0xCFEEF0, 0xE2FFFF, 0xEEFFFF},   // crystal,
		{0x2E1426, 0x603D2B, 0x9B6E35, 0xE8B04A, 0xFFD064, 0xFFEFB3},   // storybook,
		{0x1C1D1D, 0x54382C, 0x876636, 0xC9A24A, 0xECC566, 0xFDEBB4},   // meadow,
		{0x101436, 0x5C423D, 0x967854, 0xE2C07A, 0xFFDC8F, 0xFFF3C0},   // ocean,
		{0x1E2842, 0x55506C, 0x8D92A6, 0xDCECF6, 0xEDFFFF, 0xF2FFFF},   // frost,
		{0x200D36, 0x503769, 0x82669F, 0xC8A8E8, 0xDFC5FF, 0xEDF3FF},   // amethyst,
		{0x2E1812, 0x68492A, 0xAA8433, 0xFFD24A, 0xFFEE61, 0xFFF8B3},   // honey,
		{0x230A14, 0x3C2A42, 0x5D4C5A, 0x8A7A7C, 0xB2A199, 0xECE0C2},   // ember,
		{0x140E28, 0x4D436A, 0x7F7BA2, 0xC4C8EE, 0xDEE0FA, 0xFAF4DF},   // night,
		{0x1E0616, 0x5A3828, 0x91652F, 0xD8A040, 0xFAC25C, 0xFFEBB1},   // dragon,
		{0x302426, 0x62432B, 0xA07934, 0xF0C04A, 0xFFDE63, 0xFFF3B3},   // superior
	};
	/** The holder's colors in the metal of a theme: # line, s shadow (the line, see-through), D, M, L, W, d, then B (set anew for every vat from the water's color), o and n. */
	private static final int[][] HOLDER = new int[METAL.length][];
	/** A theme's metal for other small pieces of the bars: 0 the dark line, 2 dark, 3 middle, 4 light, 5 shine, 6 darkest. */
	static int[] metal(Skin skin) { return holder(skin); }
	/** Another small piece in the metal and the letters of the holder, such as a bead of its chains. */
	static void piece(GuiGraphicsExtractor g, String[] rows, int x, int y) {
		int[] metal = holder(Skin.now());
		Baked b = Baked.of(java.util.List.of(rows, Skin.now()), rows[0].length(), rows.length);
		if (b.empty()) for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++)
			if (rows[j].charAt(i) != '.') b.fill(i, j, i + 1, j + 1, metal[KEYS.indexOf(rows[j].charAt(i))]);
		b.draw(g, x, y);
	}
	private static int[] holder(Skin skin) {
		int at = Math.min(skin.ordinal(), METAL.length - 1);
		int[] h = HOLDER[at];
		if (h != null) return h;
		int[] m = METAL[at];
		return HOLDER[at] = new int[]{0xFF000000 | m[0], 0x99000000 | m[0], 0xFF000000 | m[2], 0xFF000000 | m[3], 0xFF000000 | m[4], 0xFF000000 | m[5], 0xFF000000 | m[1], 0xFF000000 | m[2], mix(0xFF000000 | m[0], 0xFF000000 | m[1], .65f), 0xFF0A1024};
	}

	/** The water, one family of color as on the potion and bottle sheets: the sea green of the body, air rising, deep, deepest (toward indigo), the thin light on the far edge,
	 * the light line of the surface, the glint on that line, the first step down from the body, and the lighter rows right under the surface. */
	private static final int[] WATER = {0xFF027385, 0xFF3CB4B4, 0xFF0A3C78, 0xFF102864, 0xFF288CC8, 0xFF60D0D8, 0xFFD6F4F6, 0xFF045880, 0xFF1EA0A4};
	private static final int GREEN = 0, AIR = 1, DEEP = 2, ROYAL = 3, BRIGHT = 4, LINE = 5, SHINE = 6, MID = 7, LIGHT = 8;
	/** The empty part of the glass: dark, and a little of the world shows through. */
	private static final int GLASS = 0xE6101A2C;
	/** The far side of the empty glass, where a little light comes back through it; and the small second light under the big one (glass help sheets). */
	private static final int GLASS_FAR = 0xE6243E5C;
	/** The wall of the glass on the side of the light. */
	private static final int GLASS_EDGE = 0xE61E3450;
	/** The white light on the glass: a curved streak along the lit side, as on the help sheets, and a small dot further round. x, y, color; made once. */
	private static final int[][] STREAK;
	/** The inner row of the rim, which lies right next to the water: x, y, which metal tone, and the water pixel beside it. Made once. */
	private static final int[][] INNER;
	private static final float[][] BUBBLES = {{-6, 2f}, {1, 1.5f}, {5, 1.5f}};

	/** The holder as runs of one color: x, y, length, which color. Made once. */
	private static final int[][] FRAME;
	/** The colors of the water and of the gem for each mana look; the first look has the colors of the design itself. */
	private static final int[][] TINTED = new int[Bars.ManaLook.values().length][];
	static {
		java.util.List<int[]> runs = new java.util.ArrayList<>();
		for (int y = 0; y < H; y++) for (int x = 0; x < W; ) {
			char k = ROWS[y].charAt(x);
			int end = x + 1;
			while (end < W && ROWS[y].charAt(end) == k) end++;
			if (k != '.') runs.add(new int[]{x, y, end - x, KEYS.indexOf(k)});
			x = end;
		}
		FRAME = runs.toArray(new int[0][]);
		java.util.List<int[]> light = new java.util.ArrayList<>();
		for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
			float dx = x - CX, dy = y - CY, far = (float) Math.sqrt(dx * dx + dy * dy), lit = far == 0 ? 0 : (-dx - dy) / far / 1.414f;
			if (far <= INSIDE - 3.1f || far > INSIDE - 2.2f || ROWS[y].charAt(x) != '.') continue;
			if (lit > .93f) light.add(new int[]{x, y, 0xFFF3FAFD});
			else if (lit > .87f) light.add(new int[]{x, y, 0xFF96B4D6});
		}
		light.add(new int[]{CX - 2, CY - 10, 0xFFD6ECF6});
		STREAK = light.toArray(new int[0][]);
		java.util.List<int[]> inner = new java.util.ArrayList<>();
		for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
			float dx = x - CX, dy = y - CY, far = (float) Math.sqrt(dx * dx + dy * dy);
			int key = KEYS.indexOf(ROWS[y].charAt(x));
			if (far > INSIDE + 1 && far <= INSIDE + 1.88f && key >= 2 && key <= 6) inner.add(new int[]{x, y, key, Math.round(x - 2 * dx / far), Math.round(y - 2 * dy / far)});
		}
		INNER = inner.toArray(new int[0][]);
	}

	private ManaVat() {}

	/** For the tests: how many rows of water the last vat had (0 to 25), or -1 when none was drawn. */
	public static int testFilled = -1;

	/** The vats that are on the screen (your own, and the ones of the settings page), each painted again only when something in it has moved: the air rises less than a pixel in a second. */
	private static final java.util.Map<Integer, Baked> VATS = new java.util.HashMap<>();
	private static final java.util.Map<Integer, Long> PAINTED = new java.util.HashMap<>();

	/** x, y: the top left corner of the picture (W by H). part: how full, from 0 to 1. */
	public static void draw(GuiGraphicsExtractor g, int ox, int oy, Bars.ManaLook look, float part) {
		int rows = BOTTOM - TOP + 1, filled = part <= 0 ? 0 : Math.max(1, Math.round(rows * Math.min(1f, part)));
		testFilled = filled;
		int which = (Skin.now().ordinal() * 16 + look.ordinal()) * 32 + filled;
		if (VATS.size() > 40 && !VATS.containsKey(which)) which = which % 7 - 100;                      // never more than a handful of pictures
		long tenth = System.currentTimeMillis() / 100 * 8192 + (Skin.now().ordinal() * 16 + look.ordinal()) * 32 + filled;
		Baked b = VATS.computeIfAbsent(which, k -> new Baked(W, H));
		if (b.empty() || !Long.valueOf(tenth).equals(PAINTED.put(which, tenth))) { b.clear(); paint(b, look, rows, filled); }
		b.draw(g, ox, oy);
	}
	private static void paint(Baked g, Bars.ManaLook look, int rows, int filled) {
		final int ox = 0, oy = 0;
		int surface = BOTTOM - filled + 1;
		int[] tint = tinted(look), metal = holder(Skin.now());
		for (int[] r : FRAME) g.fill(ox + r[0], oy + r[1], ox + r[0] + r[2], oy + r[1] + 1, r[3] >= GEM_FROM ? tint[WATER.length + r[3] - GEM_FROM] : metal[r[3]]);
		float time = System.currentTimeMillis() % 3_600_000 / 250f;
		for (int y = TOP; y <= BOTTOM; y++) {
			int half = (int) Math.floor(Math.sqrt(INSIDE * INSIDE - (y - CY) * (y - CY))), from = CX - half, to = CX + half;
			boolean water = y >= surface;
			int start = from, now = water ? water(from, y, surface, time) : glass(from, y);
			for (int x = from + 1; x <= to + 1; x++) {
				int next = x > to ? Integer.MIN_VALUE : water ? water(x, y, surface, time) : glass(x, y);
				if (next == now) continue;
				g.fill(ox + start, oy + y, ox + x, oy + y + 1, water ? tint[now] : now);
				start = x; now = next;
			}
		}
		// the water's color shows on the metal right next to it: on the inner row of the rim, and only as high as the water stands (SakiraBlossom's rule)
		if (filled > 0) for (int[] p : INNER) if (p[1] >= surface) g.fill(ox + p[0], oy + p[1], ox + p[0] + 1, oy + p[1] + 1, mix(metal[p[2]], tint[water(p[3], Math.max(surface, p[4]), surface, time)], .4f));
		// the light on the glass sits at the upper left, where the light comes from
		for (int[] p : STREAK) g.fill(ox + p[0], oy + p[1], ox + p[0] + 1, oy + p[1] + 1, p[2]);
	}

	/** The color of the empty glass at a pixel: dark, with its wall a little lighter on the lit side and paler on the far side. */
	private static int glass(int x, int y) {
		float dx = x - CX, dy = y - CY, far = (float) Math.sqrt(dx * dx + dy * dy);
		if (far == 0 || far <= INSIDE - 1.3f) return GLASS;
		float lit = (-dx - dy) / far / 1.414f;
		return lit < -.55f ? GLASS_FAR : lit > .35f ? GLASS_EDGE : GLASS;
	}

	/**
	 * Which water color a pixel has. Colored the way the potion and bottle help sheets color a liquid in a round glass: one family of color,
	 * lightest at the surface and right under it, deeper and bluer toward the bottom and the far side in bands that follow the glass,
	 * and on the very edge there a thin light that comes back through the glass. Small rings of air rise slowly.
	 */
	private static int water(int x, int y, int surface, float time) {
		int k = y - surface;
		if (k == 0) return x - CX == -6 || x - CX == -5 ? SHINE : LINE;
		float dx = x - CX, dy = y - CY, far = (float) Math.sqrt(dx * dx + dy * dy);
		if (far == 0) far = 1;
		float edge = INSIDE - far, low = Math.max(0f, (dx * .6f + dy * .8f) / far), e = edge / (1 + .9f * low);
		int c = GREEN;
		if (low > .15f) {
			if (e < 1f) c = edge < 1.05f && low > .8f ? BRIGHT : ROYAL;
			else if (e < 2.2f) c = DEEP;
			else if (e < 3.6f) c = MID;
		}
		if (k <= 2 && (c == GREEN || c == MID)) c = LIGHT;
		if ((c == GREEN || c == LIGHT || c == MID) && k > 1) for (int i = 0; i < BUBBLES.length; i++) {
			float by = BOTTOM - 2 - (time * .2f + i * 9) % 22, bx = CX + BUBBLES[i][0];
			float ring = (float) Math.sqrt((x - bx) * (x - bx) + (y - by) * (y - by));
			if (Math.abs(ring - BUBBLES[i][1]) < .55f) return AIR;
		}
		return c;
	}

	private static int mix(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	/** The water and gem colors turned to the color of a mana look (more maximum mana gives another look). */
	private static int[] tinted(Bars.ManaLook look) {
		int[] t = TINTED[look.ordinal()];
		if (t != null) return t;
		t = new int[WATER.length + KEYS.length() - GEM_FROM];
		float[] mine = hsv(look.color), first = hsv(Bars.ManaLook.DROP.color);
		float turn = mine[0] - first[0], rich = Math.clamp(mine[1] / first[1], .55f, 1.25f), light = Math.clamp(mine[2] / first[2], .9f, 1.12f);
		for (int i = 0; i < t.length; i++) {
			int c = i < WATER.length ? WATER[i] : COLORS[GEM_FROM + i - WATER.length];
			if (look == Bars.ManaLook.DROP) { t[i] = c; continue; }
			float[] h = hsv(c);
			t[i] = 0xFF000000 | rgb((h[0] + turn + 1f) % 1f, Math.min(1f, h[1] * rich), Math.min(1f, h[2] * light));
		}
		return TINTED[look.ordinal()] = t;
	}

	private static float[] hsv(int c) {
		float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f, max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min, h;
		if (d == 0) h = 0;
		else if (max == r) h = ((g - b) / d + 6) % 6;
		else if (max == g) h = (b - r) / d + 2;
		else h = (r - g) / d + 4;
		return new float[]{h / 6f, max == 0 ? 0 : d / max, max};
	}

	private static int rgb(float h, float s, float v) {
		float k = h * 6f;
		int i = (int) Math.floor(k) % 6;
		float f = k - (float) Math.floor(k), p = v * (1 - s), q = v * (1 - f * s), u = v * (1 - (1 - f) * s), r, g, b;
		switch (i) {
			case 0 -> { r = v; g = u; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = u; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = u; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
	}
}
