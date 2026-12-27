package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The hand-drawn themes. Pictures have two pixels per GUI pixel, so all sizes in the files are double. */
public enum Skin {
	/** The one you start with: plain oak. */
	WOOD("Wood", 0xFFF2DC, 0xDCBD95, 0xFFC766, true, 0),
	BLOSSOM("Blossom", 0xFFF1E4, 0xE8B9C8, 0xFF9EC4, true, 0),
	GOLD("Gold", 0xFFF3CF, 0xD8BD7A, 0xFFD15C, true, 0),
	CRYSTAL("Crystal", 0xE9FFFB, 0x9ED6D8, 0x7FF0E4, true, 0),
	STORYBOOK("Storybook", 0x4A2B33, 0x8A5F4D, 0xC8453F, false, 0),
	// Unlocked with your rank on the chart, one per rank.
	MEADOW("Meadow", 0xF4FFE6, 0xBCD9A0, 0xC8F07A, true, 1),
	OCEAN("Ocean", 0xEBF5FF, 0xA3C2EE, 0x7FC4FF, true, 2),
	FROST("Frost", 0xF5FCFF, 0xB5D6EA, 0xC6F1FF, true, 3),
	AMETHYST("Amethyst", 0xF8EFFF, 0xCBABEC, 0xD79CFF, true, 4),
	HONEY("Honey", 0xFFF6DC, 0xE6C27D, 0xFFC93C, true, 5),
	EMBER("Ember", 0xFFF0E6, 0xE0A08A, 0xFF8A4A, true, 6),
	NIGHT("Blossom Night", 0xF3F0FF, 0xB4B2E2, 0xFF9EDB, true, 7),
	DRAGON("Dragon", 0xFFEEF0, 0xD99AA4, 0xFF5A68, true, 8),
	SUPERIOR("Starlight", 0xFFFDF2, 0xE0D6B8, 0xFFE98A, true, 9);

	/** Same order as in icons.png. */
	public enum Icon { STORAGE, ACCESSORY, SACKS, QUIVER, POTION, FISHING, CRAFTING, QUESTS, COLLECTIONS, SKILLS, RECIPES, PETS, WARDROBE, TRAVEL, CALENDAR, TRADES, MENU, COIN, BANK, CHARACTER, CLOSE, VANILLA, CHECK, LOCK, NECKLACE, CLOAK, BELT, GLOVES, SWAP }

	private static final Identifier ICONS = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/icons.png");
	public final String label;
	/** Text colors on this theme's panels. */
	public final int text, soft, accent;
	public final boolean dark;
	/** Rank on the chart that unlocks this theme: 0 = free, 1 = Apprentice ... 9 = Superior. */
	public final int rank;
	private final Identifier tex;

	Skin(String label, int text, int soft, int accent, boolean dark, int rank) {
		this.label = label; this.text = 0xFF000000 | text; this.soft = 0xFF000000 | soft; this.accent = 0xFF000000 | accent; this.dark = dark; this.rank = rank;
		tex = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");
	}

	private static Skin current = WOOD;
	public static Skin now() { return current; }
	public static void use(Skin s) { current = s; }
	public Skin next() { return values()[(ordinal() + 1) % values().length]; }

