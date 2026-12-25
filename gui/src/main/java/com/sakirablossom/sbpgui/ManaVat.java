package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The mana vat: a glass ball in a silver holder that hangs at the end of the health bar and fills with your mana.
 * The design is SakiraBlossom's own. Its holder and glass are redrawn here pixel by pixel from the picture of it (no texture file);
 * the water inside is made here, in the colors and the shading of the design, so it can stand at any height.
 */
public final class ManaVat {
	public static final int W = 38, H = 38;
	/** The middle of the glass. Its inside reaches INSIDE pixels from there, over the rows TOP to BOTTOM. */
	public static final int CX = 22, CY = 19;
	private static final float INSIDE = 12.6f;
	private static final int TOP = 7, BOTTOM = 31;

	/** The holder and the rim of the glass. # line, s shadow, D M L W silver from dark to white, d slate, g G h H the gem. */
	private static final String[] ROWS = {
		"........###...........................",
		"........#DDs..........................",
		".........#Mds.........................",
		"..........#MD.........................",
		"..........#LMs....s###sssss...........",
		"..........#LLs..###MMMMMMMsss.........",
		".........##WL###MMM#######LLLss.......",
		"........##DWM#DM###.......###LLs......",
		".......##DWM#DM#.............#LWs.....",
		"...ssssDMLM#sM#...............##Ws....",
		"..#DMMMMMM#sM#.................##Ws...",
		".#DMssgMM#sD#...................#WWs..",
		".#M#GWsMD#d#.....................#Ws..",
		".#L#ghsM#sd.......................#Ls.",
		".#LM##Md#D#.......................#Ls.",
		"..#Dddd#Dd#.......................#Lss",
		"..#M##d#d#.........................#Ls",
		"..#Ls#d#d#.........................#Ls",
		".#sLMMs#d#.........................#Ls",
		"#sDdd###d#.........................#Ls",
		"#Ddd##.#d#.........................#Ls",
		"#DMM#..#d#.........................#Ls",
		"#dML#..#M#.........................#L#",
		".sDMds.#Md#.......................#L#s",
		".ssDMds.sM#.......................#L#.",
		"..ssDMd##Md.......................#L#.",
		"...#sdLd#sM#.....................#L#..",
		"....##DWd#dL#...................#LL#..",
		"......##LdsdWs.................##L#...",
		".......##LdDdMD...............##L#s...",
		"........#sMd#dM#.............#LL#.....",
		".........#MMD#sD###.......###LL#......",
		".....sss.#dMD###DDD#######DDD##.......",
		"....#dMM##dMD#..###DDDDDDD###.........",
		"....#DsM#sdds#....#########...........",
		"....#D##sddds.........................",
		".....#DDddd...........................",
		"......####s...........................",
	};
	private static final String KEYS = "#sDMLWdgGhH";
	private static final int[] COLORS = {0xFF01040C, 0xFF222038, 0xFF484F5C, 0xFF75777D, 0xFF91B1AE, 0xFFEFF7F8, 0xFF43516A, 0xFF1A5786, 0xFF4184BE, 0xFF3393C0, 0xFFCDE9F0};
	private static final int GEM_FROM = 7;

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

	/** x, y: the top left corner of the 38 by 38 picture. part: how full, from 0 to 1. */
	public static void draw(GuiGraphicsExtractor g, int ox, int oy, Bars.ManaLook look, float part) {
		int[] tint = tinted(look);
		for (int[] r : FRAME) g.fill(ox + r[0], oy + r[1], ox + r[0] + r[2], oy + r[1] + 1, r[3] >= GEM_FROM ? tint[WATER.length + r[3] - GEM_FROM] : COLORS[r[3]]);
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
