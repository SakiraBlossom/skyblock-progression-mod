package com.sakirablossom.sbpchart.test;

import com.sakirablossom.sbpchart.ChartMod;
import com.sakirablossom.sbpchart.ChartScreen;
import com.sakirablossom.sbpchart.Skin;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;

/** Writes a made-up tracker file, opens the quest book in the real game and takes pictures. */
public final class ChartShots implements FabricClientGameTest {
	private static void open(ClientGameTestContext c, String step, String stage) {
		c.runOnClient(mc -> { ChartMod.open(); ((ChartScreen) mc.gui.screen()).show(step, stage); });
		c.waitTicks(4);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			open(context, null, null);
			context.takeScreenshot("1-fresh");
			context.setScreen(() -> null);
			try {
				var in = ChartMod.class.getResourceAsStream("/chart.json");
				var all = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject().getAsJsonArray("stages");
				StringBuilder ids = new StringBuilder();
				int n = 0;
				for (var s : all) for (var st : s.getAsJsonObject().getAsJsonArray("steps")) { String id = st.getAsJsonObject().get("id").getAsString(); if (id.startsWith("start:") && !id.contains("rookie-pickaxe") || id.startsWith("hub:") && ++n < 50 || id.matches("(f1|m1|s1|d1|w1):.*") && ++n % 3 != 0) ids.append(ids.isEmpty() ? "" : ",").append('"').append(id).append('"'); }
				Files.writeString(FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression.json"), "{\"token\":\"\",\"profiles\":{\"a\":{\"cute\":\"Grapes\",\"sent\":[],\"queue\":[" + ids + "]},\"b\":{\"cute\":\"Lemon\",\"sent\":[],\"queue\":[]}}}");
			} catch (java.io.IOException e) { throw new AssertionError(e); }
			open(context, null, null);
			context.takeScreenshot("2-next-and-tree");
			System.out.println("RANK " + ChartMod.rank() + " NEXT " + ChartMod.next());
			open(context, null, "m2");
			context.takeScreenshot("3-stage");
			open(context, "m3:enter-the-crystal-hollows", "m3");
			context.takeScreenshot("4-step");
			context.runOnClient(mc -> { Skin.use(Skin.STORYBOOK); ((ChartScreen) mc.gui.screen()).show("start:library-card-librarian", null); });
			context.getInput().setCursorPos(400, 36); context.waitTicks(1); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4);
			context.takeScreenshot("5-quests-storybook");
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); Skin.use(Skin.CRYSTAL); ((ChartScreen) mc.gui.screen()).show(null, null); });
			context.waitTicks(4);
			context.takeScreenshot("6-scale4");
			context.setScreen(() -> null);
			// the petal trail around a wall
			context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); });
			world.getServer().runCommand("/tp @a 14 -60 -80 180 25");
			world.getServer().runCommand("/fill 6 -60 -88 18 -57 -88 minecraft:stone_bricks");
			world.getServer().runCommand("/fill 12 -60 -104 26 -57 -104 minecraft:oak_planks");
			context.runOnClient(mc -> ChartMod.testGuide("w2:none", ""));
			context.runOnClient(mc -> ChartMod.testGuide("start:rogue-sword", ""));
			world.getServer().runCommand("/setblock 14 -60 -114 minecraft:cherry_log");
			context.runOnClient(mc -> ChartMod.testGuide("start:buy-a-rookie-pickaxe", "Hub"));
			context.waitTicks(110);
			context.takeScreenshot("7-trail");
			context.runOnClient(mc -> { Skin.use(Skin.BLOSSOM); ChartMod.testMap("", null, 1); });
			context.waitTicks(4); context.takeScreenshot("8-map-hub");
			// a click on an area opens the list of its people, from A to Z; the wheel scrolls it; a click on a name shows the person; another click on the area closes it
			String[] seen = new String[5];
			int[] spot = context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.MapScreen) mc.gui.screen()).testArea("hub"));
			click(context, spot); seen[0] = open(context); context.takeScreenshot("8-map-people");
			int[] box = context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.MapScreen) mc.gui.screen()).testPeople());
			context.runOnClient(mc -> mc.gui.screen().mouseScrolled(box[0] + 20, box[1] + 20, 0, -3)); context.waitTicks(2); seen[1] = open(context);
			click(context, new int[]{box[0] + 30, box[1] + 18}); seen[2] = open(context); context.takeScreenshot("8-map-person");
			click(context, context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.MapScreen) mc.gui.screen()).testArea("barn"))); seen[3] = open(context); context.takeScreenshot("8-map-people-barn");
			click(context, context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.MapScreen) mc.gui.screen()).testArea("barn"))); seen[4] = open(context);
			String all = String.join(" || ", seen); System.out.println("PEOPLE " + all);
			if (!seen[0].startsWith("Hub 119: Agnes, Alchemist, Alcina | Hub | scroll 0/") || !seen[1].contains("| scroll 66/") || seen[2].endsWith("nobody") || !seen[3].startsWith("The Barn 3: ") || !seen[3].contains("| The Barn |") || !seen[4].startsWith("closed | The Barn")) throw new AssertionError("The list of people on the map: " + all);
			context.runOnClient(mc -> ChartMod.testMap("hub", "Fisherwoman Enid", 2.6)); context.waitTicks(4); context.takeScreenshot("9-map-zoom");
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); Skin.use(Skin.AMETHYST); ChartMod.testMap("rift", null, 1); }); context.waitTicks(4); context.takeScreenshot("9-map-rift-scale4");
			context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); Skin.use(Skin.WOOD); ChartMod.open(); });
			context.getInput().setCursorPos(1160, 440); context.waitTicks(4); context.takeScreenshot("9-peek");
			context.getInput().holdMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(1); for (int i = 1; i <= 6; i++) { context.getInput().setCursorPos(1160 + i * 15, 440 + i * 8); context.waitTicks(1); } context.getInput().releaseMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(3);
			context.takeScreenshot("9-after-drag");
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4); context.takeScreenshot("9-after-click");
			context.setScreen(() -> null);
			// both mods together: track a step with a real click, then look at the box while playing and in the inventory
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.GuiMod.pretend = true; com.sakirablossom.sbpgui.Side.area = "Village"; com.sakirablossom.sbpgui.Side.purse = "12,480"; ChartMod.testGuide("start:buy-a-rookie-pickaxe", "Hub"); });
			context.waitTicks(10); context.takeScreenshot("a-goal-before");
			String step = "m3:enter-the-crystal-hollows";
			open(context, step, "m3"); context.waitTicks(3); context.takeScreenshot("a-goal-step");
			int[] at = context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testButton("Track this"));
			context.getInput().setCursorPos(at[0] * 3, at[1] * 3); context.waitTicks(2); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(3); context.takeScreenshot("a-goal-tracked");
			Object now = context.computeOnClient(mc -> ChartMod.next());
			System.out.println("TRACKED " + now);
			context.setScreen(() -> null); context.waitTicks(10); context.takeScreenshot("a-goal-playing"); context.runOnClient(mc -> com.sakirablossom.sbpgui.GuiMod.config().quest = com.sakirablossom.sbpgui.Config.Quest.BAR); context.waitTicks(4); context.takeScreenshot("a-goal-bar"); context.runOnClient(mc -> com.sakirablossom.sbpgui.GuiMod.config().quest = com.sakirablossom.sbpgui.Config.Quest.BOX);
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(10); context.takeScreenshot("a-goal-bag");
			// a click on the box opens the quest book at the page of the step you follow
			context.getInput().setCursorPos((640 - 67) * 3, (360 - 18) * 3); context.waitTicks(3); context.takeScreenshot("a-goal-bag-hover");
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(5); context.takeScreenshot("a-goal-opened");
			String shown = context.computeOnClient(mc -> mc.gui.screen() instanceof ChartScreen c ? c.testStep() : "not the quest book");
			if (!shown.equals(step)) throw new AssertionError("The box should open the step you follow, but: " + shown);
			context.setScreen(() -> null);
			// a quest without coordinates in its text: the map knows where the person stands
			context.runOnClient(mc -> ChartMod.testGuide("start:fishing-tutorial-fisherwoman-enid", "Hub")); world.getServer().runCommand("/tp @a 41 -60 -45 0 20"); context.waitTicks(60); context.takeScreenshot("a-goal-npc");
			// the way up and down: a ladder, a drop, and a straight line where nothing leads up
			for (String c : new String[]{"fill 30 -60 -80 40 -53 -80 minecraft:stone", "fill 41 -60 -80 41 -53 -80 minecraft:ladder[facing=east]", "tp @a 48 -60 -80 90 -20"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20);
			String ladder = context.computeOnClient(mc -> ChartMod.testWay(32, -52, -80)), sky = context.computeOnClient(mc -> ChartMod.testWay(44, -46, -80));
			System.out.println("WAY ladder: " + ladder); System.out.println("WAY into the sky: " + sky);
			if (!ladder.contains(", reached")) throw new AssertionError("A ladder should be a way: " + ladder);
			if (!sky.contains("not reached") || !sky.contains("end 0.0 from the goal")) throw new AssertionError("With no way up, a straight line should lead to the goal: " + sky);
			context.runOnClient(mc -> { ChartMod.testArea("Hub"); ChartMod.testGo(32, -52, -80); }); context.waitTicks(70); context.takeScreenshot("c-way-ladder");
			context.runOnClient(mc -> ChartMod.testGo(42, -48, -84)); context.waitTicks(70); context.takeScreenshot("c-way-line");
			world.getServer().runCommand("/tp @a 34 -52 -80 180 30"); context.waitTicks(10);
			String drop = context.computeOnClient(mc -> ChartMod.testWay(34, -60, -90)), distant = context.computeOnClient(mc -> ChartMod.testWay(34, 40, 400));
			System.out.println("WAY down: " + drop); System.out.println("WAY to a place far away: " + distant);
			if (!drop.contains(", reached")) throw new AssertionError("Down from a wall should be a way: " + drop);
			context.runOnClient(mc -> ChartMod.testGo(34, -60, -90)); context.waitTicks(50); context.takeScreenshot("c-way-down");
			// the recipe book asks for the way to a seller, the way another mod does
			context.runOnClient(mc -> { ChartMod.testStop(); net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypoints("skyblock-progression:lead", java.util.function.Consumer.class).forEach(c -> c.accept(new Object[]{"Weaponsmith", "Hub", 34.0, -60.0, -98.0})); }); context.waitTicks(60); context.takeScreenshot("c-way-seller");
			context.runOnClient(mc -> ChartMod.testStop());
			// the fairy souls: a checklist in the book, and the way from one to the next
			String souls = "hub:fairy-souls-hub", at0 = context.computeOnClient(mc -> ChartMod.testSouls(souls, "Hub", -9, 74, -160));
			System.out.println("SOULS " + at0);
			if (!at0.startsWith("0/81 | next hub:-11,73,-164 | 81 in ") || !at0.endsWith(" | go to ")) throw new AssertionError("The first soul near the coal mine: " + at0);
			int length = Integer.parseInt(at0.replaceAll(".* in (\\d+) .*", "$1"));
			if (length > 4500) throw new AssertionError("The round through all 81 souls is too long: " + length);
			String away = context.computeOnClient(mc -> ChartMod.testSouls("hub:fairy-souls-combat", "Hub", 0, 70, 0));
			if (!away.startsWith("0/60 | next none | 0 in 0 | go to Spider's Den")) throw new AssertionError("Souls of another island: " + away);
			context.runOnClient(mc -> ChartMod.testGuide(souls, "Hub"));
			world.getServer().runCommand("/forceload add -48 -208 31 -144"); context.waitTicks(20);
			for (String c : new String[]{"fill -40 73 -200 -11 73 -150 minecraft:stone", "fill -10 73 -200 20 73 -150 minecraft:stone", "setblock -11 74 -164 minecraft:amethyst_block"}) world.getServer().runCommand("/" + c);
			world.getServer().runCommand("/tp @a -9.5 74 -158.5 180 10"); context.waitTicks(60); context.takeScreenshot("b-soul-near");
			String beside = context.computeOnClient(mc -> String.valueOf(ChartMod.tracked()));
			System.out.println("SOULS beside " + beside);
			if (!beside.matches("Souls 0/81: \\d blocks.*")) throw new AssertionError("After a warp the soul beside you should come first: " + beside);
			context.runOnClient(mc -> ChartMod.testSoulChat("\u00A7d\u00A7lSOUL! \u00A7fYou found a \u00A7dFairy Soul\u00A7f!")); context.waitTicks(40); context.takeScreenshot("b-soul-next");
			String then = context.computeOnClient(mc -> String.valueOf(ChartMod.tracked()));
			System.out.println("SOULS then " + then);
			if (!then.matches("Souls 1/81: \\d+ blocks.*")) throw new AssertionError("After one soul the way should lead to the next: " + then);
			open(context, souls, null); context.waitTicks(3); context.takeScreenshot("b-soul-list");
			int[] skip = context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testButton("Skip this"));
			context.getInput().setCursorPos(skip[0] * 3, skip[1] * 3); context.waitTicks(2); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(35);
			context.getInput().setCursorPos(1300, 500); context.waitTicks(2); context.getInput().scroll(-6); context.waitTicks(4); context.takeScreenshot("b-soul-list-scrolled");
			context.setScreen(() -> null); context.waitTicks(5);
			String skipped = context.computeOnClient(mc -> String.valueOf(ChartMod.tracked()));
			System.out.println("SOULS skipped " + skipped);
			if (skipped.equals(then) || !skipped.startsWith("Souls 1/81: ")) throw new AssertionError("Skip should lead to another soul: " + then + " -> " + skipped);
			open(context, "hub:fairy-souls-misc", null); context.waitTicks(3); context.takeScreenshot("b-soul-list-words"); context.setScreen(() -> null);
			System.out.println("PLACES " + context.computeOnClient(mc -> ChartMod.testPlaces()));
			context.setScreen(() -> null);
			if (!String.valueOf(now).toLowerCase().contains("crystal hollows")) throw new AssertionError("Tracking did not work: " + now);
			com.sakirablossom.sbpgui.GuiMod.pretend = false;
		}
	}

	private static void click(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext context, int[] at) {
		double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(at[0] * scale, at[1] * scale); context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(3);
	}
	private static String open(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext context) { return context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.MapScreen) mc.gui.screen()).testOpen()); }
}
