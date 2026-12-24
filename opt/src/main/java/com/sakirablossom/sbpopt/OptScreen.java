package com.sakirablossom.sbpopt;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** /sbpopt: the speed-ups with a button each. Hover a button to read what it does. */
public final class OptScreen extends Page {
	private static final int[] PLAYERS = {10, 20, 30, 50, 0}, PARTICLES = {60, 150, 400, 0};

	public OptScreen() { super("Skyblock Progression Optimizations"); }

	private static int next(int[] steps, int now) { for (int i = 0; i < steps.length; i++) if (steps[i] == now) return steps[(i + 1) % steps.length]; return steps[0]; }

	@Override String[] tabs() { return new String[]{"Speed"}; }
	@Override int tab() { return 0; }
	@Override void pick(int t) { }
	@Override int rows() { return 3; }

	@Override
	void build() {
		Config c = OptMod.config();
		cell(() -> "Players: " + (c.players == 0 ? "All" : "nearest " + c.players), () -> c.players = next(PLAYERS, c.players),
			"In SkyBlock, when more players are around than this, only the nearest ones are drawn. The others are still there. Hypixel's own characters are always drawn, and a dungeon team is never cut. All: no limit.");
		cell(() -> "Particles: " + (c.particles == 0 ? "No limit" : c.particles == 60 ? "Few" : c.particles == 150 ? "Normal" : "Many"), () -> c.particles = next(PARTICLES, c.particles),
			"In SkyBlock, how many new particles may appear in one game tick (a twentieth of a second) before the far ones are left out. Few 60, Normal 150, Many 400. Particles close to you keep coming longest.");
		cell(() -> "Others' fishing lines: " + (c.hideRods ? "Hidden" : "Shown"), () -> c.hideRods = !c.hideRods,
			"In SkyBlock: the fishing lines and bobbers of other players are not drawn. Yours always is. Good at a crowded fishing spot.");
	}

	@Override
	protected void extras(GuiGraphicsExtractor g) {
		String now = Crowd.leftOut() + " players not drawn, " + Sparks.dropped() + " particles left out so far";
		words(g, now, width / 2 - font.width(now) / 2, rowsTop() + 2 * 22 + 6);
	}

	@Override
	public void removed() { OptMod.config().save(); super.removed(); }
}
