package com.sakirablossom.sbpgui;

import com.sakirablossom.sbpgui.mixin.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;

/** Decides which menus get the new look, and opens Hypixel's menus from our buttons. */
public final class Screens {
	private static long lastCommand = 0;

	private Screens() {}

	public static Screen replace(Screen s) {
		Minecraft mc = Minecraft.getInstance();
		if (s == null || mc.player == null || !GuiMod.active()) return s;
		try {
			if (s.getClass() == InventoryScreen.class && !mc.player.hasInfiniteMaterials()) return new BagScreen(mc.player);
			if (s.getClass() == ContainerScreen.class) return MenuScreen.of((ContainerScreen) s, mc.player.getInventory());
		} catch (RuntimeException e) { GuiMod.LOG.warn("Couldn't restyle a menu, showing the normal one", e); }
		return s;
	}

	static void place(Slot slot, int x, int y) {
		((SlotAccessor) slot).sbpgui$setX(x);
		((SlotAccessor) slot).sbpgui$setY(y);
	}

	/** One click sends one command, exactly like typing it. Never called by anything but a click or key press. */
	static void open(String command) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		if (mc.player == null || now - lastCommand < 400) return;
		lastCommand = now;
		mc.player.connection.sendCommand(command);
	}
}