	/** Draws a part of the theme picture; x and y in GUI pixels, the rest in picture pixels. */
	private void part(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
		if (w > 0 && h > 0) g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w / 2, h / 2, w, h, 256, 256);
	}

	/** Stretches a picture to any size: corners stay, edges and middle repeat. */
	private void nine(GuiGraphicsExtractor g, int x, int y, int w, int h, int u, int v, int sw, int sh, int c) {
		int W = w * 2, H = h * 2, mw = sw - 2 * c, mh = sh - 2 * c;
		for (int py = 0; py < H; ) {
			int sv, dh;
			if (py < c) { sv = v; dh = c; } else if (py >= H - c) { dh = H - py; sv = v + sh - dh; } else { sv = v + c; dh = Math.min(mh, H - c - py); }
			for (int px = 0; px < W; ) {
				int su, dw;
				if (px < c) { su = u; dw = c; } else if (px >= W - c) { dw = W - px; su = u + sw - dw; } else { su = u + c; dw = Math.min(mw, W - c - px); }
				part(g, x + px / 2, y + py / 2, su, sv, dw, dh);
				px += dw;
			}
			py += dh;
		}
	}

	/**
	 * The gems of a panel's frame. They are not part of the frame's picture, which repeats from the left: the game sets them itself, one in the
	 * middle of each side and then pairs every 24 pixels outward, so they always mirror (SakiraBlossom's wish). A side with an odd length gets
	 * the gem that is one pixel longer, so it sits exactly on the middle pixel. They keep clear of the corner pieces.
	 */
	private void gems(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		boolean grown = grown(w, h) && this != DRAGON;
		int clear = !grown || rank == 0 ? 20 : rank == 1 ? 23 : rank < 7 ? 26 : 30, crest = !grown ? 0 : rank == 0 ? 15 : 11 + ARM[rank];
		if (w >= 48) for (int k = 0; ; k++) {
			int long_ = 4 + (w & 1), middle = x + (w - long_) / 2, u = (w & 1) == 0 ? 224 : 234;
			if (middle - k * 24 < x + clear) break;
			for (int side = k == 0 ? 1 : -1; side <= 1; side += 2) {
				part(g, middle + side * k * 24, y + 1, u, 0, long_ * 2, 8);
				if (k * 24 - 2 >= crest) part(g, middle + side * k * 24, y + h - 5, u, 0, long_ * 2, 8);     // not under the crest
			}
		}
		if (h >= 48) for (int k = 0; ; k++) {
			int long_ = 4 + (h & 1), middle = y + (h - long_) / 2, u = (h & 1) == 0 ? 224 : 246;
			if (middle - k * 24 < y + clear) break;
			for (int side = k == 0 ? 1 : -1; side <= 1; side += 2) {
				part(g, x + 1, middle + side * k * 24, u, 0, 8, long_ * 2);
				part(g, x + w - 5, middle + side * k * 24, u, 0, 8, long_ * 2);
			}
		}
	}

	/** The big frame: clean rows of metal, gems, and in the corners and the middle of the bottom the things of the theme. The last theme also sparkles. */
	public void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		plainPanel(g, x, y, w, h);
		if (rank == 9) glints(g, x, y, w, h, accent);
	}

	/**
	 * What grows out of the frame, in grow_(theme).png: four corners (54 x 54, the frame's corner lies 18 in) and the crest (71 x 36, mirrored around its
	 * middle column). The harder a theme is to get, the more there is (SakiraBlossom's wish); the first five have one small thing each.
	 */
	private static final int CORNER = 54, INSET = 18, CREST = 71, CREST_LINE = 14;
	/** Length of the crest's arms by rank, and how far the art of every theme reaches out above or beside a panel, and below it. */
	private static final int[] ARM = {8, 8, 11, 11, 11, 11, 11, 14, 14, 17}, REACH = {5, 5, 3, 5, 4, 7, 8, 7, 8, 8, 10, 9, 19, 10}, FOOT = {5, 5, 4, 5, 4, 7, 8, 8, 10, 11, 4, 9, 19, 12};
	public int reach() { return REACH[ordinal()]; }
	public int foot() { return FOOT[ordinal()]; }
	/** Room above a panel: Dragon and Starlight have a crown on top. */
	public int above() { return this == DRAGON || this == SUPERIOR ? 25 : reach(); }
	/** Small panels, like the cards of the theme page, only get the plain corner pieces. */
	private static boolean grown(int w, int h) { return w >= 120 && h >= 70; }
	private void growth(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (this == DRAGON) { garnish(g, "dragon", x, y, w, h, 2, 2, 2, true, true); return; }      // SakiraBlossom likes the older dragon art better
		if (this == SUPERIOR) garnish(g, "wing", x, y, w, h, -1, 2, -1, false, false);            // and the wings on top of Starlight
		Identifier t = file("grow_" + name().toLowerCase(java.util.Locale.ROOT));
		for (int i = 0; i < 4; i++) sprout(g, t, i % 2 == 0 ? x - INSET : x + w + INSET - CORNER, i < 2 ? y - INSET : y + h + INSET - CORNER, i * CORNER, 0, CORNER, CORNER);
		crest(g, t, x, w, y + h - 3 - CREST_LINE);
	}
	private static void crest(GuiGraphicsExtractor g, Identifier t, int x, int w, int cy) {
		int half = CREST / 2 + 1;
		if (w % 2 != 0) sprout(g, t, x + (w - CREST) / 2, cy, 0, CORNER, CREST, 36);
		else {                                                           // an even width has no middle pixel, so the middle column is drawn twice
			sprout(g, t, x + w / 2 - half, cy, 0, CORNER, half, 36);
			sprout(g, t, x + w / 2, cy, half - 1, CORNER, half, 36);
		}
	}
	// ---- the signs of the pause screen
	private Identifier grow() { return file("grow_" + name().toLowerCase(java.util.Locale.ROOT)); }
	/** A chain, 5 wide; the link pattern repeats every 7. */
	void chain(GuiGraphicsExtractor g, int x, int y, int h) { for (int i = 0; i < h; i += 28) sprout(g, grow(), x, y + i, 80, CORNER, 5, Math.min(28, h - i)); }
	/** The same chain while it sways: at every height it is as far to the side as the wind pushes it there. */
	void chain(GuiGraphicsExtractor g, int x, int y, int h, java.util.function.IntToDoubleFunction side) {
		for (int i = 0; i < h; i += 4) {
			g.pose().pushMatrix();
			g.pose().translate((float) side.applyAsDouble(y + i + 2), 0);
			sprout(g, grow(), x, y + i, 80, CORNER + i % 28, 5, Math.min(4, h - i));
			g.pose().popMatrix();
		}
	}
	/** Metal end of a sign, 4 x 20. */
	void cap(GuiGraphicsExtractor g, int x, int y) { sprout(g, grow(), x, y, 90, CORNER, 4, 20); }
	/** The beam the signs hang from: a long name plate with the theme's corner pieces on its ends. */
	void beam(GuiGraphicsExtractor g, int x, int y, int w) {
		if (this == SUPERIOR) garnish(g, "wing", x, y + 6, w, 60, -1, 2, -1, false, false);
		plate(g, x, y, w);
		if (this == DRAGON) { deco(g, file("deco_dragon"), x - 21, y - 16, 0, 192, 96, 96); deco(g, file("deco_dragon"), x + w - 27, y - 16, 96, 192, 96, 96); return; }
		sprout(g, grow(), x - 22, y - 17, 0, 0, CORNER, 33);
		sprout(g, grow(), x + w - 32, y - 17, CORNER, 0, CORNER, 33);
	}
	/** The crest at the lower edge of the lowest sign. x and w are those of the signs, y is the edge. */
	void pendant(GuiGraphicsExtractor g, int x, int w, int y) {
		if (this == DRAGON) deco(g, file("deco_dragon"), x + w / 2 - 40, y - 6, 320, 360, 160, 48); else crest(g, grow(), x, w, y - 10);
	}

	/** All numbers in GUI pixels. */
	private static void sprout(GuiGraphicsExtractor g, Identifier t, int x, int y, int u, int v, int w, int h) { g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, u * 2, v * 2, w, h, w * 2, h * 2, 512, 256); }

	/**
	 * Art that grows out of a frame. Sizes: -1 = none, 0 = small, 1 = medium, 2 = large; the pictures are in deco_(style).png.
	 */
	static int lift = 0;                                                  // moves the middle piece up, so it doesn't cover text
	static void garnish(GuiGraphicsExtractor g, String style, int x, int y, int w, int h, int corner, int crown, int foot, boolean sides, boolean buds) {
		Identifier t = file("deco_" + style);
		if (buds) for (int s = 0; s < 2; s++) {                          // small pieces between the corners and the middle
			int from = s == 0 ? x + 27 : x + w / 2 + 38, room = w / 2 - 65, n = room / 27;
			for (int i = 0; i < n; i++) { int bx = from + room * (2 * i + 1) / (2 * n) - 14; deco(g, t, bx, y - 11, 384, 80, 56, 32); deco(g, t, bx, y + h - 5, 440, 80, 56, 32); }
		}
		if (sides && h >= 96) {
			int room = h - 56, n = Math.max(1, room / 42);
			for (int i = 0; i < n; i++) { int sy = y + 28 + room * (2 * i + 1) / (2 * n) - 20; deco(g, t, x - 12, sy, 384, 0, 40, 80); deco(g, t, x + w - 8, sy, 424, 0, 40, 80); }
		}
		int wide = w >= 134 ? 2 : w >= 112 ? 1 : w >= 84 ? 0 : -1;
		int a = Math.min(crown, wide), b = Math.min(foot, wide);
		if (a >= 0) deco(g, t, x + w / 2 - 40, y - 25 - lift, a * 160, 288, 160, 72);
		if (b >= 0) deco(g, t, x + w / 2 - 40, y + h - 7, b * 160, 360, 160, 48);
		if (corner >= 0) for (int i = 0; i < 4; i++) deco(g, t, i % 2 == 0 ? x - 19 : x + w - 29, i < 2 ? y - 19 : y + h - 29, i * 96, corner * 96, 96, 96);
	}
	private static void deco(GuiGraphicsExtractor g, Identifier t, int x, int y, int u, int v, int w, int h) { g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, u, v, w / 2, h / 2, w, h, 512, 512); }

	/** Painted landscape of a style: the sky and hills behind a header (30 high), or the front hills along the bottom (20 high). */
	static void land(GuiGraphicsExtractor g, String style, int x, int y, int w, boolean front, int argb) {
		Identifier t = file("deco_" + style);
		int u = Math.floorMod(64 - (w - 26), 256);                       // the moon ends up near the right edge
		for (int px = 0; px < w; ) { int n = Math.min(256 - u, w - px), hh = front ? 40 : 60; g.blit(RenderPipelines.GUI_TEXTURED, t, x + px, y, u * 2, front ? 472 : 410, n, hh / 2, n * 2, hh, 512, 512, argb); px += n; u = 0; }
		if (!front) for (int mx = w - 26 - 256; mx > -14; mx -= 256) {      // the picture repeats every 256: cover the extra moons with sky from the same picture
			int a = Math.max(0, mx - 13), b = Math.min(w, mx + 14);
			if (b > a) g.blit(RenderPipelines.GUI_TEXTURED, t, x + a, y, 2 * (100 + a - (mx - 13)), 410, b - a, 16, (b - a) * 2, 32, 512, 512, argb);
		}
	}

	/** Little lights that run around the edge. */
	static void glints(GuiGraphicsExtractor g, int x, int y, int w, int h, int rgb) {
		long now = System.currentTimeMillis();
		int all = 2 * (w + h);
		for (int i = 0; i < 14; i++) {
			double k = Math.sin((now / 1300.0 + i * 1.7) % Math.PI);
			int p = (int) ((i * 197L + now / 1300 / 3 * 61) % all), d = 4 + i * 5 % 9;
			int px = p < w ? x + p : p < w + h ? x + w + d - 3 : p < 2 * w + h ? x + p - w - h : x - d + 3, py = p < w ? y - d + 3 : p < w + h ? y + p - w : p < 2 * w + h ? y + h + d - 3 : y + p - 2 * w - h;
			int c = (int) (230 * k) << 24 | 0xFFFFFF, s = (int) (150 * k) << 24 | rgb & 0xFFFFFF;
			if (k < .1) continue;
			g.fill(px, py, px + 1, py + 1, c); g.fill(px - 1, py, px, py + 1, s); g.fill(px + 1, py, px + 2, py + 1, s); g.fill(px, py - 1, px + 1, py, s); g.fill(px, py + 1, px + 1, py + 2, s);
		}
	}

	/** The big frame without the moving lights. */
	public void plainPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		nine(g, x, y, w, h, 0, 0, 96, 96, 24);
		gems(g, x, y, w, h);
		if (grown(w, h)) { growth(g, x, y, w, h); return; }
		int o = 1;
		part(g, x - o, y - o, 0, 144, 32, 32); part(g, x + w - 16 + o, y - o, 32, 144, 32, 32);
		part(g, x - o, y + h - 16 + o, 64, 144, 32, 32); part(g, x + w - 16 + o, y + h - 16 + o, 96, 144, 32, 32);
	}

	/** A calm panel with a thin frame, for everything around item slots. */
	public void soft(GuiGraphicsExtractor g, int x, int y, int w, int h) { nine(g, x, y, w, h, 0, 192, 48, 48, 12); }

	/** Ribbon for titles, 16 high. */
	public void plate(GuiGraphicsExtractor g, int x, int y, int w) { nine(g, x, y, w, 16, 192, 48, 64, 32, 20); }
	public void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) { nine(g, x, y, w, h, hover ? 144 : 96, 48, 48, 40, 8); }
	public void slot(GuiGraphicsExtractor g, int x, int y) { part(g, x, y, 96, 0, 36, 36); }
	public void bigSlot(GuiGraphicsExtractor g, int x, int y, boolean selected) { part(g, x, y, selected ? 176 : 132, 0, 44, 44); }
	public void arrow(GuiGraphicsExtractor g, int x, int y) { part(g, x, y, 160, 96, 44, 28); }
	public void divider(GuiGraphicsExtractor g, int x, int y, int w) { int c = 61 * 2; if (w * 2 >= c) part(g, x + w / 2 - 30, y, 0, 180, 122, 8); }

	/** The frame of the slim defense bar: only the top rows and the bottom rows of the bar frame's middle piece, 8 wide each, with room for a strip 4 high between them. */
	void slimFrame(GuiGraphicsExtractor g, int x, int y, int pieces) {
		int u = ordinal() % 2 * 108 + 40, v = ordinal() / 2 * 52;
		for (int i = 0; i < pieces; i++) {
			g.blit(RenderPipelines.GUI_TEXTURED, BAR_FRAMES, x + i * 8, y, u, v + 8, 8, 4, 16, 8, 256, 512);
			g.blit(RenderPipelines.GUI_TEXTURED, BAR_FRAMES, x + i * 8, y + 8, u, v + 36, 8, 4, 16, 8, 256, 512);
		}
	}
	/** Frame around a health or mana bar whose filled part starts 8 to the right and is "full" wide. */
	void barFrame(GuiGraphicsExtractor g, int x, int y, int full) {
		int u = ordinal() % 2 * 108, v = ordinal() / 2 * 52;
		frame(g, x, y, u, v, 20);
		for (int px = 20; px < 6 + full; px += 8) frame(g, x + px, y, u + 40, v, Math.min(8, 6 + full - px));
		// the round window: its picture is an even number of pixels wide, and gets one more in the middle, so that the ring of the mana vat can hang exactly from
		// the middle pixel. The small gem on the frame (dark, light) becomes dark, light, dark there.
		int end = x + 6 + full;
		frame(g, end, y, u + 56, v, 12);
		frame(g, end + 12, y, u + 80, v, 1);
		frame(g, end + 13, y, u + 78, v, 1);
		frame(g, end + 14, y, u + 82, v, 13);
	}
	private static void frame(GuiGraphicsExtractor g, int x, int y, int u, int v, int w) { g.blit(RenderPipelines.GUI_TEXTURED, BAR_FRAMES, x, y, u, v, w, 26, w * 2, 52, 256, 512); }

	private static final Identifier BAR_FRAMES = file("barframes"), ORBS = file("orbs"), ORB_CRACKS = file("orbcracks");
	/** The round window, 20 x 20: the liquid of level "look" (0-5 health, 6-11 mana) flows on into it. at = the place in the liquid where the bar ends, so both always fit together. */
	static void orb(GuiGraphicsExtractor g, int x, int y, int look, int at, boolean empty) {
		int u = Math.floorMod(at, 64) * 40, v = look * 40, color = empty ? 0xFF3A3040 : -1;
		g.blit(RenderPipelines.GUI_TEXTURED, file("orbflow"), x, y, u, v, 10, 20, 20, 40, 2560, 480, color);            // 21 wide: the middle column twice, like the window
		g.blit(RenderPipelines.GUI_TEXTURED, file("orbflow"), x + 10, y, u + 18, v, 11, 20, 22, 40, 2560, 480, color);
	}
	/** The big heart that floats in it, with its cracks. Exactly in the middle of the window: hearts that are an even number of pixels wide move by half a pixel (by whole pixels of the screen, so they stay sharp). */
	static void gem(GuiGraphicsExtractor g, int x, int y, int look, int step) {
		float scale = (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale(), half = look == 3 || look == 4 ? 0 : Math.round(scale / 2) / scale;
		if (half > 0) g.blit(RenderPipelines.GUI_TEXTURED, ORBS, x, y, look % 6 * 40, look / 6 * 40, 20, 20, 40, 40, 256, 160);      // its dark edge covers the light spots of the liquid that would peek out behind the moved one
		g.pose().pushMatrix();
		g.pose().translate(half, 0);
		g.blit(RenderPipelines.GUI_TEXTURED, ORBS, x, y, look % 6 * 40, look / 6 * 40, 20, 20, 40, 40, 256, 160);
		if (step >= 0) g.blit(RenderPipelines.GUI_TEXTURED, ORB_CRACKS, x, y, look * 40, step * 40, 20, 20, 40, 40, 280, 640);
		g.pose().popMatrix();
	}
	/** Cracks over the round window. */
	static void orbCracks(GuiGraphicsExtractor g, int x, int y, int step) {
		if (step < 0) return;
		g.blit(RenderPipelines.GUI_TEXTURED, ORB_CRACKS, x, y, 240, step * 40, 10, 20, 20, 40, 280, 640);
		g.blit(RenderPipelines.GUI_TEXTURED, ORB_CRACKS, x + 10, y, 258, step * 40, 11, 20, 22, 40, 280, 640);
	}

	private static Identifier file(String name) { return Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/" + name + ".png"); }
	private static final Identifier VITALS = file("vitals"), SEALS = file("seals");
	/** Part of the picture with hearts, drops, bar fillings and boss emblems; all sizes in picture pixels, alpha 0 to 1. */
	static void vital(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, float alpha) {
		int al = Math.round(alpha * 255);
		if (w > 0 && h > 0 && al > 3) g.blit(RenderPipelines.GUI_TEXTURED, VITALS, x, y, u, v, w / 2, h / 2, w, h, 512, 512, al << 24 | 0xFFFFFF);
	}
	/** The same picture as a dark shape, for an empty heart or drop. */
	static void shadow(GuiGraphicsExtractor g, int x, int y, int u, int v) { g.blit(RenderPipelines.GUI_TEXTURED, VITALS, x, y, u, v, 16, 16, 32, 32, 512, 512, 0xE0302838); }

	private static final Identifier LIQUIDS = file("liquids"), MINIS = file("minis");
	/** Fills a bar (10 high) with a liquid that flows in whole pixels. Every row repeats after 64, so any start works. */
	static void liquid(GuiGraphicsExtractor g, int x, int y, int w, int row, float shift, float alpha) {
		int al = Math.round(alpha * 255);
		int u = Math.floorMod((int) Math.floor(shift), 64);
		if (w > 0 && al > 3) g.blit(RenderPipelines.GUI_TEXTURED, LIQUIDS, x, y, u * 2, row * 20f, w, 10, w * 2, 20, 1024, 280, al << 24 | 0xFFFFFF);
	}
	/** Fills in whole interface pixels, so everything stays on the grid. */
	static void grid(GuiGraphicsExtractor g, float x0, float x1, int y0, int y1, int argb) {
		int a = Math.round(x0), b = Math.round(x1);
		if (b > a) g.fill(a, y0, b, y1, argb);
	}

	private static final Identifier CRACKS = file("cracks"), HEARTS = file("hearts20");
	/** How broken: -1 = whole, then 16 steps. Cracks grow first, then shard after shard goes dark. */
	static int broken(float k) { return k <= 0 ? -1 : Math.min(15, (int) (k * 16)); }
	/** Cracks over the filled part of a bar. They belong to the glass, so they don't move with the liquid. "right" is the end where the bar is held. */
	static void cracks(GuiGraphicsExtractor g, int left, int right, int y, int step) {
		int w = Math.min(210, right - left);
		if (step >= 0 && w > 0) g.blit(RenderPipelines.GUI_TEXTURED, CRACKS, right - w, y, (210 - w) * 2, step * 20, w, 10, w * 2, 20, 512, 320);
	}
	/** A chain of ten heart sockets, 184 x 21. The sockets get a dark shade of the hearts' color. */
	void sockets(GuiGraphicsExtractor g, int x, int y, int heart) {
		Identifier t = file("hearts_" + name().toLowerCase(java.util.Locale.ROOT));
		g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0, 100, 184, 21, 368, 42, 368, 200, 0xF0000000 | mix(heart, 0x120A16, .74f));
		g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0, 0, 184, 21, 368, 42, 368, 200);
	}
	/** The dungeon compass: a wide half circle with a band for the marks and a dome for the degrees, 148 x 42. Its center is 74, 37. */
	void dial(GuiGraphicsExtractor g, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, file("dial"), x, y, ordinal() % 2 * 296, ordinal() / 2 * 84, 148, 42, 296, 84, 592, 588); }

	/** One heart (level 0-5) or drop (6-11), 22 x 22. size 1 = whole, then smaller and smaller down to 7; every size is its own drawing. beat 0 = calm, 1 = a little brighter, 2 = fills its socket up to the metal. */
	static void heart(GuiGraphicsExtractor g, int x, int y, int look, int size, int beat, float alpha) { g.blit(RenderPipelines.GUI_TEXTURED, HEARTS, x, y, (size - 1 + beat * 7) * 44, look * 44, 22, 22, 44, 44, 924, 528, Math.round(alpha * 255) << 24 | 0xFFFFFF); }
	/** Small versions (9 x 9) of a few icons. False if there is none. */
	public static boolean mini(GuiGraphicsExtractor g, Icon i, int x, int y) {
		int n = switch (i) { case CHECK -> 0; case LOCK -> 1; case MENU -> 2; case CLOSE -> 3; case QUESTS -> 4; case RECIPES -> 5; case TRAVEL -> 6; case CHARACTER -> 7; default -> -1; };
		if (n >= 0) g.blit(RenderPipelines.GUI_TEXTURED, MINIS, x, y, n * 20, 0, 10, 10, 20, 20, 180, 20);
		return n >= 0;
	}
	/** The little flower that marks the step you follow. */
	static void flower(GuiGraphicsExtractor g, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, MINIS, x, y, 160, 0, 10, 10, 20, 20, 180, 20); }
	/** Size for small print: as close to 3/4 as possible while every letter pixel stays even. */
	public static float fine() {
		int s = (int) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
		return s >= 3 ? (float) Math.floor(s * .76) / s : .75f;
	}

	// ---- boss bar: round piece, frame, pointed end, marker, tab
	void bossMedal(GuiGraphicsExtractor g, int x, int y) { part(g, x, y, 48, 196, 56, 52); }
	void bossFrame(GuiGraphicsExtractor g, int x, int y, int w) {
		part(g, x, y, 104, 194, 40, 40);
		for (int px = 20; px < w; px += 16) part(g, x + px, y, 148, 194, Math.min(16, w - px) * 2, 40);
	}
	void bossMarker(GuiGraphicsExtractor g, int x, int y) { part(g, x, y, 184, 198, 14, 32); }
	void bossTab(GuiGraphicsExtractor g, int x, int y, int w) { nine(g, x, y, w, 16, 200, 196, 48, 32, 16); }

	// ---- the quest book: always paper, the cover follows the theme
	public static final int INK = 0xFF4A2B22, INK_SOFT = 0xFF8A6248;
	public int inkAccent() { return 0xFF000000 | mix(accent & 0xFFFFFF, 0x6A1A1E, .62f); }
	/** A branch color that can be read on paper. */
	public static int onPaper(int rgb) { return 0xFF000000 | mix(rgb & 0xFFFFFF, 0x301418, .48f); }
	private void book(GuiGraphicsExtractor g, int x, int y, int w, int h, int u, int v, int sw, int sh, int c) {
		Skin me = this;
		Identifier t = file("book_" + me.name().toLowerCase(java.util.Locale.ROOT));
		int W = w * 2, H = h * 2, mw = sw - 2 * c, mh = sh - 2 * c;
		for (int py = 0; py < H; ) {
			int sv, dh;
			if (py < c) { sv = v; dh = Math.min(c, H); } else if (py >= H - c) { sv = v + sh - c; dh = H - py; } else { sv = v + c; dh = mh > 0 ? Math.min(mh, H - c - py) : H - c - py; }
			for (int px = 0; px < W; ) {
				int su, dw;
				if (px < c) { su = u; dw = c; } else if (px >= W - c) { su = u + sw - c; dw = W - px; } else { su = u + c; dw = Math.min(mw, W - c - px); }
				g.blit(RenderPipelines.GUI_TEXTURED, t, x + px / 2, y + py / 2, su, sv, dw / 2, dh / 2, dw, dh, 256, 256);
				px += dw;
			}
			py += dh;
		}
	}
	/** Open book: cover, then the left page up to "mid" and the right page after it. */
	public void openBook(GuiGraphicsExtractor g, int x, int y, int w, int h, int mid) {
		book(g, x, y, w, h, 0, 0, 96, 96, 32);
		book(g, x + 7, y + 5, mid - x - 7, h - 12, 96, 0, 96, 96, 32);
		book(g, mid, y + 5, x + w - 7 - mid, h - 12, 0, 96, 96, 96, 32);
	}
	public void tab(GuiGraphicsExtractor g, int x, int y, int w, boolean on) { book(g, x, y, w, 20, on ? 172 : 124, 96, 48, 40, 18); }
	public void flag(GuiGraphicsExtractor g, int x, int y, int color) { g.blit(RenderPipelines.GUI_TEXTURED, file("book_" + name().toLowerCase(java.util.Locale.ROOT)), x, y, color * 52, 222, 26, 17, 52, 34, 256, 256); }
	/** Paper strip for a row in a list: 0 = normal, 1 = under the mouse, 2 = chosen. */
	public void strip(GuiGraphicsExtractor g, int x, int y, int w, int h, int state) { book(g, x, y, w, h, state == 1 ? 172 : 124, state == 2 ? 180 : 140, 48, 40, 10); }
	public void banner(GuiGraphicsExtractor g, int x, int y, int w) { book(g, x, y, w, 14, 192, 8, 64, 28, 8); }
	/** Round setting with ornament lines, 64 x 24. */
	public void seal(GuiGraphicsExtractor g, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, SEALS, x, y, ordinal() % 2 * 128, ordinal() / 2 * 48, 64, 24, 128, 48, 256, 336); }

	/** Defense shield, 16 x 16. */
	static void shield(GuiGraphicsExtractor g, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/tips.png"), x, y, 80, 232, 16, 16, 16, 16, 256, 256); }

	static int mix(int a, int b, float k) {
		int r = 0;
		for (int s = 0; s <= 16; s += 8) r |= Math.round(((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
		return r;
	}

	/** Ribbon text: dark on the two light ribbons. */
	public int ribbonText() { return this == FROST || this == SUPERIOR ? 0xFF2B3350 : 0xFFFFFFFF; }

	/** A button picture, 16 x 16. All our own drawings (tools/art/buttons.py). */
	public static void icon(GuiGraphicsExtractor g, Icon i, int x, int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, y, i.ordinal() % 8 * 32, i.ordinal() / 8 * 32, 16, 16, 32, 32, 256, 128);
	}
}
