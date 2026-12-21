package com.sakirablossom.sbpgui.test;

import com.sakirablossom.sbpgui.BagScreen;
import com.sakirablossom.sbpgui.Bars;
import com.sakirablossom.sbpgui.GuiMod;
import com.sakirablossom.sbpgui.MenuScreen;
import com.sakirablossom.sbpgui.SettingsScreen;
import com.sakirablossom.sbpgui.Side;
import com.sakirablossom.sbpgui.Skin;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/** Opens made-up SkyBlock menus from the test server and takes pictures of them in every theme. */
public final class MenuShots implements FabricClientGameTest {
	private static ItemStack item(String id, String name, String... lore) {
		ItemStack st = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id)));
		st.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		st.set(DataComponents.LORE, new ItemLore(Arrays.stream(lore).map(l -> (Component) Component.literal(l)).toList()));
		return st;
	}

	private static void menu(ClientGameTestContext context, TestSingleplayerContext world, String title, Consumer<SimpleContainer> fill) {
		world.getServer().runOnServer(server -> {
			SimpleContainer c = new SimpleContainer(54);
			for (int i = 0; i < 54; i++) c.setItem(i, item("black_stained_glass_pane", " "));
			fill.accept(c);
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, c), Component.literal(title)));
		});
		context.waitForScreen(MenuScreen.class);
		context.waitTicks(8);
	}

	private static void close(ClientGameTestContext context) { context.runOnClient(mc -> mc.player.closeContainer()); context.waitTicks(4); }

	private static void skills(SimpleContainer c) {
		String[][] s = {{"golden_hoe", "Farming XXVII", "45.3"}, {"stone_pickaxe", "Mining XXXI", "12.8"}, {"stone_sword", "Combat XXIV", "88.1"}, {"jungle_sapling", "Foraging XV", "61"}, {"fishing_rod", "Fishing XVIII", "5.5"},
			{"enchanting_table", "Enchanting XXX", "70.2"}, {"brewing_stand", "Alchemy XII", "33.3"}, {"crafting_table", "Carpentry X", "97"}, {"magma_cream", "Runecrafting III", "10"}, {"emerald", "Social V", "54"}, {"spawner", "Taming XX", "100"}, {"lead", "Hunting IV", "23.9"}};
		int[] at = {19, 20, 21, 22, 23, 24, 25, 29, 30, 31, 32, 33};
		for (int i = 0; i < at.length; i++) c.setItem(at[i], item(s[i][0], "\u00A7a" + s[i][1], "\u00A77Levels up when you play.", "", "\u00A77Progress to next Level: \u00A7e" + s[i][2] + "%"));
		c.setItem(4, item("diamond_sword", "\u00A7aYour Skills")); c.setItem(48, item("arrow", "\u00A7aGo Back")); c.setItem(49, item("barrier", "\u00A7cClose"));
	}

	private static void collection(SimpleContainer c) {
		String[] ids = {"cobblestone", "coal", "iron_ingot", "gold_ingot", "diamond", "lapis_lazuli", "emerald", "redstone", "quartz", "obsidian", "glowstone_dust", "gravel", "ice", "netherrack", "sand", "end_stone", "mycelium", "red_sand"};
		for (int i = 0; i < ids.length; i++) {
			int slot = 10 + i / 7 * 9 + i % 7;
			c.setItem(slot, i > 14 ? item("gray_dye", "\u00A7cUnknown", "\u00A77Find this item to unlock it.") : item(ids[i], "\u00A7e" + ids[i].substring(0, 1).toUpperCase() + ids[i].substring(1).replace('_', ' ') + " VI", "\u00A77Progress to next tier: \u00A7e" + (i * 37 % 100) + "." + i % 10 + "%"));
		}
		c.setItem(48, item("arrow", "\u00A7aGo Back")); c.setItem(49, item("barrier", "\u00A7cClose"));
	}

	private static void sbmenu(SimpleContainer c) {
		String[][] s = {{"13", "player_head", "\u00A7aYour SkyBlock Profile"}, {"19", "diamond_sword", "\u00A7aYour Skills"}, {"20", "painting", "\u00A7aCollections"}, {"21", "book", "\u00A7aRecipe Book"}, {"22", "experience_bottle", "\u00A7aSkyBlock Leveling"},
			{"23", "writable_book", "\u00A7aQuests"}, {"24", "clock", "\u00A7aCalendar and Events"}, {"25", "chest", "\u00A7aStorage"}, {"29", "bundle", "\u00A7aYour Bags"}, {"30", "bone", "\u00A7aPets"}, {"31", "crafting_table", "\u00A7aCrafting Table"},
			{"32", "leather_chestplate", "\u00A7aWardrobe"}, {"33", "ender_chest", "\u00A7aPersonal Bank"}, {"47", "map", "\u00A7bFast Travel"}, {"48", "name_tag", "\u00A7aProfile Management"}, {"49", "cookie", "\u00A76Booster Cookie"}, {"50", "redstone_torch", "\u00A7aSettings"}, {"51", "barrier", "\u00A7cClose"}};
		for (String[] x : s) c.setItem(Integer.parseInt(x[0]), item(x[1], x[2]));
	}

	private static void crafting(SimpleContainer c) {
		for (int i : new int[]{10, 11, 12, 19, 20, 21, 28, 29, 30}) c.setItem(i, i == 20 ? item("wooden_pickaxe", "\u00A7fWooden Pickaxe") : i == 12 || i == 28 ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("cobblestone")), 10));
		c.setItem(23, item("player_head", "\u00A79Cobblestone Minion I"));
		c.setItem(16, item("iron_block", "\u00A7aEnchanted Iron")); c.setItem(25, item("coal", "\u00A7aEnchanted Coal")); c.setItem(34, item("wheat", "\u00A7aEnchanted Bread"));
		c.setItem(26, item("book", "\u00A7aMore Crafts")); c.setItem(48, item("arrow", "\u00A7aGo Back")); c.setItem(49, item("barrier", "\u00A7cClose"));
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			for (String c : new String[]{"/gamemode survival @a", "/item replace entity @a hotbar.0 with diamond_sword", "/item replace entity @a hotbar.1 with iron_pickaxe[damage=100]", "/item replace entity @a hotbar.2 with golden_apple 16", "/item replace entity @a hotbar.8 with nether_star",
				"/item replace entity @a inventory.0 with cobblestone 64", "/item replace entity @a inventory.1 with oak_log 32", "/item replace entity @a inventory.5 with wheat 21", "/item replace entity @a inventory.12 with ender_pearl 16", "/item replace entity @a inventory.20 with lapis_lazuli 48",
				"/item replace entity @a armor.head with golden_helmet", "/item replace entity @a armor.chest with diamond_chestplate", "/item replace entity @a armor.legs with iron_leggings", "/item replace entity @a armor.feet with leather_boots",
				"/scoreboard objectives add sb dummy \"SKYBLOCK\"", "/scoreboard objectives setdisplay sidebar sb",
				"/team add a", "/team modify a prefix \" \uE067 Village\"", "/team join a lineA", "/scoreboard players set lineA sb 9",
				"/team add p", "/team modify p prefix \"Purse: 128,450\"", "/team join p lineP", "/scoreboard players set lineP sb 8",
				"/team add o", "/team modify o prefix \"Objective\"", "/team join o lineO", "/scoreboard players set lineO sb 7",
				"/team add q", "/team modify q prefix \"Talk to the Lumberjack\"", "/team join q lineQ", "/scoreboard players set lineQ sb 6"}) world.getServer().runCommand(c);
			GuiMod.pretend = true;
			context.waitTicks(260);
			world.getServer().runOnServer(s -> s.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c2,410/2,600\u2764     \u00A7b1,100/1,240\u270E Mana"), true));
			context.runOnClient(mc -> {
				var c = GuiMod.config(); c.style = Bars.Style.FRAMED; c.length = Bars.Length.NORMAL; c.numbers = true; c.character = false; Skin.use(Skin.BLOSSOM);
				Side.bank = "1.2M"; Side.sawEquipment = true; Side.pet = item("lapis_ore", "\u00A76Lapis Pet"); Side.EQUIPMENT[0] = item("gold_ingot", "\u00A75Necklace"); Side.EQUIPMENT[2] = item("leather", "\u00A79Belt");
			});
			context.waitTicks(20);
			context.takeScreenshot("b0-hud");
			for (Skin s : new Skin[]{Skin.BLOSSOM, Skin.GOLD, Skin.CRYSTAL, Skin.STORYBOOK}) {
				context.runOnClient(mc -> { Skin.use(s); GuiMod.config().character = s == Skin.GOLD || s == Skin.STORYBOOK; mc.gui.setScreen(new InventoryScreen(mc.player)); });
				context.waitForScreen(BagScreen.class);
				context.waitTicks(5);
				context.takeScreenshot("b1-bag-" + s.label.toLowerCase());
				context.setScreen(() -> null);
				context.waitTicks(3);
				menu(context, world, "Your Skills", MenuShots::skills); context.takeScreenshot("b2-skills-" + s.label.toLowerCase()); close(context);
				menu(context, world, "SkyBlock Menu", MenuShots::sbmenu); context.takeScreenshot("b3-menu-" + s.label.toLowerCase()); close(context);
				menu(context, world, "Craft Item", MenuShots::crafting); context.takeScreenshot("b4-crafting-" + s.label.toLowerCase()); close(context);
			}
			context.runOnClient(mc -> Skin.use(Skin.BLOSSOM));
			// one item of every rarity, and descriptions close to the edges
			menu(context, world, "Ender Chest (1/9)", c -> {
				for (int i = 9; i < 54; i++) c.setItem(i, ItemStack.EMPTY);
				String[] r = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL", "VERY SPECIAL"};
				String[] col = {"f", "a", "9", "5", "6", "d", "b", "c", "c"}, ids = {"stone_sword", "iron_sword", "bow", "golden_chestplate", "diamond_sword", "netherite_sword", "beacon", "cake", "player_head"};
				for (int i = 0; i < 9; i++) c.setItem(18 + i, item(ids[i], "\u00A7" + col[i] + "Example " + r[i].toLowerCase() + " item", "\u00A77Damage: \u00A7c+120", "\u00A77Strength: \u00A7c+60", "", "\u00A76Ability: Test \u00A7e\u00A7lRIGHT CLICK", "\u00A77Does something nice for a few", "\u00A77seconds and then stops.", "", "\u00A7" + col[i] + "\u00A7l" + r[i] + (i % 2 == 0 ? " SWORD" : "")));
				String[] big = new String[60];
				for (int i = 0; i < 59; i++) big[i] = "\u00A77Line " + (i + 1) + " of a very long description that also has quite wide lines in it";
				big[59] = "\u00A76\u00A7lLEGENDARY CHESTPLATE";
				c.setItem(53, item("golden_chestplate", "\u00A76A Long Item Name To Make It Harder", big));
			});
			context.getInput().setCursorPos((221 + 20 * 4 + 20) * 3, 150); context.waitTicks(2);
			int[] at = context.computeOnClient(mc -> { var s = ((MenuScreen) mc.gui.screen()).getMenu(); return new int[]{s.getSlot(22).x + 8, s.getSlot(22).y + 8, s.getSlot(53).x + 8, s.getSlot(53).y + 8}; });
			context.getInput().setCursorPos(at[0] * 3, at[1] * 3); context.waitTicks(3); context.takeScreenshot("d1-rarities");
			context.getInput().setCursorPos(at[2] * 3, at[3] * 3); context.waitTicks(3); context.takeScreenshot("d2-long");
			context.getInput().scroll(-3); context.waitTicks(3); context.takeScreenshot("d3-long-scrolled");
			close(context);
			menu(context, world, "Mining Collections", MenuShots::collection);
			context.getInput().setCursorPos(700, 400); context.waitTicks(3);
			context.takeScreenshot("b5-collection"); close(context);

			// Smaller screen, and does clicking really move items?
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); mc.gui.setScreen(new InventoryScreen(mc.player)); });
			context.waitForScreen(BagScreen.class);
			context.waitTicks(3);
			context.takeScreenshot("b6-bag-scale4");
			context.getInput().setCursorPos((8 + 11) * 4, (40 + 11) * 4); context.waitTicks(2);
			context.getInput().pressMouse(0); context.waitTicks(3);
			context.getInput().setCursorPos((8 + 24 * 3 + 11) * 4, (40 + 11) * 4); context.waitTicks(2);
			context.takeScreenshot("b7-carrying");
			context.getInput().pressMouse(0); context.waitTicks(5);
			String moved = context.computeOnClient(mc -> mc.player.getInventory().getItem(9).isEmpty() + " " + mc.player.getInventory().getItem(12).getCount());
			if (!moved.equals("true 64")) throw new AssertionError("Moving an item: " + moved);
			context.setScreen(() -> null); context.waitTicks(3);
			String back = context.computeOnClient(mc -> mc.player.inventoryMenu.getSlot(9).x + "," + mc.player.inventoryMenu.getSlot(9).y);
			if (!back.equals("8,84")) throw new AssertionError("Slots should be back in place: " + back);
			for (String t : new String[]{"skills", "menu", "crafting", "collection"}) {
				menu(context, world, t.equals("skills") ? "Your Skills" : t.equals("menu") ? "SkyBlock Menu" : t.equals("crafting") ? "Craft Item" : "Mining Collections", c -> { switch (t) { case "skills" -> skills(c); case "menu" -> sbmenu(c); case "crafting" -> crafting(c); default -> collection(c); } });
				context.takeScreenshot("b8-scale4-" + t); close(context);
			}
			for (Skin s : Skin.values()) if (s.rank > 0) {
				context.runOnClient(mc -> { Skin.use(s); mc.gui.setScreen(new InventoryScreen(mc.player)); });
				context.waitTicks(4); context.takeScreenshot("c1-rank" + s.rank); context.setScreen(() -> null); context.waitTicks(2);
			}
			context.runOnClient(mc -> Skin.use(Skin.BLOSSOM));
			com.sakirablossom.sbpgui.Ranks.pretend = 5;
			context.setScreen(() -> new com.sakirablossom.sbpgui.ThemeScreen(null)); context.getInput().setCursorPos(1300, 880); context.waitTicks(4); context.takeScreenshot("c2-themes"); context.setScreen(() -> null);
			com.sakirablossom.sbpgui.Ranks.pretend = -1;
			context.setScreen(SettingsScreen::new); context.waitTicks(4); context.takeScreenshot("b9-settings-scale4"); context.setScreen(() -> null);
			// Turned off: the normal inventory comes back.
			context.runOnClient(mc -> { GuiMod.config().enabled = false; mc.gui.setScreen(new InventoryScreen(mc.player)); });
			context.waitForScreen(InventoryScreen.class); context.waitTicks(3);
			context.takeScreenshot("b9-turned-off");
			context.setScreen(() -> null);
			context.runOnClient(mc -> { GuiMod.config().enabled = true; mc.options.guiScale().set(3); mc.resizeGui(); });
			GuiMod.pretend = false;
		}
	}
}
