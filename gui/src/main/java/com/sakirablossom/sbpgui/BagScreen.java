package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

/** The inventory like in Terraria: bag at the top left, armor, equipment and pet at the right, quick buttons at the bottom right. */
public final class BagScreen extends SbScreen<InventoryMenu> {
	BagScreen(Player player) { super(player.inventoryMenu, player.getInventory(), Component.literal("Inventory")); }

	@Override
	void build() {
		buildGear(false);
		buildBag();
		addRenderableWidget(new SkinButton(8, BAG_Y + BAG_H + 4, 22, Skin.Icon.CRAFTING, "Crafting", () -> Screens.open("craft")).asSlot());
		buildQuick();
		placeBag();
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory && s.getContainerSlot() < 36) continue;
			if (s.container instanceof Inventory && s.getContainerSlot() < 40) put(s, right + 3, gear.y() + (39 - s.getContainerSlot()) * 24 + 3);
			else away(s);                              // the small crafting grid and the off hand do nothing on SkyBlock
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		blurBehind(g);
		drawBag(g);
		drawMoney(g, BAG_Y + BAG_H + 6);
		drawGear(g, false, mx, my);
		drawQuick(g);
	}

	@Override
	protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
		super.extractTooltip(g, mx, my);
		moneyTips(g, BAG_Y + BAG_H + 6, mx, my);
		gearTips(g, mx, my);
	}

	/** Shift-click on a necklace, cloak, belt or gloves: opens the real slots, the item stays under your mouse. */
	@Override
	protected void slotClicked(Slot s, int id, int button, net.minecraft.world.inventory.ContainerInput input) {
		if (input == net.minecraft.world.inventory.ContainerInput.QUICK_MOVE && s != null && Gear.piece(s.getItem())) { Screens.gear(); return; }
		super.slotClicked(s, id, button, input);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubled) {
		if (over(cols, gear.y(), 22, 22, e.x(), e.y())) { Screens.open("pets"); return true; }
		if (over(left, gear.y(), 22, 94, e.x(), e.y())) { Screens.gear(); return true; }
		return super.mouseClicked(e, doubled);
	}
}
