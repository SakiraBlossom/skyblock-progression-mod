package com.sakirablossom.sbpqol;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** /sbpqol: every part of the mod with a button to switch it. Hover a button to read what it does. */
public final class QolScreen extends Screen {
	private static final double[] TIMES = {2, 3, 4, 6, 8, 10};
	private int cells;

	public QolScreen() { super(Component.literal("Skyblock Progression QOL")); }

	@Override
	protected void init() {
		Config c = QolMod.config();
		cells = 0;
		cell(() -> "Zoom: " + (c.zoom ? "On" : "Off"), () -> c.zoom = !c.zoom, "Hold the zoom key (" + Zoom.key.getTranslatedKeyMessage().getString() + ", change it in Options > Controls) and the world comes closer. The mouse wheel brings it closer still or lets it go back.");
		cell(() -> "Zoom starts at: " + (int) c.zoomTimes + "x", () -> { int i = 0; for (int k = 0; k < TIMES.length; k++) if (TIMES[k] <= c.zoomTimes) i = k; c.zoomTimes = TIMES[(i + 1) % TIMES.length]; }, "How much closer things are the moment you press the zoom key.");
		cell(() -> "Chat buttons: " + (c.chatButtons ? "On" : "Off"), () -> { c.chatButtons = !c.chatButtons; ChatSwitch.reset(); }, "All, Party and Co-op over the chat box, on Hypixel. Click one and what you type goes to that chat until you click another. Your message is sent with Hypixel's own /pc or /cc in front; nothing is sent when you only click.");
		for (Tidy.Kind k : Tidy.KINDS.values())
			cell(() -> k.label() + ": " + (Tidy.hidden(k) ? "Hidden" : "Shown"), () -> Tidy.flip(k), "Chat tidy-up, in SkyBlock. " + k.help());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 50, top() + (cells + 1) / 2 * 24 + 8, 100, 20).build());
	}

	private int top() { return Math.max(34, height / 2 - 90); }

	private void cell(Supplier<String> label, Runnable click, String help) {
		int w = 150, i = cells++, x = width / 2 - w - 2 + i % 2 * (w + 4), y = top() + i / 2 * 24;
		addRenderableWidget(Button.builder(Component.literal(label.get()), b -> { click.run(); b.setMessage(Component.literal(label.get())); })
			.bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal(help))).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.centeredText(font, title, width / 2, top() - 20, 0xFFFFFFFF);
	}

	@Override
	public void removed() { QolMod.config().save(); super.removed(); }
}
