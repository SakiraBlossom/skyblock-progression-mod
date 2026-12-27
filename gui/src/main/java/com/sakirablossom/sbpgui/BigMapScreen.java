package com.sakirablossom.sbpgui;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Open while the big dungeon map is up, so that you stand still. The map itself is drawn with the rest of the run's display (Dungeon). */
final class BigMapScreen extends Screen {
	boolean over = false;

	BigMapScreen() { super(Component.literal("Dungeon map")); }

	/** The game goes on behind it, clear to see: no blur. */
	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {}

	@Override
	public void tick() { if (over) onClose(); }

	/** The key that opened it closes it, wherever you put that key; the key for the inventory and Esc do too. */
	@Override
	public boolean keyPressed(KeyEvent e) {
		boolean close = minecraft.options.keyInventory.matches(e);
		for (KeyMapping k : minecraft.options.keyMappings) if (k.getName().equals("key.skyblock-progression-chart.map") && k.matches(e)) close = true;
		if (close) { onClose(); return true; }
		return super.keyPressed(e);
	}

	@Override public boolean isPauseScreen() { return false; }
}
