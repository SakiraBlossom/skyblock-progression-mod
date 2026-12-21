package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** /sbpgui: pick the bar style and the low health fade, with a live preview. */
public final class SettingsScreen extends Screen {
	private static final int W = 220;
	private Bars.Look shown = GuiMod.look();

	public SettingsScreen() { super(Component.literal("Skyblock Progression GUI")); }

	@Override
	protected void init() {
		Config c = GuiMod.config();
		int x = width / 2 - W / 2, y = Math.max(96, height / 2 - 24);
		button(x, y, W / 2 - 2, () -> "New look: " + (c.enabled ? "On" : "Off"), () -> c.enabled = !c.enabled);
		button(x + W / 2 + 2, y, W / 2 - 2, () -> "Numbers: " + (c.numbers ? "Shown" : "Hover"), () -> c.numbers = !c.numbers);
		button(x, y + 24, W / 2 - 2, () -> "Style: " + c.style.label, () -> c.style = c.style.next());
		button(x + W / 2 + 2, y + 24, W / 2 - 2, () -> "Length: " + c.length.label, () -> c.length = c.length.next());
		button(x, y + 48, 40, () -> "-5%", () -> c.fadeStart = Math.max(10, c.fadeStart - 5));
		button(x + W - 40, y + 48, 40, () -> "+5%", () -> c.fadeStart = Math.min(90, c.fadeStart + 5));
		button(x, y + 72, W, () -> "Look: " + (c.keepBestLook ? "keep the best I reached" : "follow my stats now"), () -> { c.keepBestLook = !c.keepBestLook; shown = GuiMod.look(); });
		button(x, y + 96, W, () -> "Preview: " + shown.label + " + " + manaShown().label,
			() -> shown = Bars.Look.values()[(shown.ordinal() + 1) % Bars.Look.values().length]);
		button(x, y + 122, W, () -> "Done", this::onClose);
	}

	/** The preview shows the health and mana looks of the same rank together. */
	private Bars.ManaLook manaShown() { return Bars.ManaLook.values()[shown.ordinal()]; }

	private void button(int x, int y, int w, java.util.function.Supplier<String> label, Runnable click) {
		addRenderableWidget(Button.builder(Component.literal(label.get()), b -> { click.run(); b.setMessage(Component.literal(label.get())); }).bounds(x, y, w, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		Config c = GuiMod.config();
		int top = Math.max(96, height / 2 - 24), mid = width / 2;
		g.centeredText(font, title, mid, top - 88, 0xFFFFFFFF);
		// The preview slowly loses and regains health, so the fade is easy to see.
		float part = .5f + .5f * (float) Math.cos(System.currentTimeMillis() / 1500.0);
		part = .04f + .96f * part;
		int seg = Bars.fit(c.length, width - 20), bx = mid - Bars.width(seg) / 2;
		Bars.health(g, bx, top - 70, seg, c.style, shown, part, c.fadeStart, 0);
		Bars.mana(g, bx, top - 48, seg, c.style, manaShown(), .9f, 0);
		g.centeredText(font, "Preview at " + Math.round(part * 100) + "% health", mid, top - 22, 0xFFD8F1F0);
		g.centeredText(font, "Fade starts at " + c.fadeStart + "%", mid, top + 54, 0xFFFFFFFF);
	}

	@Override
	public void onClose() { GuiMod.config().save(); super.onClose(); }

	@Override
	public boolean isPauseScreen() { return false; }
}
