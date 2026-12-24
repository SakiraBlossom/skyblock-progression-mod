package com.sakirablossom.sbpopt;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** /sbpopt: the speed-ups with a button each. Hover a button to read what it does. */
public final class OptScreen extends Screen {
	private static final int[] PLAYERS = {10, 20, 30, 50, 0}, PARTICLES = {60, 150, 400, 0};
	private int cells;

	public OptScreen() { super(Component.literal("Skyblock Progression Optimizations")); }

	private static int next(int[] steps, int now) { for (int i = 0; i < steps.length; i++) if (steps[i] == now) return steps[(i + 1) % steps.length]; return steps[0]; }

	@Override
	protected void init() {
		Config c = OptMod.config();
		cells = 0;
		cell(() -> "Players drawn: " + (c.players == 0 ? "All" : "nearest " + c.players), () -> c.players = next(PLAYERS, c.players),
			"In SkyBlock, when more players are around than this, only the nearest ones are drawn. The others are still there. Hypixel's own characters are always drawn, and a dungeon team is never cut. All: no limit.");
		cell(() -> "Particles: " + (c.particles == 0 ? "No limit" : c.particles == 60 ? "Few" : c.particles == 150 ? "Normal" : "Many"), () -> c.particles = next(PARTICLES, c.particles),
			"In SkyBlock, how many new particles may appear in one game tick (a twentieth of a second) before the far ones are left out. Few 60, Normal 150, Many 400. Particles close to you keep coming longest.");
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 50, top() + 24 + 8, 100, 20).build());
	}

	private int top() { return Math.max(34, height / 2 - 40); }

	private void cell(Supplier<String> label, Runnable click, String help) {
		int w = 150, i = cells++, x = width / 2 - w - 2 + i % 2 * (w + 4), y = top() + i / 2 * 24;
		addRenderableWidget(Button.builder(Component.literal(label.get()), b -> { click.run(); b.setMessage(Component.literal(label.get())); })
			.bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal(help))).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.centeredText(font, title, width / 2, top() - 20, 0xFFFFFFFF);
		g.centeredText(font, "Right now: " + Crowd.leftOut() + " players not drawn, " + Sparks.dropped() + " particles left out so far", width / 2, top() + 64, 0xFFB8B8C4);
	}

	@Override
	public void removed() { OptMod.config().save(); super.removed(); }
}
