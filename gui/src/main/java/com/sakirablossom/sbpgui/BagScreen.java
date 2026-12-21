package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The inventory on SkyBlock: bag under the hotbar, gear in the middle, quick buttons at the bottom right. */
public final class BagScreen extends SbScreen<InventoryMenu> {
	private static final String[] GEAR = {"Necklace", "Cloak", "Belt", "Gloves"}, ARMOR = {"Helmet", "Chestplate", "Leggings", "Boots"};
	/** Gear in the middle of the screen: equipment, your character, armor, and a row with pet, settings and character button below. */
	private Box gear;
	private int left, right, row, below;               // x of the equipment and armor columns, x and y of the row below

	BagScreen(Player player) { super(player.inventoryMenu, player.getInventory(), Component.literal("Inventory")); }

	@Override
	void build() {
		boolean body = GuiMod.config().character;
		int inside = body ? 104 : 46, w = Math.max(70, inside), bagEnd = 284, mid = Math.max(width / 2, bagEnd + w / 2);
		int x = mid - w / 2, lowest = x + w > width - 132 ? height - 90 - 118 : height - 124, y0 = Math.max(54, Math.min(height / 2 - 59, lowest));
		gear = new Box(x, y0, w, 118);
		boxes.add(gear);
		left = mid - inside / 2; right = left + inside - 22; row = mid - 35; below = y0 + 96;
		buildBag();
		int y = BAG_Y + BAG_H + 4;
		addRenderableWidget(new SkinButton(8, y, 22, Skin.Icon.CRAFTING, "Crafting", () -> Screens.open("craft")).asSlot());
		// Next to the pet: themes and settings, and the character on or off.
		addRenderableWidget(new SkinButton(row + 24, below, 22, Skin.Icon.VANILLA, "GUI settings (or back to the normal look)", () -> minecraft.gui.setScreen(new SettingsScreen())).asSlot());
		addRenderableWidget(new SkinButton(row + 48, below, 22, Skin.Icon.CHARACTER, body ? "Hide my character" : "Show my character",
			() -> { GuiMod.config().character = !body; GuiMod.config().save(); rebuildWidgets(); }).asSlot());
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
		Skin k = Skin.now();
		drawBag(g);
		drawMoney(g, BAG_Y + BAG_H + 6);
		if (GuiMod.config().character) {
			int x = left + 25, y = gear.y();
			k.soft(g, x, y, 54, 94);
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, x + 3, y + 3, x + 51, y + 91, 38, .0625f, mx, my, minecraft.player);
		}
		for (int i = 0; i < 4; i++) {
			int y = gear.y() + i * 24;
			k.bigSlot(g, left, y, false);
			k.bigSlot(g, right, y, false);
			show(g, Side.EQUIPMENT[i], left, y, Skin.Icon.ACCESSORY);
		}
		if (GuiMod.STATS.defense > 0) {                 // like Terraria: your defense right by your armor
			String d = String.format(java.util.Locale.ROOT, "%,d", GuiMod.STATS.defense);
			Skin.shield(g, right + 26, gear.y() + 3);
			outlined(g, d, right + 44, gear.y() + 7);
		}
		k.bigSlot(g, row, below, true);
		show(g, Side.pet, row, below, Skin.Icon.PETS);
		drawQuick(g);
	}

	private void show(GuiGraphicsExtractor g, ItemStack st, int x, int y, Skin.Icon empty) {
		if (st.isEmpty()) { Skin.icon(g, empty, x + 3, y + 3); g.fill(x + 3, y + 3, x + 19, y + 19, 0x9A000000 | (Skin.now().dark ? 0x1C1622 : 0xD9BD8E)); return; }
		Items.glow(g, st, x + 3, y + 3);
		g.item(st, x + 3, y + 3);
		g.itemDecorations(font, st, x + 3, y + 3);
	}

	@Override
	protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
		super.extractTooltip(g, mx, my);
		moneyTips(g, BAG_Y + BAG_H + 6, mx, my);
		if (over(row, below, 22, 22, mx, my)) tip(g, Side.pet, "Pet", mx, my);
		for (int i = 0; i < 4; i++) {
			int y = gear.y() + i * 24;
			if (over(left, y, 22, 22, mx, my)) tip(g, Side.EQUIPMENT[i], GEAR[i], mx, my);
			else if (over(right, y, 22, 22, mx, my) && (hoveredSlot == null || !hoveredSlot.hasItem())) g.setTooltipForNextFrame(font, Component.literal(ARMOR[i]), mx, my);
		}
	}

	private void tip(GuiGraphicsExtractor g, ItemStack st, String name, int mx, int my) {
		if (!st.isEmpty()) itemTip(st, mx, my);
		else g.setTooltipForNextFrame(font, Component.literal(name + (Side.sawEquipment ? "" : " (click to open, then it shows here)")), mx, my);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubled) {
		if (over(row, below, 22, 22, e.x(), e.y())) { Screens.open("pets"); return true; }
		if (over(left, gear.y(), 22, 94, e.x(), e.y())) { Screens.open("equipment"); return true; }
		return super.mouseClicked(e, doubled);
	}
}
