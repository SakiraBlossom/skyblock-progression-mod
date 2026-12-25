package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The mana vat: a round glass of water that hangs under the health bar and shows the mana by how high the water stands.
 * The idea is SakiraBlossom's own (their picture of a vat with a holder and a gem). The holder was rebuilt from scratch at their wish, and they
 * picked the parts they liked from three: a ring to hang from, a small collar with the gem, a rim of metal round the glass with a stud at each side, and a pointed drop below. It is drawn with a small
 * kit (tools: the vat folder's kit.py and designs.py) by the rules of pixel art help sheets for gold and glass: one light from the upper left,
 * on a ring the light sits on the outer edge toward the light and on the inner edge on the far side, with the dark right next to it.
 * The vat is an odd number of pixels wide (its tip below is one pixel), the bar's round window an even number, so it hangs half a pixel beside the exact middle.
 * The water inside is made here, in the colors and the shading of the first design, so it can stand at any height.
 */
public final class ManaVat {
	public static final int W = 35, H = 49;
	/** The middle pixel of the glass. Its inside reaches INSIDE pixels from there, over the rows TOP to BOTTOM. */
	public static final int CX = 17, CY = 27;
	private static final float INSIDE = 12.6f;
	private static final int TOP = CY - 12, BOTTOM = CY + 12;

	/** The holder and the rim of the glass. # line, D M L W metal from dark to white, d its darkest tone, g G h H the gem. */
	private static final String[] ROWS = {
		"................###................",
		"...............#LLM#...............",
		"..............#WDDDM#..............",
		".............#LD###LM#.............",
		".............#LD#.#LD#.............",
		".............#MD###Ld#.............",
		"..............#MLLLd#..............",
		"...............#MDd#...............",
		"...............#####...............",
		".............###MDd###.............",
		"............#LW#####LM#............",
		"............#LM#gGh#MD#............",
		"...........#LMMM###MMMM#...........",
		".........###MDDDDDDDDDd###.........",
		"........#WWD###########DMM#........",
		".......#WDD###.......###MMM#.......",
		"......#WDD#.............#MMM#......",
		".....#WD##...............##MM#.....",
		"....#WD##.................##MM#....",
		"...#WDD#...................#MMM#...",
		"...#WD#.....................#MM#...",
		"..#WD#.......................#MD#..",
		"..#WD#.......................#LD#..",
		"..#LD#.......................#LD#..",
		".#LD#.........................#LD#.",
		".##D#.........................#L##.",
		"#LM##.........................##LM#",
		"#WMM#.........................#MWD#",
		"#Md##.........................##Md#",
		".##D#.........................#L##.",
		".#LD#.........................#LD#.",
		"..#LD#.......................#LD#..",
		"..#LD#.......................#Ld#..",
		"..#LD#.......................#Ld#..",
		"...#MM#.....................#Wd#...",
		"...#MMM#...................#WWd#...",
		"....#MM##.................##Wd#....",
		".....#MM##...............##Wd#.....",
		"......#MMM#.............#WWd#......",
		".......#MMM###.......###WWd#.......",
		"........#MMMLL#######LLLdd#........",
		".........##DDD#######Ddd##.........",
		"...........###LWLLLLM###...........",
		".............#MD###Dd#.............",
		"..............##LLM##..............",
		"...............#MMd#...............",
		"................#M#................",
		"................#M#................",
		".................#.................",
	};
	private static final String KEYS = "#sDMLWdgGhH";
	/** The design's own colors: silver. In the game the holder takes the metal of your theme instead, so it matches the frame of the bar it hangs from. */
	private static final int[] COLORS = {0xFF01040C, 0xFF222038, 0xFF484F5C, 0xFF75777D, 0xFF91B1AE, 0xFFEFF7F8, 0xFF43516A, 0xFF1A5786, 0xFF4184BE, 0xFF3393C0, 0xFFCDE9F0};
	private static final int GEM_FROM = 7;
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
	/** The holder's colors in the metal of a theme: # line, s shadow (the line, see-through), D, M, L, W, d. */
	private static final int[][] HOLDER = new int[METAL.length][];
	private static int[] holder(Skin skin) {
		int at = Math.min(skin.ordinal(), METAL.length - 1);
		int[] h = HOLDER[at];
		if (h != null) return h;
		int[] m = METAL[at];
		return HOLDER[at] = new int[]{0xFF000000 | m[0], 0x99000000 | m[0], 0xFF000000 | m[2], 0xFF000000 | m[3], 0xFF000000 | m[4], 0xFF000000 | m[5], 0xFF000000 | m[1]};
	}

	/** The water: sea green, lighter sea green (air rising), deep blue, royal blue, bright blue, the line on top, the shine on that line. */
	private static final int[] WATER = {0xFF027385, 0xFF1C8084, 0xFF0B3497, 0xFF0A46E8, 0xFF1096FE, 0xFF1795D1, 0xFFC5E7EE};
	private static final int GREEN = 0, AIR = 1, DEEP = 2, ROYAL = 3, BRIGHT = 4, LINE = 5, SHINE = 6;
	/** The empty part of the glass: dark, and a little of the world shows through. */
	private static final int GLASS = 0xE6161C30;
	/** The far side of the empty glass, where a little light comes back through it; and the small second light under the big one (glass help sheets). */
	private static final int GLASS_FAR = 0xE628365C, SECOND_LIGHT = 0xFF96AACD;
	private static final float[][] BUBBLES = {{7, 2f}, {1, 1.5f}, {11, 1.5f}};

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
	}

	private ManaVat() {}

	/** For the tests: how many rows of water the last vat had (0 to 25), or -1 when none was drawn. */
	public static int testFilled = -1;

	/** x, y: the top left corner of the picture (W by H). part: how full, from 0 to 1. */
	public static void draw(GuiGraphicsExtractor g, int ox, int oy, Bars.ManaLook look, float part) {
		int[] tint = tinted(look), metal = holder(Skin.now());
		for (int[] r : FRAME) g.fill(ox + r[0], oy + r[1], ox + r[0] + r[2], oy + r[1] + 1, r[3] >= GEM_FROM ? tint[WATER.length + r[3] - GEM_FROM] : metal[r[3]]);
		int rows = BOTTOM - TOP + 1, filled = part <= 0 ? 0 : Math.max(1, Math.round(rows * Math.min(1f, part))), surface = BOTTOM - filled + 1;
		testFilled = filled;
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
		// the light on the glass sits at the upper left, where the light comes from; a small second one under it, as long as the water is below
		g.fill(ox + CX - 7, oy + CY - 8, ox + CX - 5, oy + CY - 6, 0xFFF3FAFD);
		if (CY - 5 < surface) g.fill(ox + CX - 4, oy + CY - 5, ox + CX - 3, oy + CY - 4, SECOND_LIGHT);
	}

	/** The color of the empty glass at a pixel: dark, and a paler edge on the side away from the light. */
	private static int glass(int x, int y) {
		float dx = x - CX, dy = y - CY, far = (float) Math.sqrt(dx * dx + dy * dy);
		return far > INSIDE - 1.4f && dx + dy > .877f * far ? GLASS_FAR : GLASS;
	}

	/**
	 * Which water color a pixel has. As in the design: sea green, with a band of deep blue along the glass at the left and the bottom,
	 * widest and brightest at the lower left, a bright line on top, and small rings of air that rise slowly.
	 */
	private static int water(int x, int y, int surface, float time) {
		if (y == surface) return x - CX == 8 || x - CX == 9 ? SHINE : LINE;
		float dx = x - CX, dy = y - CY, far = (float) Math.sqrt(dx * dx + dy * dy);
		if (far == 0) far = 1;
		float low = Math.max(0f, (-dx * .75f + dy * .65f) / far), edge = INSIDE - far, band = .6f + 5.2f * low;
		int c;
		if (edge > band + 1.1f) c = GREEN;
		else if (edge > band) c = (x + y) % 2 == 0 ? GREEN : DEEP;
		else {
			c = DEEP;
			if (low > .55f && (x * 3 + y * 5) % 7 < 3) c = ROYAL;
			if (low > .8f && edge < band - 1.5f && (x + y) % 2 == 0) c = ROYAL;
			if (low > .9f && edge < 1.6f && (x + 2 * y) % 4 == 0) c = BRIGHT;
		}
		if (c == GREEN && y > surface + 1) for (int i = 0; i < BUBBLES.length; i++) {
			float by = BOTTOM - 2 - (time * .2f + i * 9) % 22, bx = CX + BUBBLES[i][0];
			float ring = (float) Math.sqrt((x - bx) * (x - bx) + (y - by) * (y - by));
			if (Math.abs(ring - BUBBLES[i][1]) < .55f) return AIR;
		}
		return c;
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
