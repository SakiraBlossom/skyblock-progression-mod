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
	private static final Skin.Icon[] EMPTY = {Skin.Icon.NECKLACE, Skin.Icon.CLOAK, Skin.Icon.BELT, Skin.Icon.GLOVES};
	private static final String[] GEAR = {"Necklace", "Cloak", "Belt", "Gloves"}, ARMOR = {"Helmet", "Chestplate", "Leggings", "Boots"};
	/** Gear at the right edge, halfway down: your character, a column with pet, settings and character button, equipment and armor. */
	private Box gear;
	private int left, right, cols;                     // x of the equipment and armor columns and of the column with the buttons

	BagScreen(Player player) { super(player.inventoryMenu, player.getInventory(), Component.literal("Inventory")); }

	@Override
	void build() {
		boolean body = GuiMod.config().character;
		int w = 70 + (body ? 58 : 0);
		int x = width - 8 - w, lowest = height - 100 - 94, y0 = Math.max(62, Math.min(height / 2 - 47, lowest));
		gear = new Box(x, y0, w, 94);
		boxes.add(gear);
		cols = x + (body ? 58 : 0); left = cols + 24; right = cols + 48;
		buildBag();
		int y = BAG_Y + BAG_H + 4;
		addRenderableWidget(new SkinButton(8, y, 22, Skin.Icon.CRAFTING, "Crafting", () -> Screens.open("craft")).asSlot());
		// Below the pet: themes and settings, and the character on or off.
		addRenderableWidget(new SkinButton(cols, y0 + 48, 22, Skin.Icon.VANILLA, "GUI settings (or back to the normal look)", () -> minecraft.gui.setScreen(new SettingsScreen())).asSlot());
		addRenderableWidget(new SkinButton(cols, y0 + 72, 22, Skin.Icon.CHARACTER, body ? "Hide my character" : "Show my character",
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
			int x = gear.x(), y = gear.y();
			k.soft(g, x, y, 54, 94);
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, x + 3, y + 3, x + 51, y + 91, 38, .0625f, mx, my, minecraft.player);
		}
		for (int i = 0; i < 4; i++) {
			int y = gear.y() + i * 24;
			k.bigSlot(g, left, y, false);
			k.bigSlot(g, right, y, false);
			show(g, Side.EQUIPMENT[i], left, y, EMPTY[i]);
		}
		if (GuiMod.STATS.defense > 0) {                 // like Terraria: your defense right by your armor
			String d = String.format(java.util.Locale.ROOT, "%,d", GuiMod.STATS.defense);
			int end = gear.x() - 6;
			outlined(g, d, end - font.width(d), gear.y() + 7);
			Skin.shield(g, end - font.width(d) - 18, gear.y() + 3);
		}
		k.bigSlot(g, cols, gear.y(), true);
		if (Side.pet.isEmpty() && !Pets.name.isEmpty()) Skin.icon(g, Skin.Icon.PETS, cols + 3, gear.y() + 3);      // out, but we haven't seen its picture yet
		else show(g, Side.pet, cols, gear.y(), Skin.Icon.PETS);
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
		if (over(cols, gear.y(), 22, 22, mx, my)) { if (Side.pet.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(Pets.name.isEmpty() ? "No pet out (click to open your pets)" : Pets.name + " (open your pets once to see its picture)"), mx, my); else tip(g, Side.pet, "Pet", mx, my); }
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
		if (over(cols, gear.y(), 22, 22, e.x(), e.y())) { Screens.open("pets"); return true; }
		if (over(left, gear.y(), 22, 94, e.x(), e.y())) { Screens.open("equipment"); return true; }
		return super.mouseClicked(e, doubled);
	}
}
