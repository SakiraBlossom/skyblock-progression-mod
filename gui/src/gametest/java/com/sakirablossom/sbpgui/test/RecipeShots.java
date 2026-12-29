package com.sakirablossom.sbpgui.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.sakirablossom.sbpgui.GuiMod;
import com.sakirablossom.sbpgui.MenuScreen;
import com.sakirablossom.sbpgui.RecipeBook;
import com.sakirablossom.sbpgui.Recipes;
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

/** The recipe book: the window beside the crafting grid, the pale recipe in the grid, and the open book. */
public final class RecipeShots implements FabricClientGameTest {
	private static ItemStack item(String id, String name) { ItemStack st = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id))); st.set(DataComponents.CUSTOM_NAME, Component.literal(name)); return st; }

	private static void crafting(ClientGameTestContext context, TestSingleplayerContext world, boolean filled) {
		world.getServer().runOnServer(server -> {
			SimpleContainer c = new SimpleContainer(54);
			for (int i = 0; i < 54; i++) c.setItem(i, item("black_stained_glass_pane", " "));
			for (int i : new int[]{10, 11, 12, 19, 20, 21, 28, 29, 30, 23}) c.setItem(i, ItemStack.EMPTY);
			if (filled) { ItemStack cob = item("cobblestone", "Cobblestone"); cob.setCount(10); c.setItem(10, cob); ItemStack few = cob.copy(); few.setCount(4); c.setItem(11, few); c.setItem(20, item("stick", "Stick")); }
			c.setItem(16, item("iron_block", "\u00A7aEnchanted Iron")); c.setItem(25, item("coal", "\u00A7aEnchanted Coal")); c.setItem(34, item("wheat", "\u00A7aEnchanted Bread"));
			c.setItem(26, item("book", "\u00A7aMore Crafts")); c.setItem(48, item("arrow", "\u00A7aGo Back")); c.setItem(49, item("barrier", "\u00A7cClose"));
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, c), Component.literal("Craft Item")));
		});
		context.waitForScreen(MenuScreen.class); context.waitTicks(8);
	}
	private static void click(ClientGameTestContext context, int[] at, int button, int scale) {
		if (at == null) throw new AssertionError("Nothing there to click on");
		context.getInput().setCursorPos(at[0] * scale, at[1] * scale); context.waitTicks(2); context.getInput().pressMouse(button); context.waitTicks(4);
	}

	/** Stands in for the chart mod, which leads you to a seller. */
	public static void lead(Object[] to) { led = to[0] + ", " + to[1] + ", " + to[2] + " " + to[3] + " " + to[4]; }
	private static String led = "";

	@Override
	public void runTest(ClientGameTestContext context) {
		if (Only.not("recipes")) return;
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			for (String c : new String[]{"/gamemode survival @a", "/item replace entity @a hotbar.0 with diamond_sword", "/item replace entity @a inventory.0 with cobblestone[custom_data={id:\"COBBLESTONE\"}] 64", "/item replace entity @a inventory.1 with cobblestone[custom_data={id:\"COBBLESTONE\"}] 32",
				"/item replace entity @a inventory.2 with wooden_pickaxe[custom_data={id:\"WOOD_PICKAXE\"}]", "/item replace entity @a inventory.3 with ender_eye[custom_data={id:\"ENCHANTED_EYE_OF_ENDER\"},custom_name=\"Enchanted Eye of Ender\"] 16",
				"/item replace entity @a inventory.4 with diamond[custom_data={id:\"ENCHANTED_DIAMOND\"},custom_name=\"Enchanted Diamond\"] 3"}) world.getServer().runCommand(c);
			GuiMod.pretend = true;
			context.runOnClient(mc -> { Skin.use(Skin.BLOSSOM); GuiMod.config().recipes = true; Recipes.testReady(); });
			for (int i = 0; i < 100 && !context.computeOnClient(mc -> Recipes.testReady()); i++) context.waitTicks(5);
			String all = context.computeOnClient(mc -> Recipes.testAll());
			System.out.println("RECIPES " + all);
			if (!all.matches("8\\d\\d\\d items, 5\\d\\d\\d with a way, 0 can't be shown, .*unknown pictures \\[\\]")) throw new AssertionError("The items of the recipe book: " + all);
			String find = context.computeOnClient(mc -> Recipes.testFind("aspect of the", "ALL", false) + " / " + Recipes.testFind("cobblestone minion", "MINIONS", false) + " / " + Recipes.testFind("", "ALL", true));
			System.out.println("RECIPES find " + find);
			if (!find.contains("Aspect of the End") || !find.contains("[Cobblestone Minion I, Cobblestone Minion II, Cobblestone Minion III")) throw new AssertionError("Search in the recipe book: " + find);
			context.runOnClient(mc -> Recipes.testFind("", "ALL", false));

			// the window beside the grid, a click on an item, and its pale recipe
			context.waitTicks(20); crafting(context, world, false); context.waitTicks(30); context.takeScreenshot("r0-window");
			String window = context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testRecipes());
			System.out.println("RECIPES window " + window);
			if (window.equals("no window")) throw new AssertionError("There should be room for the recipe window");
			context.runOnClient(mc -> Recipes.testFind("cobblestone minion", "ALL", false)); context.waitTicks(4);
			click(context, context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testRecipe("COBBLESTONE_GENERATOR_1")), InputConstants.MOUSE_BUTTON_LEFT, 3);
			String chose = context.computeOnClient(mc -> mc.gui.screen() instanceof MenuScreen m ? m.testRecipes() : String.valueOf(mc.gui.screen()));
			if (!chose.endsWith("chosen COBBLESTONE_GENERATOR_1")) throw new AssertionError("One left click in the window only chooses a recipe, but: " + chose);
			context.takeScreenshot("r1-chosen"); context.getInput().setCursorPos(20, 1000); context.waitTicks(4); context.takeScreenshot("r1-chosen-no-tip");
			context.runOnClient(mc -> mc.player.closeContainer()); context.waitTicks(4); crafting(context, world, true); context.waitTicks(4); context.takeScreenshot("r2-half-filled");

			// a second click opens the book; an ingredient leads to its page and back again; closing it brings the crafting menu back
			click(context, context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testRecipe("COBBLESTONE_GENERATOR_1")), InputConstants.MOUSE_BUTTON_LEFT, 3);
			context.waitForScreen(RecipeBook.class); context.getInput().setCursorPos(1000, 1060); context.waitTicks(20); context.takeScreenshot("r3-book");
			click(context, context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testSpot("part COBBLESTONE")), InputConstants.MOUSE_BUTTON_LEFT, 3); context.getInput().setCursorPos(1000, 1060); context.waitTicks(10); context.takeScreenshot("r4-ingredient");
			String at = context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testItem());
			if (!at.equals("COBBLESTONE")) throw new AssertionError("A click on an ingredient should open its page, but: " + at);
			context.getInput().pressKey(InputConstants.KEY_BACKSPACE); context.waitTicks(4);
			at = context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testItem());
			if (!at.equals("COBBLESTONE_GENERATOR_1")) throw new AssertionError("Backspace should go back, but: " + at);
			click(context, context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testSpot("part COBBLESTONE")), InputConstants.MOUSE_BUTTON_LEFT, 3);
			click(context, new int[]{333, 353}, InputConstants.MOUSE_BUTTON_RIGHT, 3);
			at = context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testItem());
			if (!at.equals("COBBLESTONE")) throw new AssertionError("A right click beside everything should do nothing, but: " + at);
			click(context, new int[]{333, 353}, RecipeBook.SIDE, 3);
			at = context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testItem());
			if (!at.equals("COBBLESTONE_GENERATOR_1")) throw new AssertionError("The side button of the mouse should go back, but: " + at);
			context.runOnClient(mc -> Recipes.testFind("", "WEAPONS", false));
			String[] pages = {"ASPECT_OF_THE_END", "ENCHANTED_DIAMOND", "PERFECT_JADE_GEM", "MOSQUITO;4", "SHARPNESS;5", "ROGUE_SWORD", "HYPERION", "SUMMONING_EYE"};
			for (String id : pages) {
				context.runOnClient(mc -> RecipeBook.testOpen(id)); context.waitTicks(id.equals(pages[0]) ? 30 : 8); context.takeScreenshot("r5-page-" + id.toLowerCase().replace(';', '-'));
				at = context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testItem());
				if (!at.equals(id)) throw new AssertionError("The page of " + id + " should be open, but: " + at);
			}
			context.runOnClient(mc -> RecipeBook.testOpen("ROGUE_SWORD")); context.waitTicks(4);
			click(context, context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testSpot("Lead me")), InputConstants.MOUSE_BUTTON_LEFT, 3);
			System.out.println("RECIPES lead " + led);
			boolean real = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyblock-progression-chart"); // in the check with all our mods the chart mod answers itself
			if (!real && !led.equals("Weaponsmith, Hub, -51.0 69.0 -86.0") || context.computeOnClient(mc -> mc.gui.screen() != null)) throw new AssertionError("'Lead me' should close the book and lead to the Weaponsmith, but: " + led);
			crafting(context, world, true);
			context.runOnClient(mc -> { RecipeBook.testOpen("ENCHANTED_DIAMOND"); ((RecipeBook) mc.gui.screen()).testScroll(150); }); context.waitTicks(8); context.takeScreenshot("r6-scrolled");
			click(context, context.computeOnClient(mc -> ((RecipeBook) mc.gui.screen()).testSpot("Show in my grid")), InputConstants.MOUSE_BUTTON_LEFT, 3); context.waitTicks(8); context.getInput().setCursorPos(20, 1000); context.waitTicks(4);
			if (!context.computeOnClient(mc -> mc.gui.screen() instanceof MenuScreen m && m.testRecipes().contains("ENCHANTED_DIAMOND"))) throw new AssertionError("'Show in my grid' should bring the crafting menu back with the recipe");
			context.takeScreenshot("r7-back-in-the-grid");
			click(context, context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testRecipe("")), InputConstants.MOUSE_BUTTON_LEFT, 3);
			String none = context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testRecipes());
			if (!none.endsWith("chosen none")) throw new AssertionError("The cross should take the recipe off the grid, but: " + none);
			click(context, context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).testRecipe("ASPECT_OF_THE_END")), InputConstants.MOUSE_BUTTON_LEFT, 3);
			context.runOnClient(mc -> mc.player.closeContainer()); context.waitTicks(4);

			// other themes, a small screen (no room for the window: the button opens the book), and the key over an item in the inventory
			for (Skin s : new Skin[]{Skin.WOOD, Skin.STORYBOOK, Skin.NIGHT}) { context.runOnClient(mc -> { Skin.use(s); Recipes.testFind("", "ACCESSORIES", false); }); crafting(context, world, false); context.getInput().setCursorPos(20, 1000); context.waitTicks(20); context.takeScreenshot("r8-" + s.label.toLowerCase().replace(' ', '-')); context.runOnClient(mc -> mc.player.closeContainer()); context.waitTicks(4); }
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); Recipes.testFind("", "ALL", false); }); crafting(context, world, false); context.takeScreenshot("r9-scale4");
			context.runOnClient(mc -> RecipeBook.testOpen("ASPECT_OF_THE_END")); context.waitTicks(10); context.takeScreenshot("r9-scale4-book");
			context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); mc.gui.screen().onClose(); }); context.waitTicks(4); context.runOnClient(mc -> mc.player.closeContainer()); context.waitTicks(4);
			context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(6);
			int[] eye = context.computeOnClient(mc -> { for (var s : mc.player.containerMenu.slots) if (Recipes.testId(s.getItem()).equals("ENCHANTED_EYE_OF_ENDER")) return new int[]{s.x + 8, s.y + 8}; return null; });
			context.getInput().setCursorPos(eye[0] * 3, eye[1] * 3); context.waitTicks(3); context.getInput().pressKey(InputConstants.KEY_R); context.waitTicks(8); context.getInput().setCursorPos(1000, 1060); context.waitTicks(4); context.takeScreenshot("r10-key");
			at = context.computeOnClient(mc -> mc.gui.screen() instanceof RecipeBook b ? b.testItem() : "no book");
			if (!at.equals("ENCHANTED_EYE_OF_ENDER")) throw new AssertionError("The recipe key over an item: " + at);
			context.setScreen(() -> null);
		}
	}
}
