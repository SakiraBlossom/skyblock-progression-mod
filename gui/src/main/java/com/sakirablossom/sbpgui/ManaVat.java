package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The mana vat: a glass ball in a metal holder that dangles under the round window of the health bar and fills with your mana.
 * The design is SakiraBlossom's own: glass, water and the parts of the holder (band, thorn, gem plate, curl). At their wish the holder sits
 * 45 degrees further round the glass than in their picture: their own pixels, turned (tools: the vat folder's rotate.py), which is the version
 * they picked. The spike that then points up was bent into a curl at their wish (curl.py): it turns to the left, back over the holder, and is built like the holder's other curl (a thick band with a knob at its end). The vat hangs from it.
 * The water inside is made here, in the colors and the shading of the design, so it can stand at any height.
 */
public final class ManaVat {
	public static final int W = 40, H = 44;
	/** The middle of the glass. Its inside reaches INSIDE pixels from there, over the rows TOP to BOTTOM. */
	public static final int CX = 24, CY = 28;
	private static final float INSIDE = 12.6f;
	private static final int TOP = 16, BOTTOM = 40;
	/** The curl on top of the holder, which the vat hangs from: the middle of its top, counted in pixels from the left of the picture (its row is 0). */
	public static final int HOOK_X = 26;

	/** The holder and the rim of the glass. # line, s shadow, D M L W metal from dark to white, d its darkest tone, g G h H the gem. */
	private static final String[] ROWS = {
		"........................####............",
		".......................#LWLM#...........",
		"......................#LLMMMM#..........",
		"......................#LM###M#..........",
		".....................##M#..#M#..........",
		".....................#LMM#.#M#..........",
		".....................#MDD#.#D#..........",
		"......................###..#D#..........",
		"..............#####........#d#..........",
		".............##MMMM#......#MM#..........",
		".............#L#GddM######LL#...........",
		".............#MggWgMMMDDDWLL#...........",
		"............#Dd#hddMMMLWMWL#............",
		"........####LMddMdMD#M##M###............",
		".......#DDDLMd#ddd#d#ddddDD####.........",
		"......#dDdddMMdd#DDd########LLL##.......",
		"......#dMM###dd#ddd##.......###LL#......",
		"......#DM###.##d##.............#LW#.....",
		"......#Dd#...#d##...............##W#....",
		"......#DM#..#d##.................##W#...",
		"......#DM#.#M##...................#WW#..",
		"......#dd#.#M#.....................#W#..",
		"......#DL##Md.......................#L#.",
		"......#DW#MM#.......................#L#.",
		"......##ddd##.......................#L#.",
		".###...#Ldd#.........................#L#",
		"##dd#.#dLdd#.........................#L#",
		"#DdM#.#dMDd#.........................#L#",
		"###M###Mddd#.........................#L#",
		"#D#dd#dMM#d#.........................#L#",
		"##ddddMMD#d#.........................#L#",
		".##d#ddD####.........................#L#",
		"..##.###..#D#.......................#L#.",
		"..........#D#.......................#L#.",
		"..........#D#.......................#L#.",
		"...........#D#.....................#L#..",
		"...........#DD#...................#LL#..",
		"............#D##.................##L#...",
		".............#D##...............##L#....",
		"..............#DD#.............#LL#.....",
		"...............#DD###.......###LL#......",
		"................##DDD#######DDD##.......",
		"..................###DDDDDDD###.........",
		".....................#######............",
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
			if (y < surface) { g.fill(ox + from, oy + y, ox + to + 1, oy + y + 1, GLASS); continue; }
			int start = from, now = water(from, y, surface, time);
			for (int x = from + 1; x <= to + 1; x++) {
				int next = x <= to ? water(x, y, surface, time) : -1;
				if (next == now) continue;
				g.fill(ox + start, oy + y, ox + x, oy + y + 1, tint[now]);
				start = x; now = next;
			}
		}
		g.fill(ox + CX + 6, oy + CY - 8, ox + CX + 8, oy + CY - 6, 0xFFF3FAFD);         // the light on the glass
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
