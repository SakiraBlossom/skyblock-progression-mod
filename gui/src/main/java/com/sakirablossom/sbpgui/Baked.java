package com.sakirablossom.sbpgui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * A small picture made of colored dots, painted once and then only stamped onto the screen. The game keeps a list of everything that is drawn and
 * compares each new piece with it, so a picture of three hundred dots costs three hundred times as much as one stamp.
 */
final class Baked {
	private static int count;
	private static final Map<Object, Baked> ALL = new HashMap<>();
	/** The picture with this name (anything with an equals), or a new one that has to be painted: then empty() is true. */
	static Baked of(Object key, int w, int h) { return ALL.computeIfAbsent(key, k -> new Baked(w, h)); }

	final int w, h;
	private final int[] dots;
	private final Identifier id = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "baked/" + count++);
	private DynamicTexture there;
	private boolean painted, dirty;

	Baked(int w, int h) { this.w = w; this.h = h; dots = new int[w * h]; }

	boolean empty() { return !painted; }
	/** Everything away, to paint it anew. */
	void clear() { java.util.Arrays.fill(dots, 0); dirty = painted = true; }

	/** Like the game's own fill: from the first corner up to, but without, the second one. A see-through color lies on top of what is there. */
	void fill(int x0, int y0, int x1, int y1, int color) {
		dirty = painted = true;
		int a = color >>> 24;
		for (int y = Math.max(0, y0); y < Math.min(h, y1); y++) for (int x = Math.max(0, x0); x < Math.min(w, x1); x++) {
			int at = x + y * w, under = dots[at], b = under >>> 24;
			if (a == 255 || b == 0) { dots[at] = color; continue; }
			float over = a / 255f, rest = b / 255f * (1 - over), all = over + rest;
			int r = Math.round(((color >> 16 & 255) * over + (under >> 16 & 255) * rest) / all), g = Math.round(((color >> 8 & 255) * over + (under >> 8 & 255) * rest) / all), l = Math.round(((color & 255) * over + (under & 255) * rest) / all);
			dots[at] = Math.round(all * 255) << 24 | r << 16 | g << 8 | l;
		}
	}

	void draw(GuiGraphicsExtractor g, int x, int y) { draw(g, x, y, h); }
	/** Only its upper rows. */
	void draw(GuiGraphicsExtractor g, int x, int y, int rows) {
		if (there == null) { there = new DynamicTexture(() -> "Skyblock Progression " + id.getPath(), w, h, true); Minecraft.getInstance().getTextureManager().register(id, there); dirty = true; }
		if (dirty) {
			NativeImage px = there.getPixels();
			if (px == null) return;
			for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) px.setPixel(i, j, dots[i + j * w]);
			there.upload();
			dirty = false;
		}
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, rows, w, h);
	}
}
