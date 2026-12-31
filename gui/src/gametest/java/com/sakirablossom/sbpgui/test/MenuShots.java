package com.sakirablossom.sbpgui.test;

import com.sakirablossom.sbpgui.BagScreen;
import com.sakirablossom.sbpgui.Bars;
import com.sakirablossom.sbpgui.GuiMod;
import com.sakirablossom.sbpgui.Gear;
import com.sakirablossom.sbpgui.Pets;
import com.sakirablossom.sbpgui.Screens;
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
			board = c;
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, c), Component.literal(title)));
		});
		context.waitForScreen(MenuScreen.class);
		context.waitTicks(8);
	}

	// ---------- the experiments of the Experimentation Table, played by the test server ----------

	/** The menu that is open, so the test server can change it like Hypixel does. */
	private static SimpleContainer board;
	private static final String[] NOTES = {"red", "orange", "yellow", "lime", "blue"};

	private static void change(ClientGameTestContext context, TestSingleplayerContext world, int ticks, Consumer<SimpleContainer> how) {
		world.getServer().runOnServer(server -> how.accept(board));
		context.waitTicks(ticks);
	}

	private static ItemStack named(String id, String name, int count) { ItemStack st = item(id, name); st.setCount(count); return st; }

	private static void chronomatron(SimpleContainer c) {
		for (int i = 0; i < NOTES.length; i++) for (int row : new int[]{18, 27}) c.setItem(row + 2 + i, item(NOTES[i] + "_stained_glass", " "));
		c.setItem(49, item("glowstone", "\u00A7aRemember the pattern!"));
	}

	/** One note lights up for a moment: its glass turns into glowing terracotta and back. */
	private static void note(ClientGameTestContext context, TestSingleplayerContext world, String color) {
		int col = 2 + Arrays.asList(NOTES).indexOf(color);
		change(context, world, 5, c -> { for (int row : new int[]{18, 27}) { ItemStack st = item(color + "_terracotta", " "); st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); c.setItem(row + col, st); } });
		change(context, world, 4, c -> { for (int row : new int[]{18, 27}) c.setItem(row + col, item(color + "_stained_glass", " ")); });
	}

	private static void notes(ClientGameTestContext context, String want) {
		String now = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Experiments.testState());
		System.out.println("NOTES " + now);
		if (!now.equals(want)) throw new AssertionError("The experiment notes should be " + want + " but are " + now);
	}

	/** Clicks the button with this text on the open settings page for real, with the mouse. Says whether there was such a button. */
	private static boolean press(ClientGameTestContext context, String text) {
		int[] at = context.computeOnClient(mc -> SettingsScreen.testButton(mc.gui.screen(), text));
		if (at.length == 0) return false;
		double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(at[0] * scale, at[1] * scale); context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(3);
		context.getInput().setCursorPos(20, 1000); context.waitTicks(1);
		return true;
	}

	private static void click(ClientGameTestContext context, int slot) { context.runOnClient(mc -> com.sakirablossom.sbpgui.Experiments.testClick(slot)); context.waitTicks(2); }

	private static void experiments(ClientGameTestContext context, TestSingleplayerContext world) {
		context.getInput().setCursorPos(20, 1000);
		// off until you switch it on
		menu(context, world, "Chronomatron (Grand)", MenuShots::chronomatron);
		notes(context, "off");
		close(context);
		context.runOnClient(mc -> GuiMod.config().experiments = true);

		// Chronomatron: the notes play, then you repeat them
		menu(context, world, "Chronomatron (Grand)", MenuShots::chronomatron);
		String[] round = {"red", "blue", "red", "red", "lime"};
		for (String n : round) note(context, world, n);
		notes(context, "CHRONOMATRON|WATCH|red,blue,red,red,lime|0|sure");
		change(context, world, 4, c -> c.setItem(49, item("clock", "\u00A7aTimer: \u00A7b5s")));
		notes(context, "CHRONOMATRON|PLAY|red,blue,red,red,lime|0|sure");
		context.takeScreenshot("x0-chronomatron");
		click(context, 20); click(context, 33); click(context, 21);              // red, blue, and a wrong one that must not count
		notes(context, "CHRONOMATRON|PLAY|red,blue,red,red,lime|2|sure");
		context.takeScreenshot("x1-chronomatron-third-note");
		// the next round plays everything again and one more
		change(context, world, 4, c -> c.setItem(49, item("glowstone", "\u00A7aRemember the pattern!")));
		for (String n : round) note(context, world, n);
		note(context, world, "orange");
		change(context, world, 4, c -> c.setItem(49, item("clock", "\u00A7aTimer: \u00A7b6s")));
		notes(context, "CHRONOMATRON|PLAY|red,blue,red,red,lime,orange|0|sure");
		// a round that doesn't fit the one before is marked as not sure
		change(context, world, 4, c -> c.setItem(49, item("glowstone", "\u00A7aRemember the pattern!")));
		note(context, world, "red"); note(context, world, "blue");
		change(context, world, 4, c -> c.setItem(49, item("clock", "\u00A7aTimer: \u00A7b6s")));
		notes(context, "CHRONOMATRON|PLAY|red,blue|0|unsure");
		context.takeScreenshot("x2-chronomatron-not-sure");
		close(context);

		// Ultrasequencer: numbers show, hide, and you click them in order
		int[] where = {12, 30, 19, 25, 14};
		menu(context, world, "Ultrasequencer (Supreme)", c -> {
			for (int i = 9; i <= 35; i++) if (i % 9 >= 1 && i % 9 <= 7) c.setItem(i, item("lime_stained_glass_pane", " "));
			for (int i = 0; i < where.length; i++) c.setItem(where[i], named("pink_dye", "\u00A7a" + (i + 1), i + 1));
			c.setItem(49, item("glowstone", "\u00A7aRemember the pattern!"));
		});
		notes(context, "ULTRASEQUENCER|WATCH|12,30,19,25,14|1");
		context.takeScreenshot("x3-ultrasequencer-watch");
		change(context, world, 4, c -> { for (int w : where) c.setItem(w, item("lime_stained_glass_pane", " ")); c.setItem(49, item("clock", "\u00A7aTimer: \u00A7b9s")); });
		notes(context, "ULTRASEQUENCER|PLAY|12,30,19,25,14|1");
		context.takeScreenshot("x4-ultrasequencer");
		click(context, 12); click(context, 19); click(context, 30);                // 1, then 3 (too early, must not count), then 2
		notes(context, "ULTRASEQUENCER|PLAY|12,30,19,25,14|3");
		context.takeScreenshot("x5-ultrasequencer-third");
		close(context);

		// Superpairs: cards you turned are remembered
		ItemStack book = item("enchanted_book", "\u00A79Sharpness VI", "\u00A77A reward."), bottle = item("experience_bottle", "\u00A7a+12k Enchanting Exp");
		ItemStack down = item("cyan_stained_glass", "\u00A7aClick any button!"), second = item("cyan_stained_glass", "\u00A7aClick a second button!");
		menu(context, world, "Superpairs (Supreme)", c -> { for (int i = 9; i <= 44; i++) if (i % 9 >= 1 && i % 9 <= 7) c.setItem(i, down.copy()); });
		notes(context, "SUPERPAIRS|PLAY||0|0");
		change(context, world, 4, c -> { c.setItem(10, book.copy()); c.setItem(20, bottle.copy()); });
		change(context, world, 4, c -> { c.setItem(10, down.copy()); c.setItem(20, down.copy()); });
		notes(context, "SUPERPAIRS|PLAY|10:KNOWN 20:KNOWN |2|0");
		change(context, world, 4, c -> { c.setItem(11, book.copy()); c.setItem(12, second.copy()); });
		notes(context, "SUPERPAIRS|PLAY|10:NOW 20:KNOWN |2|0");
		context.takeScreenshot("x6-superpairs-partner-open");
		change(context, world, 4, c -> { c.setItem(11, down.copy()); c.setItem(12, down.copy()); });
		notes(context, "SUPERPAIRS|PLAY|10:PAIR1 11:PAIR1 20:KNOWN |3|1");
		context.takeScreenshot("x7-superpairs-pair");
		close(context);
		context.runOnClient(mc -> GuiMod.config().experiments = false);
	}

	private static void pet(ClientGameTestContext context, String name, String icon) {
		String now = context.computeOnClient(mc -> Pets.name + "|" + BuiltInRegistries.ITEM.getKey(Side.pet.getItem()).getPath());
		if (!now.equals(name + "|" + icon)) throw new AssertionError("Pet should be " + name + "|" + icon + " but is " + now);
	}

	// ---------- one window for the storage, one for the sacks ----------

	private static final String[] THINGS = {"diamond_sword", "bow", "golden_carrot", "ender_pearl", "blaze_rod", "emerald", "gold_ingot", "iron_pickaxe", "melon_slice", "string", "bone", "wheat", "cooked_beef", "redstone", "lapis_lazuli", "book", "fishing_rod", "leather_boots"};
	private static final String[] RARE = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY"};
	private static ItemStack thing(int n) {
		String id = THINGS[n % THINGS.length];
		ItemStack st = item(id, "\u00A7a" + id.replace('_', ' '), "\u00A77A thing for the test.", "", "\u00A7l" + RARE[n % 5]);
		if (st.getMaxStackSize() > 1) st.setCount(1 + n * 7 % st.getMaxStackSize());
		return st;
	}
	private static void buttons(SimpleContainer c, boolean top) {
		int r = top ? 0 : 45;
		c.setItem(r + 3, item("arrow", "\u00A7aGo Back")); c.setItem(r + 4, item("barrier", "\u00A7cClose"));
	}
	private static void overview(SimpleContainer c) {
		buttons(c, false);
		for (int i = 9; i < 18; i++) c.setItem(i, i < 14 ? item("purple_stained_glass_pane", "\u00A7aEnder Chest Page " + (i - 8), "\u00A77Click to open!") : item("red_stained_glass_pane", "\u00A7cLocked Page"));
		for (int i = 27; i < 45; i++) c.setItem(i, i < 31 ? item("shulker_box", "\u00A76Jumbo Backpack", "\u00A77A bag with " + (i == 29 ? 27 : 45) + " slots", "\u00A77This one has " + (i == 29 ? 27 : 45) + " slots") : item("brown_stained_glass_pane", "\u00A7cEmpty Backpack Slot " + (i - 26)));
	}
	private static Consumer<SimpleContainer> pageOf(int seed, int full, int slots) {
		return c -> { buttons(c, true); for (int i = 9; i < 54; i++) c.setItem(i, i - 9 < full ? thing(seed + i) : i - 9 < slots ? ItemStack.EMPTY : item("black_stained_glass_pane", " ")); };
	}
	private static String store(ClientGameTestContext context) { return context.computeOnClient(mc -> mc.gui.screen() instanceof MenuScreen m ? m.testStore() : "no menu"); }
	private static void want(String is, String should, String what) { System.out.println("STORE " + is); if (!is.equals(should)) throw new AssertionError(what + ": " + is + "  but it should be: " + should); }
	private static void clickCard(ClientGameTestContext context, String card) {
		int[] at = context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testCard(card));
		context.getInput().setCursorPos(at[0] * 3, at[1] * 3); context.waitTicks(3);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(6);
	}

	/** The buttons of the card menus: a click anywhere on them, also on the text, must arrive at Hypixel's button. */
	private static void cards(ClientGameTestContext context, TestSingleplayerContext world) {
		String[][] all = {{"20", "golden_hoe", "Farming Collections"}, {"21", "stone_pickaxe", "Mining Collections"}, {"22", "stone_sword", "Combat Collections"}, {"23", "jungle_sapling", "Foraging Collections"}, {"24", "fishing_rod", "Fishing Collections"}, {"31", "wither_skeleton_skull", "Boss Collections"}};
		StringBuilder got = new StringBuilder();
		for (String[] one : all) {
			menu(context, world, "Collections", c -> { buttons(c, false); for (String[] a : all) c.setItem(Integer.parseInt(a[0]), item(a[1], "\u00A7a" + a[2], "\u00A77Click to view!")); }); context.waitTicks(3);
			clickCard(context, one[2]);
			if (one == all[1]) context.takeScreenshot("s0-cards-clicked");
			String hand = context.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().replaceAll("\u00A7.", ""));
			got.append(one[2]).append(" -> ").append(hand).append(" | ");
			context.getInput().setCursorPos(20, 1000); close(context);
		}
		System.out.println("CARDS " + got);
		for (String[] one : all) if (!got.toString().contains(one[2] + " -> " + one[2] + " |")) throw new AssertionError("A click on the text of a button should arrive there: " + got);
	}

	private static void storage(ClientGameTestContext context, TestSingleplayerContext world) {
		context.getInput().setCursorPos(20, 1000);
		menu(context, world, "Storage", MenuShots::overview); context.waitTicks(3);
		want(store(context), "3 columns | Ender Chest 1 unseen | Ender Chest 2 unseen | Ender Chest 3 unseen | Ender Chest 4 unseen | Ender Chest 5 unseen | Backpack 1 unseen | Backpack 2 unseen | Backpack 3 unseen | Backpack 4 unseen | Room for more backpacks 14 slots | tools 2", "The storage before any page was opened");
		context.takeScreenshot("s0-storage-first-time"); close(context);
		// open every page once, as you would
		int[] full = {38, 24, 7, 0, 45};
		for (int n = 1; n <= 5; n++) { menu(context, world, "Ender Chest (" + n + "/5)", pageOf(n * 5, full[n - 1], 45)); close(context); }
		menu(context, world, "Jumbo Backpack (Slot #1)", pageOf(3, 41, 45)); close(context);
		menu(context, world, "Jumbo Backpack (Slot #2)", pageOf(8, 12, 45)); close(context);
		menu(context, world, "Ender Chest (1/5)", pageOf(5, 38, 45)); context.waitTicks(3);
		want(store(context), "3 columns | [Ender Chest 1] 45 slots | Ender Chest 2 24 items | Ender Chest 3 7 items | Ender Chest 4 0 items | Ender Chest 5 45 items | Backpack 1 41 items | Backpack 2 12 items | Backpack 3 unseen | Backpack 4 unseen | tools 2", "One page open, the others remembered");
		context.takeScreenshot("s1-storage-page-open");
		// a real click takes an item out of the open page, and what is remembered follows
		int[] first = context.computeOnClient(mc -> { var sl = ((MenuScreen) mc.gui.screen()).getMenu().getSlot(9); return new int[]{sl.x + 8, sl.y + 8}; });
		context.getInput().setCursorPos(first[0] * 3, first[1] * 3); context.waitTicks(3); context.takeScreenshot("s1-storage-hover");
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(6);
		if (!context.computeOnClient(mc -> !mc.player.containerMenu.getCarried().isEmpty() && mc.player.containerMenu.getSlot(9).getItem().isEmpty())) throw new AssertionError("A click on an item of the open page should pick it up");
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(6);
		// pointing at a remembered item shows its description; the wheel moves the window
		int[] there = context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testCard("Ender Chest 2"));
		context.getInput().setCursorPos((there[0] - 60) * 3, there[1] * 3); context.waitTicks(4); context.takeScreenshot("s2-storage-remembered-item");
		int before = there[1];
		context.getInput().scroll(-4); context.waitTicks(4); context.takeScreenshot("s3-storage-scrolled");
		int after = context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testCard("Ender Chest 2"))[1];
		if (after >= before) throw new AssertionError("The mouse wheel should move the window: " + before + " -> " + after);
		context.runOnClient(mc -> MenuScreen.testScroll());
		close(context);
		// everything is still there after a restart
		String kept = context.computeOnClient(mc -> { com.sakirablossom.sbpgui.Vault.testReload(); return com.sakirablossom.sbpgui.Vault.testState(); });
		want(kept, "E1 38/45 | E2 24/45 | E3 7/45 | E4 0/45 | E5 45/45 | B1 41/45 | B2 12/45 | B3 ? | B4 ?", "The storage read from the disk");
		// in the overview one click on a page is one click on Hypixel's own button for it
		menu(context, world, "Storage", MenuShots::overview); context.waitTicks(3); context.takeScreenshot("s4-storage-overview");
		clickCard(context, "Ender Chest 2");
		String hand = context.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().replaceAll("\u00A7.", ""));
		if (!hand.equals("Ender Chest Page 2")) throw new AssertionError("The click should arrive at the button of page 2, but the hand holds: " + hand);
		context.getInput().setCursorPos(20, 1000); close(context);
		context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); Skin.use(Skin.WOOD); });
		menu(context, world, "Ender Chest (5/5)", pageOf(25, 45, 45)); context.waitTicks(3); context.takeScreenshot("s5-storage-scale4-wood"); close(context);
		context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); MenuScreen.testScroll(); });
	}

	private static ItemStack stored(String id, String name, String amount) { return item(id, "\u00A7f" + name, "\u00A78Combat Sack", "", "\u00A77Stored: \u00A7e" + amount + "\u00A77/20.2k", "", "\u00A7eClick to pickup!"); }
	private static void sackOfSacks(SimpleContainer c, boolean any) {
		buttons(c, false); c.setItem(50, item("chest", "\u00A7aInsert inventory"));
		for (int i = 0; i < 29; i++) c.setItem(i, ItemStack.EMPTY);
		if (!any) return;
		String[][] s = {{"bone_block", "Large Combat Sack"}, {"coal_block", "Large Mining Sack"}, {"hay_block", "Large Agronomy Sack"}, {"bone_block", "Medium Combat Sack"}, {"amethyst_block", "Large Gemstone Sack"}};
		for (int i = 0; i < s.length; i++) c.setItem(i, item(s[i][0], "\u00A79" + s[i][1], "\u00A77Item pickups go directly into your", "\u00A77sacks.", "", "\u00A7eRight Click to open sack!", "\u00A79\u00A7lRARE"));
	}

	private static void sacks(ClientGameTestContext context, TestSingleplayerContext world) {
		menu(context, world, "Sack of Sacks", c -> sackOfSacks(c, false)); context.waitTicks(3);
		want(store(context), "2 columns | Put your sacks here 29 slots | tools 3", "A Sack of Sacks without sacks");
		context.takeScreenshot("t0-sacks-none"); close(context);
		menu(context, world, "Sack of Sacks", c -> sackOfSacks(c, true)); context.waitTicks(3);
		want(store(context), "3 columns | Large Combat Sack unseen | Large Mining Sack unseen | Large Agronomy Sack unseen | Large Gemstone Sack unseen | Room for more sacks 24 slots | tools 3", "Four kinds of sacks, one of them twice");
		context.takeScreenshot("t1-sacks-first-time"); close(context);
		menu(context, world, "Mining Sack", c -> { buttons(c, false); String[][] m = {{"coal", "Coal", "20,160"}, {"iron_ingot", "Iron Ingot", "3,204"}, {"diamond", "Diamond", "87"}, {"redstone", "Redstone", "11,022"}, {"lapis_lazuli", "Lapis Lazuli", "0"}, {"obsidian", "Obsidian", "640"}}; for (int i = 0; i < m.length; i++) c.setItem(10 + i, stored(m[i][0], m[i][1], m[i][2])); }); close(context);
		menu(context, world, "Gemstones Sack", c -> { buttons(c, false); c.setItem(10, item("red_dye", "\u00A7cRuby Gemstones", "\u00A78Gemstones Sack", "", " \u00A7fRough: \u00A7e1,200", " \u00A7aFlawed: \u00A7e300", " \u00A79Fine: \u00A7e12")); }); close(context);
		menu(context, world, "Combat Sack", c -> { buttons(c, false); String[][] m = {{"rotten_flesh", "Rotten Flesh", "4,410"}, {"bone", "Bone", "812"}, {"string", "String", "0"}, {"ender_pearl", "Ender Pearl", "15,360"}, {"blaze_rod", "Blaze Rod", "99"}, {"bone_meal", "Enchanted Bone", "1,000"}, {"gunpowder", "Gunpowder", "2,100,000"}}; for (int i = 0; i < m.length; i++) c.setItem(10 + i, stored(m[i][0], m[i][1], m[i][2])); }); context.waitTicks(3);
		want(store(context), "3 columns | [Large Combat Sack] 6 slots | Large Mining Sack 5 items | Large Agronomy Sack unseen | Large Gemstone Sack 1 items | tools 2", "The Combat Sack open, only what it holds");
		context.takeScreenshot("t2-sack-open"); close(context);
		// Hypixel's message says what went in and out: the amounts follow
		String now = context.computeOnClient(mc -> {
			com.sakirablossom.sbpgui.Vault.testReload();
			com.sakirablossom.sbpgui.Vault.testChat("Added items:\n  +56 Enchanted Bone (Combat Sack)\n  +4 String (Combat Sack)\nRemoved items:\n  -80 Diamond (Mining Sack, Dwarven Sack)");
			return com.sakirablossom.sbpgui.Vault.testState();
		});
		want(now.substring(now.indexOf("combat")), "combat 2121741 | mining 35033 | agronomy ? | gemstone 1512", "The sacks after Hypixel's message");
		menu(context, world, "Sack of Sacks", c -> sackOfSacks(c, true)); context.waitTicks(3); context.takeScreenshot("t3-sacks");
		clickCard(context, "Large Mining Sack");
		String hand = context.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().replaceAll("\u00A7.", ""));
		if (!hand.equals("Large Mining Sack")) throw new AssertionError("The click should arrive at the Mining Sack, but the hand holds: " + hand);
		context.getInput().setCursorPos(20, 1000); close(context);
	}

	private static void close(ClientGameTestContext context) { context.runOnClient(mc -> mc.player.closeContainer()); context.waitTicks(4); }

	private static void skills(SimpleContainer c) {
		String[][] s = {{"golden_hoe", "Farming XXVII", "45.3"}, {"stone_pickaxe", "Mining XXXI", "12.8"}, {"stone_sword", "Combat XXIV", "88.1"}, {"jungle_sapling", "Foraging XV", "61"}, {"fishing_rod", "Fishing XVIII", "5.5"},
			{"enchanting_table", "Enchanting XXX", "70.2"}, {"brewing_stand", "Alchemy XII", "33.3"}, {"crafting_table", "Carpentry X", "97"}, {"magma_cream", "Runecrafting III", "10"}, {"emerald", "Social V", "54"}, {"spawner", "Taming XX", "100"}, {"lead", "Hunting IV", "23.9"}};
		int[] at = {19, 20, 21, 22, 23, 24, 25, 29, 30, 31, 32, 33};
		for (int i = 0; i < at.length; i++) c.setItem(at[i], item(s[i][0], "\u00A7a" + s[i][1], "\u00A77Levels up when you play.", "", "\u00A77Progress to next Level: \u00A7e" + s[i][2] + "%"));
		c.setItem(4, item("diamond_sword", "\u00A7aYour Skills")); c.setItem(48, item("arrow", "\u00A7aGo Back")); c.setItem(49, item("barrier", "\u00A7cClose"));
	}

	private static void gear(SimpleContainer c, boolean armor) {
		c.setItem(10, item("gold_nugget", "\u00A75Lapis Necklace", "\u00A77Health: \u00A7a+20", "", "\u00A7eClick to unequip!")); c.setItem(19, item("light_gray_stained_glass_pane", "\u00A77Empty Equipment Slot", "\u00A78> Cloak"));
		c.setItem(28, item("leather", "\u00A79Farmer Belt")); c.setItem(37, item("light_gray_stained_glass_pane", "\u00A77Empty Equipment Slot", "\u00A78> Gloves"));
		if (armor) { c.setItem(11, item("golden_helmet", "\u00A7aFarm Suit Helmet")); c.setItem(20, item("iron_chestplate", "\u00A7aFarm Suit Chestplate")); c.setItem(29, item("iron_leggings", "\u00A7aFarm Suit Leggings")); c.setItem(38, item("light_gray_stained_glass_pane", "\u00A77Empty Boots Slot")); }
		c.setItem(47, item("rabbit_foot", "\u00A77[Lvl 27] \u00A75Rabbit", "", "\u00A7eClick to view your pets!"));
		String[] ids = {"iron_sword", "golden_carrot", "clock", "book"}, names = {"Combat Stats", "Gathering Stats", "Misc Stats", "Wisdom Stats"};
		for (int i = 0; i < 4; i++) c.setItem(14 + i + (i > 1 ? 7 : 0), item(ids[i], "\u00A7a" + names[i]));
		c.setItem(48, item("arrow", "\u00A7aGo Back")); c.setItem(49, item("barrier", "\u00A7cClose"));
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
		if (Only.not("menus")) return;
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			for (String c : new String[]{"/gamemode survival @a", "/item replace entity @a hotbar.0 with diamond_sword", "/item replace entity @a hotbar.1 with iron_pickaxe[damage=100]", "/item replace entity @a hotbar.2 with golden_apple 16", "/item replace entity @a hotbar.8 with nether_star",
				"/item replace entity @a inventory.0 with cobblestone 64", "/item replace entity @a inventory.1 with oak_log 32", "/item replace entity @a inventory.5 with wheat 21", "/item replace entity @a inventory.12 with ender_pearl 16", "/item replace entity @a inventory.20 with lapis_lazuli 53",
				"/item replace entity @a armor.head with golden_helmet", "/item replace entity @a armor.chest with diamond_chestplate", "/item replace entity @a armor.legs with iron_leggings", "/item replace entity @a armor.feet with leather_boots",
				"/scoreboard objectives add sb dummy \"SKYBLOCK\"", "/scoreboard objectives setdisplay sidebar sb",
				"/team add a", "/team modify a prefix \" \uE067 Village\"", "/team join a lineA", "/scoreboard players set lineA sb 9",
				"/team add p", "/team modify p prefix \"Purse: 128,450\"", "/team join p lineP", "/scoreboard players set lineP sb 8",
				"/team add o", "/team modify o prefix \"Objective\"", "/team join o lineO", "/scoreboard players set lineO sb 7",
				"/team add q", "/team modify q prefix \"Talk to the Lumberjack\"", "/team join q lineQ", "/scoreboard players set lineQ sb 6"}) world.getServer().runCommand(c);
			GuiMod.pretend = true;
			context.waitTicks(260);
			world.getServer().runOnServer(s -> s.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c2,410/2,600\u2764     \u00A7a640\u2748 Defense     \u00A7b1,100/1,240\u270E Mana"), true));
			context.runOnClient(mc -> {
				var c = GuiMod.config(); c.style = Bars.Style.FRAMED; c.length = Bars.Length.NORMAL; c.numbers = true; c.character = false; c.storeWindow = false; Skin.use(Skin.BLOSSOM);
				Side.bank = "1.2M"; Side.sawEquipment = true; Side.pet = item("lapis_ore", "\u00A76Lapis Pet"); Side.EQUIPMENT[0] = item("gold_ingot", "\u00A75Necklace"); Side.EQUIPMENT[2] = item("leather", "\u00A79Belt");
			});
			context.waitTicks(20);
			world.getServer().runCommand("/team modify p prefix \"Purse: 130,950\""); world.getServer().runCommand("/effect give @a[limit=1] speed 600 0"); world.getServer().runCommand("/give @a wheat 12"); world.getServer().runCommand("/give @a diamond 3"); world.getServer().runCommand("/clear @a lapis_lazuli 5");
			context.waitTicks(12);
			context.takeScreenshot("b0-hud");
			// the pet that is out: from the pets menu, from messages, from the player list, and after a restart
			menu(context, world, "(1/2) Pets", c -> { c.setItem(10, item("honeycomb", "\u00A77[Lvl 42] \u00A76Bee", "\u00A77Farming Pet", "", "\u00A7eLeft-click to summon!")); c.setItem(11, item("rabbit_foot", "\u00A77[Lvl 27] \u00A75Rabbit", "\u00A77Farming Pet", "", "\u00A7cClick to despawn!")); c.setItem(12, item("wheat", "\u00A77[Lvl 100] \u00A7dElephant \u00A76\u2726", "", "\u00A7eLeft-click to summon!")); });
			context.takeScreenshot("b0-pets"); close(context);
			pet(context, "[Lvl 27] Rabbit", "rabbit_foot");
			context.runOnClient(mc -> Pets.chat("\u00A7aYou summoned your \u00A7r\u00A76Bee\u00A7r\u00A7a!")); pet(context, "Bee", "honeycomb");
			context.runOnClient(mc -> Pets.chat("\u00A7cAutopet \u00A7eequipped your \u00A77[Lvl 100] \u00A7dElephant\u00A7e! \u00A7a\u00A7lVIEW RULE")); pet(context, "Elephant", "wheat");
			context.runOnClient(mc -> Pets.chat("\u00A7aYou despawned your \u00A7r\u00A7dElephant\u00A7r\u00A7a!")); pet(context, "", "air");
			context.runOnClient(mc -> { Pets.testReload(); Pets.line(" \u00A7r\u00A77[Lvl 43] \u00A76Bee"); }); pet(context, "[Lvl 43] Bee", "honeycomb");
			context.runOnClient(mc -> Pets.line(" [Lvl 9] Wolf")); pet(context, "[Lvl 9] Wolf", "air");
			// the bag buttons: with the Cookie Buff the bag itself, without it "Your Bags"
			String ways = context.computeOnClient(mc -> { com.sakirablossom.sbpgui.Cookie.footer("Cookie Buff\nNot active! Obtain booster cookies"); String r = com.sakirablossom.sbpgui.Cookie.bag("quiver") + " " + com.sakirablossom.sbpgui.Cookie.bag("baitsack"); com.sakirablossom.sbpgui.Cookie.footer("\u00A7dCookie Buff\n\u00A7f2d 3h\n"); return r + " " + com.sakirablossom.sbpgui.Cookie.bag("quiver"); });
			if (!ways.equals("bags baitsack quiver")) throw new AssertionError("Bag buttons: " + ways);
			// a pet turned into an item: no message, so the menu or the inventory has to tell
			menu(context, world, "(1/2) Pets", c -> { c.setItem(10, item("honeycomb", "\u00A77[Lvl 42] \u00A76Bee", "", "\u00A7eLeft-click to summon!")); c.setItem(11, item("rabbit_foot", "\u00A77[Lvl 27] \u00A75Rabbit", "", "\u00A7cClick to despawn!")); });
			pet(context, "[Lvl 27] Rabbit", "rabbit_foot");
			world.getServer().runOnServer(s -> board.setItem(11, item("black_stained_glass_pane", " "))); context.waitTicks(30); pet(context, "[Lvl 27] Rabbit", "rabbit_foot");      // could be on the other page
			world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(20, item("rabbit_foot", "\u00A77[Lvl 27] \u00A75Rabbit"))); context.waitTicks(25); close(context); pet(context, "", "air");
			context.runOnClient(mc -> Pets.line(" [Lvl 27] Rabbit")); pet(context, "", "air");                         // the player list lags
			context.runOnClient(mc -> Pets.chat("You summoned your Bee!")); pet(context, "Bee", "honeycomb");
			menu(context, world, "Pets", c -> { c.setItem(10, item("honeycomb", "\u00A77[Lvl 42] \u00A76Bee", "", "\u00A7cClick to despawn!")); c.setItem(12, item("wheat", "\u00A77[Lvl 100] \u00A7dElephant \u00A76\u2726", "", "\u00A7eLeft-click to summon!")); });
			pet(context, "[Lvl 42] Bee", "honeycomb");
			world.getServer().runOnServer(s -> board.setItem(10, item("black_stained_glass_pane", " "))); context.waitTicks(30); close(context); pet(context, "", "air");
			context.runOnClient(mc -> Pets.chat("Autopet equipped your [Lvl 100] Elephant! VIEW RULE")); pet(context, "Elephant", "wheat");
			context.runOnClient(mc -> Pets.line("No pet selected")); pet(context, "", "air");
			context.runOnClient(mc -> { Pets.chat("You summoned your Bee!"); GuiMod.config().sidebar = false; });
			context.takeScreenshot("b0-no-sidebar");
			// the equipment menu: the same place as in the inventory, but the slots are real
			for (boolean armor : new boolean[]{true, false}) {
				menu(context, world, "Your Equipment and Stats", c -> gear(c, armor));
				int[] n = context.computeOnClient(mc -> { var m = (MenuScreen) mc.gui.screen(); var s = m.getMenu().getSlot(10); return new int[]{s.x, s.y, m.getMenu().getSlot(37).y}; });
				context.getInput().setCursorPos((n[0] + 8) * 3, (n[1] + 8) * 3); context.waitTicks(4); context.takeScreenshot("b0-gear-live-" + (armor ? "armor" : "plain"));
				context.getInput().setCursorPos(20, 1000);
				if (armor) {
					// one real click takes the necklace out of its slot
					context.getInput().setCursorPos((n[0] + 8) * 3, (n[1] + 8) * 3); context.waitTicks(2); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4);
					boolean took = context.computeOnClient(mc -> mc.player.containerMenu.getSlot(10).getItem().isEmpty() && !mc.player.containerMenu.getCarried().isEmpty());
					if (!took) {
						// give it a moment more, and say what the menu looks like if it still did not happen
						context.waitTicks(20);
						String state = context.computeOnClient(mc -> { var m = mc.player.containerMenu; return "slot 10: " + m.getSlot(10).getItem() + ", in the hand: " + m.getCarried() + ", screen: " + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName()) + ", menu: " + m.getClass().getSimpleName() + " with " + m.slots.size() + " slots"; });
						System.out.println("NECKLACE CLICK " + state);
						took = context.computeOnClient(mc -> mc.player.containerMenu.getSlot(10).getItem().isEmpty() && !mc.player.containerMenu.getCarried().isEmpty());
						if (!took) throw new AssertionError("The necklace slot did not react to a click (" + state + ")");
					}
					context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4);
				}
				close(context);
			}
			// from the inventory: the page opens in the same place, nothing else moves; shift-click works like a click; it is remembered
			world.getServer().runOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getInventory().setItem(15, item("lead", "\u00A76Molten Cloak", "\u00A77Health: \u00A7a+20", "", "\u00A76\u00A7lLEGENDARY CLOAK")));
			context.waitTicks(4);
			context.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))); context.waitForScreen(BagScreen.class); context.waitTicks(5); context.takeScreenshot("b0-gear-bag");
			if (!context.computeOnClient(mc -> Gear.testPiece(mc.player.getInventory().getItem(15)) && !Gear.testPiece(mc.player.getInventory().getItem(0)))) throw new AssertionError("A cloak should count as equipment and a sword not");
			context.runOnClient(mc -> Screens.testAsk()); menu(context, world, "Stats & Equipment", c -> { gear(c, true); c.setItem(22, item("diamond_sword", "Combat Stats")); }); context.takeScreenshot("b0-gear-quiet");
			if (!context.computeOnClient(mc -> { var m = ((MenuScreen) mc.gui.screen()).getMenu(); return m.getSlot(22).x < -1000 && m.getSlot(10).x > 0; })) throw new AssertionError("Only the gear slots should show");
			int[] cl = context.computeOnClient(mc -> { for (var sl : mc.player.containerMenu.slots) if (sl.getItem().getHoverName().getString().contains("Molten Cloak")) return new int[]{sl.x, sl.y}; return new int[]{-1, -1}; });
			context.getInput().setCursorPos((cl[0] + 8) * 3, (cl[1] + 8) * 3); context.waitTicks(2); context.getInput().holdKey(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.getInput().releaseKey(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT); context.waitTicks(4);
			if (!context.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().contains("Molten Cloak"))) throw new AssertionError("Shift-click should arrive as a normal click");
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4); context.getInput().setCursorPos(20, 1000); close(context);
			context.runOnClient(mc -> Gear.testReload());
			if (!context.computeOnClient(mc -> Side.EQUIPMENT[0].getHoverName().getString().contains("Lapis Necklace") && Side.EQUIPMENT[1].isEmpty() && Side.EQUIPMENT[2].getHoverName().getString().contains("Farmer Belt"))) throw new AssertionError("The equipment should be remembered");
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); }); menu(context, world, "Your Equipment and Stats", c -> gear(c, true)); context.takeScreenshot("b0-gear-live-scale4"); close(context); context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); });
			context.runOnClient(mc -> { GuiMod.config().style = Bars.Style.HEARTS; }); context.waitTicks(130); context.takeScreenshot("b0-hud-hearts");
			context.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))); context.waitForScreen(BagScreen.class); context.waitTicks(5); context.takeScreenshot("b0-bag-hearts");
			context.setScreen(() -> null); menu(context, world, "Your Skills", MenuShots::skills); context.takeScreenshot("b0-skills-hearts"); close(context);
			context.runOnClient(mc -> { GuiMod.config().style = Bars.Style.FRAMED; });
			for (Skin s : new Skin[]{Skin.WOOD, Skin.BLOSSOM, Skin.GOLD, Skin.CRYSTAL, Skin.STORYBOOK}) {
				context.runOnClient(mc -> { Skin.use(s); GuiMod.config().character = s == Skin.WOOD || s == Skin.GOLD || s == Skin.STORYBOOK; mc.gui.setScreen(new InventoryScreen(mc.player)); });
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
				String[] big = {"\u00A79Efficiency X", "\u00A78Breaking Power 10", "", "\u00A77Damage: \u00A7c+75", "\u00A77Mining Speed: \u00A7a+2,743 \u00A76[+500] \u00A79(+75) \u00A7d(+108)", "\u00A77Mining Fortune: \u00A7a+335 \u00A76[+5] \u00A79(+75)", "\u00A77Mining Wisdom: \u00A73+10", "", "\u00A79Compact X", "\u00A79Efficiency X", "\u00A79Experience III", "\u00A79Fortune IV", "\u00A79Lapidary V", "\u00A79Prismatic V", "", "\u00A7cSome of your enchantments", "\u00A7cneed a higher level!", "", "\u00A77Fuel Tank: \u00A7cNot Installed", "\u00A77Makes this drill better", "\u00A77with a part installed.", "", "\u00A77Drill Engine: \u00A7cNot Installed", "\u00A77Makes this drill better", "\u00A77with a part installed.", "", "\u00A77Upgrade Module: \u00A7cNot Installed", "\u00A77Makes this drill better", "\u00A77with a part installed.", "", "\u00A77Add parts to this drill by", "\u00A77talking to a mechanic.", "", "\u00A77Fuel: \u00A723,000\u00A78/3k", "", "\u00A79Test Bonus", "\u00A77Gives a little more mining", "\u00A77while an event is on.", "", "\u00A77Seller: \u00A7bSomebody", "\u00A77Buy it now: \u00A762,100,000,000 coins", "", "\u00A77Ends in: \u00A7e13d", "", "\u00A7eClick to inspect!", "", "\u00A7b\u00A7lDIVINE DRILL"};
				c.setItem(53, item("golden_chestplate", "\u00A76Auspicious Divan's Drill With A Long Name", big));
			});
			int[] at = context.computeOnClient(mc -> { var s = ((MenuScreen) mc.gui.screen()).getMenu(); return new int[]{s.getSlot(22).x + 8, s.getSlot(22).y + 8, s.getSlot(53).x + 8, s.getSlot(53).y + 8}; });
			context.getInput().setCursorPos(at[0] * 3, at[1] * 3); context.waitTicks(3); context.takeScreenshot("d1-rarities");
			context.getInput().setCursorPos(at[2] * 3, at[3] * 3); context.waitTicks(3); context.takeScreenshot("d2-long");
			context.getInput().scroll(-3); context.waitTicks(3); context.takeScreenshot("d3-long-scrolled");
			close(context);
			// description boxes for made-up items of different kinds and families
			String[][] it = {
				{"golden_hoe", "\u00A7fRookie Wheat Hoe", "\u00A77Farming Fortune: \u00A7a+5", "", "\u00A7f\u00A7lCOMMON HOE"},
				{"iron_sword", "\u00A7aSpider Test Sword", "\u00A77Damage: \u00A7c+30", "\u00A77Strength: \u00A7c+20", "\u00A77Crit Chance: \u00A7c+5%", "\u00A77Crit Damage: \u00A7c+25%", "", "\u00A7a\u00A7lUNCOMMON SWORD"},
				{"fishing_rod", "\u00A79Rod of the Sea", "\u00A77Damage: \u00A7c+60", "\u00A77Fishing Speed: \u00A7a+40", "\u00A77Sea Creature Chance: \u00A7c+2%", "", "\u00A79Angler V, Lure VI, Magnet VI", "\u00A79Spiked Hook V", "", "\u00A79\u00A7lRARE FISHING ROD"},
				{"diamond_pickaxe", "\u00A75Titanium Test Pickaxe", "\u00A77Breaking Power: \u00A7a6", "\u00A77Damage: \u00A7c+55", "\u00A77Mining Speed: \u00A7a+310", "\u00A77Mining Fortune: \u00A7a+45", "", "\u00A76Ability: Speed Burst \u00A7e\u00A7lRIGHT CLICK", "\u00A77Grants extra Mining Speed for", "\u00A7a15s\u00A77.", "\u00A78Cooldown: \u00A7a120s", "", "\u00A75\u00A7lEPIC PICKAXE"},
				{"diamond_sword", "\u00A76Sword of the Test End", "\u00A77Gear Score: \u00A7d420", "\u00A77Damage: \u00A7c+150", "\u00A77Strength: \u00A7c+110", "\u00A77Crit Damage: \u00A7c+50%", "\u00A77Intelligence: \u00A7a+80", "", "\u00A79Critical VI, Cubism V, First Strike IV", "\u00A79Giant Killer VI, Looting IV, Sharpness VI", "", "\u00A76Ability: Test Jump \u00A7e\u00A7lRIGHT CLICK", "\u00A77Moves you \u00A7a8 blocks \u00A77ahead and", "\u00A77gives \u00A7a+50 Speed \u00A77for \u00A7a3 seconds\u00A77.", "\u00A78Mana Cost: \u00A7350", "", "\u00A78This item can be reforged!", "\u00A76\u00A7lLEGENDARY SWORD"},
				{"golden_chestplate", "\u00A7dSuperior Test Dragon Chestplate", "\u00A77Gear Score: \u00A7d780", "\u00A77Health: \u00A7a+210", "\u00A77Defense: \u00A7a+170", "\u00A77Speed: \u00A7a+3", "\u00A77Strength: \u00A7c+10", "\u00A77Crit Chance: \u00A7c+2%", "\u00A77Magic Find: \u00A7b+4", "\u00A77Intelligence: \u00A7a+25", "", "\u00A79Growth VI, Protection VI, Rejuvenate V", "", "\u00A76Full Set Bonus: Test Blood (0/4)", "\u00A77Most of your stats are increased", "\u00A77by \u00A7a5% \u00A77while you wear all four pieces.", "", "\u00A7d\u00A7lMYTHIC DUNGEON CHESTPLATE"},
				{"player_head", "\u00A77[Lvl 100] \u00A7bTest Fairy", "\u00A78Combat Pet", "", "\u00A77Magic Find: \u00A7b+15", "\u00A77Speed: \u00A7a+20", "", "\u00A76Kind Heart", "\u00A77Heals people near you a little", "\u00A77every few seconds.", "", "\u00A7b\u00A7lDIVINE"},
				{"bone","\u00A79Reaper Test Bone","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A79\u00A7lRARE SWORD"},
				{"blaze_rod","\u00A76Inferno Test Rod","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A76\u00A7lLEGENDARY SWORD"},
				{"trident","\u00A75Shark Test Trident","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A75\u00A7lEPIC SWORD"},
				{"pink_dye","\u00A7dFairy Test Wand","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A7d\u00A7lMYTHIC WAND"},
				{"spider_eye","\u00A76Tarantula Test Fang","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A76\u00A7lLEGENDARY SWORD"},
				{"nether_star","\u00A7dNecron Test Blade","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A7d\u00A7lMYTHIC SWORD"},
				{"ender_eye","\u00A7bVoid Test Eye","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A7b\u00A7lDIVINE ACCESSORY"},
				{"packed_ice","\u00A76Glacite Test Shard","\u00A77Damage: \u00A7c+240","\u00A77Strength: \u00A7c+120","\u00A77Crit Damage: \u00A7c+50%","","\u00A76Ability: Test Burst \u00A7e\u00A7lRIGHT CLICK","\u00A77Does something nice for a few","\u00A77seconds and then stops.","","\u00A76\u00A7lLEGENDARY SWORD"}};
			menu(context, world, "Backpack (1/18)", c -> { for (int i = 0; i < 54; i++) c.setItem(i, i < it.length ? item(it[i][0], it[i][1], java.util.Arrays.copyOfRange(it[i], 2, it[i].length)) : ItemStack.EMPTY); });
			for (int i = 0; i < it.length; i++) {
				final int n = i;
				int[] q = context.computeOnClient(mc -> { var s = ((MenuScreen) mc.gui.screen()).getMenu().getSlot(n); return new int[]{s.x + 8, s.y + 8}; });
				context.getInput().setCursorPos(q[0] * 3, q[1] * 3); context.waitTicks(4); context.takeScreenshot("e" + i + "-tip");
			}
			close(context);
			menu(context, world, "Mining Collections", MenuShots::collection);
			context.getInput().setCursorPos(700, 400); context.waitTicks(3);
			context.takeScreenshot("b5-collection"); close(context);

			experiments(context, world);

			// Smaller screen, and does clicking really move items?
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); mc.gui.setScreen(new InventoryScreen(mc.player)); });
			context.waitForScreen(BagScreen.class);
			context.waitTicks(3);
			context.takeScreenshot("b6-bag-scale4");
			context.getInput().setCursorPos((8 + 11) * 4, (30 + 11) * 4); context.waitTicks(2);
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(3);
			context.getInput().setCursorPos((8 + 24 * 3 + 11) * 4, (30 + 11) * 4); context.waitTicks(2);
			context.takeScreenshot("b7-carrying");
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(5);
			String moved = context.computeOnClient(mc -> mc.player.getInventory().getItem(9).isEmpty() + " " + mc.player.getInventory().getItem(12).getCount());
			if (!moved.endsWith(" 64")) throw new AssertionError("Moving an item: " + moved);
			context.setScreen(() -> null); context.waitTicks(3);
			String back = context.computeOnClient(mc -> mc.player.inventoryMenu.getSlot(9).x + "," + mc.player.inventoryMenu.getSlot(9).y);
			if (!back.equals("8,84")) throw new AssertionError("Slots should be back in place: " + back);
			for (String t : new String[]{"skills", "menu", "crafting", "collection"}) {
				menu(context, world, t.equals("skills") ? "Your Skills" : t.equals("menu") ? "SkyBlock Menu" : t.equals("crafting") ? "Craft Item" : "Mining Collections", c -> { switch (t) { case "skills" -> skills(c); case "menu" -> sbmenu(c); case "crafting" -> crafting(c); default -> collection(c); } });
				context.takeScreenshot("b8-scale4-" + t); close(context);
			}
			for (Skin s : Skin.values()) if (s.rank > 0) {
				context.runOnClient(mc -> Skin.use(s)); if (s.rank % 2 == 1) menu(context, world, "Your Skills", MenuShots::skills); else menu(context, world, "Craft Item", MenuShots::crafting);
				context.takeScreenshot("c1-rank" + s.rank); close(context);
			}
			context.runOnClient(mc -> Skin.use(Skin.WOOD));
			com.sakirablossom.sbpgui.Ranks.pretend = 5;
			context.setScreen(() -> new com.sakirablossom.sbpgui.ThemeScreen(null)); context.getInput().setCursorPos(20, 1000); context.waitTicks(4); context.takeScreenshot("c2-themes"); context.setScreen(() -> null);
			com.sakirablossom.sbpgui.Ranks.pretend = -1;
			context.getInput().setCursorPos(20, 1000);
			for (String t : new String[]{"LOOK", "BARS", "DUNGEONS", "FINDERS", "EXTRAS"}) {   // the five sections of the settings page
				context.runOnClient(mc -> SettingsScreen.testTab(t));
				context.setScreen(SettingsScreen::new); context.waitTicks(4); context.takeScreenshot("b9-settings-" + t.toLowerCase());
				String clash = context.computeOnClient(mc -> {      // no button may lie over another one
					var widgets = new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
					for (var w : mc.gui.screen().children()) if (w instanceof net.minecraft.client.gui.components.AbstractWidget a && a.visible) widgets.add(a);
					for (int a = 0; a < widgets.size(); a++) for (int b = a + 1; b < widgets.size(); b++) {
						var p = widgets.get(a); var q = widgets.get(b);
						if (p.getX() < q.getX() + q.getWidth() && q.getX() < p.getX() + p.getWidth() && p.getY() < q.getY() + q.getHeight() && q.getY() < p.getY() + p.getHeight()) return p.getX() + "," + p.getY() + " over " + q.getX() + "," + q.getY();
					}
					return "";
				});
				if (!clash.isEmpty()) throw new AssertionError("Buttons overlap in section " + t + ": " + clash);
				context.setScreen(() -> null);
			}
			// The settings page never grows: Done sits at the same height in every section, and a section with more than eight buttons has a second page.
			int[] doneAt = new int[2];
			for (int n = 0; n < 2; n++) {
				String section = n == 0 ? "LOOK" : "DUNGEONS";
				context.runOnClient(mc -> SettingsScreen.testTab(section));
				context.setScreen(SettingsScreen::new); context.waitTicks(3);
				doneAt[n] = context.computeOnClient(mc -> SettingsScreen.testButton(mc.gui.screen(), "Done"))[1];
				context.setScreen(() -> null);
			}
			if (doneAt[0] != doneAt[1]) throw new AssertionError("The settings page must have one size in every section, but Done sits at " + doneAt[0] + " in Look and at " + doneAt[1] + " in Dungeon");
			context.runOnClient(mc -> SettingsScreen.testTab("DUNGEONS"));
			context.setScreen(SettingsScreen::new); context.waitTicks(4);
			String dungeons = context.computeOnClient(mc -> SettingsScreen.testButtons(mc.gui.screen()));
			if (!press(context, "Page 1/2")) throw new AssertionError("No button for the second page of Dungeon: " + dungeons);
			dungeons += " + " + context.computeOnClient(mc -> SettingsScreen.testButtons(mc.gui.screen())); context.takeScreenshot("b9-settings-dungeons-2");
			for (String must : new String[]{"|S+ sign: On|", "|Dead tags: Hidden|", "|Livid: Off|"}) if (!dungeons.contains(must)) throw new AssertionError("The Dungeon section should have " + must + " but: " + dungeons);
			context.setScreen(() -> null);
			context.runOnClient(mc -> SettingsScreen.testTab("FINDERS"));
			context.setScreen(SettingsScreen::new); context.waitTicks(4);
			String finders = context.computeOnClient(mc -> SettingsScreen.testButtons(mc.gui.screen()));
			System.out.println("FINDERS PAGE 1 " + finders);
			for (String must : new String[]{"|Secrets: ", "|Mobs: ", "|Doors: ", "|Puzzles: ", "|Plants: ", "|Critters: ", "|Mining: ", "|Eggs: ", "|Page 1/2|", "|Done|"})
				if (!finders.contains(must)) throw new AssertionError("The first page of Finders should have " + must + " but: " + finders);
			if (finders.contains("|Markers: ") || finders.contains("|Experiments: ")) throw new AssertionError("The first page of Finders holds eight helpers and no more, but: " + finders);
			if (!press(context, "Page 1/2")) throw new AssertionError("No button for the second page of Finders");
			finders = context.computeOnClient(mc -> SettingsScreen.testButtons(mc.gui.screen()));
			System.out.println("FINDERS PAGE 2 " + finders);
			context.takeScreenshot("b9-settings-finders-2");
			for (String must : new String[]{"|Experiments: ", "|Look: ", "|Markers: ", "|Page 2/2|", "|Done|"})
				if (!finders.contains(must)) throw new AssertionError("The second page of Finders should have " + must + " but: " + finders);
			if (finders.contains("|Secrets: ")) throw new AssertionError("The second page of Finders still shows the first, but: " + finders);
			// With the QOL mod installed (the pack check) its Fetchur helper has its switch here, and the switch works.
			String riddle = finders.contains("|Fetchur's riddle: Off|") ? "Off" : finders.contains("|Fetchur's riddle: Answered|") ? "Answered" : "";
			if (!riddle.isEmpty()) {
				String other = riddle.equals("Off") ? "Answered" : "Off";
				press(context, "Fetchur's riddle: " + riddle);
				finders = context.computeOnClient(mc -> SettingsScreen.testButtons(mc.gui.screen()));
				System.out.println("FINDERS FETCHUR " + finders);
				if (!finders.contains("|Fetchur's riddle: " + other + "|")) throw new AssertionError("A click on the Fetchur switch in Finders should turn it to " + other + ", but: " + finders);
				press(context, "Fetchur's riddle: " + other);
			} else System.out.println("FINDERS FETCHUR no switch (the QOL mod is not installed here)");
			context.setScreen(() -> null);
			context.runOnClient(mc -> SettingsScreen.testTab("FINDERS"));
			// The quest book's one switch in Extras: it opens the question about the roads.
			if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyblock-progression-chart")) {
				context.runOnClient(mc -> SettingsScreen.testTab("EXTRAS"));
				context.setScreen(SettingsScreen::new); context.waitTicks(4);
				String extras = context.computeOnClient(mc -> SettingsScreen.testButtons(mc.gui.screen())); context.takeScreenshot("b9-settings-extras");
				if (!press(context, "Help map roads: Off")) throw new AssertionError("Extras should have the switch for the roads: " + extras);
				context.waitTicks(4);
				String asks = context.computeOnClient(mc -> mc.gui.screen() == null ? "no page" : mc.gui.screen().getClass().getSimpleName()); context.takeScreenshot("b9-settings-roads");
				System.out.println("EXTRAS " + extras + " roads button opens " + asks);
				if (!asks.contains("Roads")) throw new AssertionError("A click on Help map roads should open the question, but: " + asks);
				context.setScreen(() -> null);
			}
			// With the other Skyblock Progression mods installed (the pack check), their buttons in Extras must really open their pages.
			for (String other : new String[]{"QOL", "Optimizations"}) {
				context.runOnClient(mc -> SettingsScreen.testTab("EXTRAS"));
				context.setScreen(SettingsScreen::new); context.waitTicks(4);
				int[] button = context.computeOnClient(mc -> SettingsScreen.testButton(mc.gui.screen(), other + " settings"));
				if (button.length == 0) { System.out.println("OTHER SETTINGS " + other + ": no button (that mod is not installed here)"); context.setScreen(() -> null); continue; }
				double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());   // not always 3 here: the page of themes before this is drawn at another size
				context.getInput().setCursorPos(button[0] * scale, button[1] * scale); context.waitTicks(2);
				System.out.println("OTHER SETTINGS " + other + " before: button " + button[0] + "," + button[1] + " " + context.computeOnClient(mc -> SettingsScreen.testWhere(mc)));
				context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
				for (int t = 0; t < 8; t++) { System.out.println("OTHER SETTINGS " + other + " tick " + t + ": " + context.computeOnClient(mc -> SettingsScreen.testWhere(mc))); context.waitTicks(1); }
				String opened = context.computeOnClient(mc -> (mc.gui.screen() == null ? "no page" : mc.gui.screen().getClass().getSimpleName() + " '" + mc.gui.screen().getTitle().getString() + "'") + " fallbacks " + SettingsScreen.testFallbacks);
				System.out.println("OTHER SETTINGS " + other + ": " + opened);
				context.getInput().setCursorPos(20, 1000); context.waitTicks(2);
				context.takeScreenshot("b9-extras-opens-" + other.toLowerCase());
				if (!opened.contains("Skyblock Progression " + other + "'")) throw new AssertionError("The " + other + " settings button in Extras should open that mod's page, but: " + opened);
				if (!opened.endsWith("fallbacks 0")) throw new AssertionError("The " + other + " page only opened through its command: " + opened);
				context.setScreen(() -> null);
			}
			context.runOnClient(mc -> SettingsScreen.testTab("LOOK"));
			// Turned off: the normal inventory comes back.
			context.runOnClient(mc -> { GuiMod.config().enabled = false; mc.gui.setScreen(new InventoryScreen(mc.player)); });
			context.waitForScreen(InventoryScreen.class); context.waitTicks(3);
			context.takeScreenshot("b9-turned-off");
			context.setScreen(() -> null);
			context.runOnClient(mc -> { GuiMod.config().enabled = true; mc.options.guiScale().set(3); mc.resizeGui(); GuiMod.config().storeWindow = true; Skin.use(Skin.BLOSSOM); });
			cards(context, world); storage(context, world);
			sacks(context, world);
			GuiMod.pretend = false;
		}
	}
}
