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
				Files.writeString(FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression.json"), "{\"token\":\"\",\"profiles\":{\"a\":{\"cute\":\"Grapes\",\"sent\":[" + ids + "],\"queue\":[]},\"b\":{\"cute\":\"Lemon\",\"sent\":[],\"queue\":[]}}}");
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
			System.out.println("PLACES " + context.computeOnClient(mc -> ChartMod.testPlaces()));
			context.setScreen(() -> null);
			if (!String.valueOf(now).toLowerCase().contains("crystal hollows")) throw new AssertionError("Tracking did not work: " + now);
			com.sakirablossom.sbpgui.GuiMod.pretend = false;
		}
	}
}
