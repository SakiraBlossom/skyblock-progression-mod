package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** A star with four rounded petals (shape by Sakira). It grows from the center until the next level, with the level inside. */
final class XpStar {
	static final int SIZE = 39;
	private static final int MID = SIZE / 2;
	private static final Identifier TEX = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/star.png");

	private XpStar() {}

	static void draw(GuiGraphicsExtractor g, int ox, int oy, float progress, int level) {
		progress = Math.clamp(progress, 0f, 1f);
		int f = progress >= 1 ? 24 : progress <= 0 ? 0 : Math.clamp(Math.round(progress * 24), 1, 23);      // 25 pictures from empty to full
		g.blit(RenderPipelines.GUI_TEXTURED, TEX, ox, oy, f % 5 * 80, f / 5 * 80, 40, 40, 80, 80, 400, 400);
		Minecraft mc = Minecraft.getInstance();
		String t = Integer.toString(level);
		int tx = ox + MID + 1 - mc.font.width(t) / 2, ty = oy + MID - 3;
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(mc.font, t, tx + dx, ty + dy, 0xFF10282D, false);
		g.text(mc.font, t, tx, ty, 0xFFFFFFFF, false);
	}
}
