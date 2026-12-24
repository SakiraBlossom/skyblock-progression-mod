package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** A button in the look of the current theme: with a text, or a square one with an icon. */
public final class SkinButton extends AbstractWidget {
	private final Supplier<String> label;
	private final Skin.Icon icon;
	private final Runnable click;
	private boolean slotLook = false;
	private java.util.function.BooleanSupplier on = () -> false;

	public SkinButton(int x, int y, int w, int h, Supplier<String> label, Runnable click) {
		super(x, y, w, h, Component.literal(label.get()));
		this.label = label; this.icon = null; this.click = click;
	}

	public SkinButton(int x, int y, int size, Skin.Icon icon, String name, Runnable click) {
		super(x, y, size, size, Component.literal(name));
		this.label = null; this.icon = icon; this.click = click;
		setTooltip(Tooltip.create(Component.literal(name)));
	}

	/** The text on the button right now (nothing for an icon button). */
	public String text() { return label == null ? "" : label.get(); }

	/** Stays lit while this says yes: the open section of a page, for example. */
	public SkinButton lit(java.util.function.BooleanSupplier on) { this.on = on; return this; }

	/** Looks like an item slot instead of a button. */
	public SkinButton asSlot() { slotLook = true; return this; }

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Skin s = Skin.now();
		boolean hot = isHoveredOrFocused() || on.getAsBoolean();
		if (slotLook && width == 22) s.bigSlot(g, getX(), getY(), hot); else s.button(g, getX(), getY(), width, height, hot);
		if (icon != null) { Skin.icon(g, icon, getX() + (width - 16) / 2, getY() + (height - 16) / 2 - (hot ? 1 : 0)); return; }
		Font f = Minecraft.getInstance().font;
		String t = label.get();
		g.text(f, t, getX() + (width - f.width(t)) / 2, getY() + (height - 8) / 2, s.text, s.dark);
	}

	@Override public void onClick(MouseButtonEvent event, boolean doubled) { click.run(); }
	@Override protected void updateWidgetNarration(NarrationElementOutput out) { }
}
