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
			// the tree: closer with a click, details with the next one, then over the whole screen with search, and the goal you track
			StringBuilder tour = new StringBuilder();
			context.getInput().setCursorPos(1900, 1070);
			context.waitTicks(15); context.takeScreenshot("tree-1-book"); context.runOnClient(mc -> ((ChartScreen) mc.gui.screen()).testAll()); context.waitTicks(25); context.takeScreenshot("tree-1-book-all"); context.runOnClient(mc -> ((ChartScreen) mc.gui.screen()).testLook(0, 250, .03f)); context.waitTicks(3); tour.append(view(context));
			click(context, coin(context, "m1")); context.waitTicks(15); context.takeScreenshot("tree-2-closer"); tour.append(" | ").append(view(context));
			click(context, coin(context, "m1")); tour.append(" | ").append(view(context));
			click(context, context.computeOnClient(mc -> new int[]{(int) (mc.getWindow().getGuiScaledWidth() * .5), 12}));
			tour.append(" | ").append(view(context));
			click(context, context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testButton("Full screen"))); context.waitTicks(4); tour.append(" | ").append(view(context));
			context.getInput().setCursorPos(1900, 1070); context.waitTicks(2); context.takeScreenshot("tree-3-full");
			click(context, coin(context, "m1:first-titanium-found")); context.waitTicks(15); context.takeScreenshot("tree-4-step"); tour.append(" | ").append(view(context));
			context.runOnClient(mc -> { ChartMod.testGuide("m1:do-fetchur-s-daily-request", ""); ((ChartScreen) mc.gui.screen()).show(null, null); });
			context.waitTicks(3); context.takeScreenshot("tree-5-goal");
			context.runOnClient(mc -> ((ChartScreen) mc.gui.screen()).testLook(200, 60, .3f)); context.waitTicks(3); context.takeScreenshot("tree-6-middle");
			context.runOnClient(mc -> ((ChartScreen) mc.gui.screen()).testAll()); context.waitTicks(25); context.takeScreenshot("tree-7-all");
			context.runOnClient(mc -> ((ChartScreen) mc.gui.screen()).testSearch("hyper", false)); context.waitTicks(3); context.takeScreenshot("tree-8-search");
			String first = context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testFound());
			click(context, context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testButton("found " + first))); context.waitTicks(15); tour.append(" | ").append(first).append(" -> ").append(view(context));
			context.takeScreenshot("tree-9-found");
			for (int scale : new int[]{2, 4}) {
				context.runOnClient(mc -> { mc.options.guiScale().set(scale); mc.resizeGui(); ((ChartScreen) mc.gui.screen()).show(null, null); ((ChartScreen) mc.gui.screen()).testSearch("", false); ((ChartScreen) mc.gui.screen()).testLook(0, 250, .03f); });
				context.waitTicks(4); context.takeScreenshot("tree-scale" + scale);
			}
			context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); });
			System.out.println("TREE " + context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testCoins()) + ", " + ChartScreen.testDraw / 1000 / Math.max(1, ChartScreen.testDraws) + " us per picture | " + tour);
			String way = tour.toString();
			if (!way.contains("book stage m1") || !way.contains("full step m1:first-titanium-found") || !way.contains(first + " -> ") || !way.endsWith("full step " + first)) throw new AssertionError("The tree does not go where you click: " + way);
			context.setScreen(() -> null);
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
			// the names of our keys must fit beside the buttons on Minecraft's Controls page
			String tooLong = context.computeOnClient(mc -> java.util.Arrays.stream(mc.options.keyMappings).filter(k -> k.getName().startsWith("key.skyblock-progression")).map(k -> net.minecraft.client.resources.language.I18n.get(k.getName())).filter(n -> n.startsWith("key.") || mc.font.width(n) > 150).collect(java.util.stream.Collectors.joining(", ")));
			if (!tooLong.isEmpty()) throw new AssertionError("Key names that are too long or missing: " + tooLong);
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
			// a search finds steps and quests alike, whichever tab is open
			context.setScreen(ChartScreen::new); context.waitTicks(3);
			String one = context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testSearch("fairy", true)); context.waitTicks(3); context.takeScreenshot("a-search-both");
			String two = context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testSearch("fairy", false)), none = context.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testSearch("qqqq", false));
			context.runOnClient(mc -> ((ChartScreen) mc.gui.screen()).testSearch("", false));
			System.out.println("SEARCH " + one + " || " + two + " || " + none);
			if (!one.matches("NPC quests \\((\\d+)\\) \\1 \\| Next steps \\((\\d+)\\) \\2") || !two.matches("Next steps \\((\\d+)\\) \\1 \\| NPC quests \\((\\d+)\\) \\2") || !none.equals(" 0")) throw new AssertionError("The search should show both: " + one + " || " + two + " || " + none);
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
			// the way up and down: a ladder, a drop, and no line through the air where nothing leads up
			for (String c : new String[]{"fill 30 -60 -80 40 -53 -80 minecraft:stone", "fill 41 -60 -80 41 -53 -80 minecraft:ladder[facing=east]", "tp @a 48 -60 -80 90 -20"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20);
			String ladder = context.computeOnClient(mc -> ChartMod.testWay(32, -52, -80)), sky = context.computeOnClient(mc -> ChartMod.testWay(44, -46, -80));
			System.out.println("WAY ladder: " + ladder); System.out.println("WAY into the sky: " + sky);
			if (!ladder.contains(", reached")) throw new AssertionError("A ladder should be a way: " + ladder);
			if (!sky.contains("not reached")) throw new AssertionError("Nothing leads into the sky: " + sky);
			context.runOnClient(mc -> { ChartMod.testArea("Hub"); ChartMod.testGo(32, -52, -80); }); context.waitTicks(70); context.takeScreenshot("c-way-ladder");
			context.runOnClient(mc -> ChartMod.testGo(42, -48, -84)); context.waitTicks(70); context.takeScreenshot("c-way-line");
			world.getServer().runCommand("/tp @a 34 -52 -80 180 30"); context.waitTicks(10);
			String drop = context.computeOnClient(mc -> ChartMod.testWay(34, -60, -90)), distant = context.computeOnClient(mc -> ChartMod.testWay(34, 40, 400));
			System.out.println("WAY down: " + drop); System.out.println("WAY to a place far away: " + distant);
			if (!drop.contains(", reached")) throw new AssertionError("Down from a wall should be a way: " + drop);
			context.runOnClient(mc -> ChartMod.testGo(34, -60, -90)); context.waitTicks(50); context.takeScreenshot("c-way-down");
			// a house: an open door with a carpet in it, a closed one, stairs of slabs, a lantern in the way, and a room above that nothing leads to. The line never goes through a block.
			for (String c : new String[]{"fill 20 -60 -72 32 -50 -62 minecraft:oak_planks hollow", "fill 21 -55 -71 31 -55 -63 minecraft:oak_planks", "fill 26 -60 -67 26 -56 -63 minecraft:oak_planks", "setblock 23 -60 -72 minecraft:oak_door[facing=south,half=lower,open=true]", "setblock 23 -59 -72 minecraft:oak_door[facing=south,half=upper,open=true]",
				"setblock 23 -60 -71 minecraft:white_carpet", "setblock 26 -60 -65 minecraft:oak_door[facing=west,half=lower,open=false]", "setblock 26 -59 -65 minecraft:oak_door[facing=west,half=upper,open=false]", "fill 21 -60 -68 25 -60 -68 minecraft:oak_slab", "setblock 24 -60 -66 minecraft:lantern",
				"fill 40 -60 -70 40 -60 -66 minecraft:oak_stairs[facing=east]", "fill 41 -60 -70 41 -60 -66 minecraft:oak_planks", "fill 41 -59 -70 41 -59 -66 minecraft:oak_stairs[facing=east]", "fill 42 -60 -70 46 -59 -66 minecraft:oak_planks", "tp @a 24 -60 -78 0 10"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20);
			String room = context.computeOnClient(mc -> ChartMod.testWay(29, -60, -65)), above = context.computeOnClient(mc -> ChartMod.testWay(29, -53, -65)), stairs = context.computeOnClient(mc -> ChartMod.testWay(45, -58, -68));
			System.out.println("WAY into the house: " + room); System.out.println("WAY above the ceiling: " + above); System.out.println("WAY up the stairs: " + stairs);
			if (!room.contains(", reached") || !room.endsWith(" 0 in blocks")) throw new AssertionError("Through both doors into the back room: " + room);
			if (!above.contains("not reached") || !above.endsWith(" 0 in blocks")) throw new AssertionError("Nothing leads above the ceiling, and nothing may be drawn through it: " + above);
			if (!stairs.contains(", reached") || !stairs.endsWith(" 0 in blocks")) throw new AssertionError("Up the stairs, over their edges: " + stairs);
			context.runOnClient(mc -> ChartMod.testGo(29, -60, -65)); context.waitTicks(6); context.takeScreenshot("c-way-house"); context.runOnClient(mc -> ChartMod.testTrail(2)); context.waitTicks(3); context.takeScreenshot("c-way-house-line");
			// a vault behind upright iron trapdoors: no way through them, but there is one through a painting on the side
			for (String c : new String[]{"fill 60 -61 -80 72 -56 -68 minecraft:stone_bricks hollow", "fill 66 -60 -80 67 -59 -80 minecraft:air", "tp @a 66.5 -60 -86 0 10"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20); String openVault = context.computeOnClient(mc -> ChartMod.testWay(66, -60, -74));
			for (String c : new String[]{"fill 66 -60 -80 67 -59 -80 minecraft:iron_trapdoor[facing=south,open=true]", "tp @a 66.5 -60 -86 0 10"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20);
			String vault = context.computeOnClient(mc -> ChartMod.testWay(66, -60, -74));
			for (String c : new String[]{"fill 60 -60 -76 60 -59 -76 minecraft:air", "setblock 60 -60 -76 minecraft:oak_shelf[facing=north]", "setblock 60 -59 -76 minecraft:oak_shelf[facing=north]", "summon minecraft:painting 59 -59 -76 {facing:1b,variant:\"minecraft:graham\"}"}) world.getServer().runCommand("/" + c);
			context.waitTicks(6);
			String hidden = context.computeOnClient(mc -> ChartMod.testWay(66, -60, -74));
			world.getServer().runCommand("/setblock 60 -59 -76 minecraft:oak_shelf[facing=south]"); context.waitTicks(6); String narrow = context.computeOnClient(mc -> ChartMod.testWay(66, -60, -74));
			world.getServer().runCommand("/setblock 60 -59 -76 minecraft:oak_shelf[facing=west]"); context.waitTicks(6); String across = context.computeOnClient(mc -> ChartMod.testWay(66, -60, -74));
			world.getServer().runCommand("/setblock 60 -59 -76 minecraft:oak_shelf[facing=north]"); context.waitTicks(6);
			System.out.println("WAY too narrow: " + narrow + " || across: " + across);
			if (!narrow.contains("not reached") || !across.contains("not reached")) throw new AssertionError("Shelves on both walls, or across the way, are no way: " + narrow + " || " + across);
			context.runOnClient(mc -> ChartMod.testGo(66, -60, -74)); world.getServer().runCommand("/tp @a 54.5 -60 -79 -60 5"); context.waitTicks(30); context.takeScreenshot("c-way-painting");
			int marked = context.computeOnClient(mc -> ChartMod.testPaintings());
			context.runOnClient(mc -> ChartMod.testNote()); context.waitTicks(3);
			for (String foot : new String[]{"57.5 -60 -75.5", "58.5 -60 -75.5", "59.5 -60 -75.5", "60.5 -60 -75.5", "61.5 -60 -75.5", "62.5 -60 -75.5"}) { world.getServer().runCommand("/tp @a " + foot + " -90 0"); context.waitTicks(4); }
			context.runOnClient(mc -> ChartMod.testNote()); context.waitTicks(3);
			try { System.out.println("NOTE " + Files.readString(FabricLoader.getInstance().getGameDir().resolve("logs/skyblock-progression-path.txt")).lines().limit(46).collect(java.util.stream.Collectors.joining(" # "))); } catch (java.io.IOException e) { throw new AssertionError(e); }
			// a landing with a painting too high to step into, and stairs beside it: up the first stair, a small jump around the corner, through the painting. A second painting hangs where no way leads
			for (String c : new String[]{"fill 88 -60 -80 100 -50 -66 minecraft:smooth_sandstone", "fill 92 -60 -80 95 -52 -76 minecraft:air", "fill 92 -60 -77 95 -60 -76 minecraft:smooth_sandstone", "fill 92 -60 -78 95 -60 -78 minecraft:oak_stairs[facing=south]", "fill 92 -59 -77 92 -59 -76 minecraft:oak_stairs[facing=west]",
				"setblock 94 -58 -75 minecraft:smooth_sandstone_stairs[facing=south]", "fill 94 -57 -75 94 -56 -73 minecraft:air", "fill 89 -57 -73 93 -56 -73 minecraft:air", "summon minecraft:painting 94 -57 -76 {facing:2b,variant:\"minecraft:graham\"}", "summon minecraft:painting 96 -58 -81 {facing:2b,variant:\"minecraft:alban\"}", "tp @a 94.5 -60 -86 0 0"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20); String high = context.computeOnClient(mc -> ChartMod.testWay(90, -57, -73));
			context.runOnClient(mc -> ChartMod.testGo(90, -57, -73)); context.waitTicks(40); String how = context.computeOnClient(mc -> ChartMod.testPaintings() + " " + ChartMod.testJump()); context.takeScreenshot("c-way-jump");
			world.getServer().runCommand("/tp @a 95.3 -59 -76.8 60 -5"); context.waitTicks(30); context.runOnClient(mc -> ChartMod.testTrail(2)); context.waitTicks(6); context.takeScreenshot("c-way-jump-near"); context.runOnClient(mc -> ChartMod.testTrail(0));
			world.getServer().runCommand("/fill 92 -59 -77 92 -59 -76 minecraft:air"); context.waitTicks(20); String tooHigh = context.computeOnClient(mc -> ChartMod.testWay(90, -57, -73));
			context.runOnClient(mc -> ChartMod.testGo(90, -57, -73)); context.waitTicks(40); String noFrame = context.computeOnClient(mc -> ChartMod.testPaintings() + " " + ChartMod.testJump());
			System.out.println("WAY up into the painting (" + how + "): " + high); System.out.println("WAY without the stairs (" + noFrame + "): " + tooHigh);
			if (!high.contains(", reached") || !high.endsWith(" 0 in blocks") || !how.equals("1 [jump]")) throw new AssertionError("From the stairs you jump into the hole behind the painting: " + how + ", " + high);
			if (!tooHigh.contains("not reached") || !noFrame.startsWith("0 ")) throw new AssertionError("One and a half blocks up is too high for a jump, and then no painting gets a frame: " + noFrame + ", " + tooHigh);
			context.waitTicks(80); boolean said = context.computeOnClient(mc -> { ChartMod.testEnded(); return true; }); context.waitTicks(5); context.takeScreenshot("c-way-ends"); said = context.computeOnClient(mc -> ChartMod.testEnded());
			if (!said) throw new AssertionError("Where no way leads on, the trail should say that it ends");
			// with a jump boost the same landing is no problem: the trail knows how high you can jump right now
			world.getServer().runCommand("/kill @e[type=minecraft:painting,distance=..30]"); world.getServer().runCommand("/kill @e[type=minecraft:item]"); world.getServer().runCommand("/summon minecraft:painting 94 -57 -76 {facing:2b,variant:\"minecraft:graham\"}"); world.getServer().runCommand("/effect give @a minecraft:jump_boost infinite 5 true"); context.waitTicks(60); String boost = context.computeOnClient(mc -> ChartMod.testWay(90, -57, -73));
			String boosted = context.computeOnClient(mc -> ChartMod.testPaintings() + " " + ChartMod.testJump() + " " + ChartMod.testLine()); context.takeScreenshot("c-way-boost");
			// a tower six blocks high: only with the boost
			for (String c : new String[]{"fill 104 -60 -72 107 -55 -69 minecraft:stone_bricks", "tp @a 105.5 -60 -78 0 -10"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20); String tower = context.computeOnClient(mc -> ChartMod.testWay(105, -54, -70)), nowhere = context.computeOnClient(mc -> ChartMod.testWay(105, -30, -70)); context.runOnClient(mc -> ChartMod.testGo(105, -54, -70)); context.waitTicks(40); context.takeScreenshot("c-way-tower"); String[] tips = new String[4]; tips[0] = context.computeOnClient(mc -> ChartMod.testSaid());
			world.getServer().runCommand("/effect clear @a"); context.waitTicks(40); String plain = context.computeOnClient(mc -> ChartMod.testWay(105, -54, -70) + " " + ChartMod.testEnded());
			context.waitTicks(80); context.computeOnClient(mc -> ChartMod.testSaid()); context.waitTicks(5); tips[1] = context.computeOnClient(mc -> ChartMod.testSaid()); context.takeScreenshot("c-way-tower-plain");
			world.getServer().runCommand("/give @a diamond_sword[custom_name=\"Aspect of the End\",lore=[\"Teleport 8 blocks ahead of you\"]]"); context.waitTicks(40); tips[2] = context.computeOnClient(mc -> ChartMod.testSaid()); world.getServer().runCommand("/clear @a diamond_sword");
			// two roofs with three blocks of air in between
			for (String c : new String[]{"fill 128 -51 -72 131 -51 -70 minecraft:stone_bricks", "fill 135 -51 -72 138 -51 -70 minecraft:stone_bricks", "tp @a 128.5 -50 -70.5 -90 5"}) world.getServer().runCommand("/" + c);
			context.waitTicks(40); context.runOnClient(mc -> ChartMod.testGo(137, -50, -71)); context.waitTicks(50); tips[3] = context.computeOnClient(mc -> ChartMod.testSaid()); context.takeScreenshot("c-way-gap");
			// the same gap with the void below: a warning, and with a bridge further along the trail does not jump at all
			world.getServer().runCommand("/fill 132 -64 -76 134 -61 -56 minecraft:air"); context.waitTicks(200); context.computeOnClient(mc -> ChartMod.testSaid()); context.waitTicks(5); String over = context.computeOnClient(mc -> ChartMod.testSaid()); context.takeScreenshot("c-way-void");
			for (String c : new String[]{"fill 131 -51 -69 131 -51 -60 minecraft:stone_bricks", "fill 135 -51 -69 135 -51 -60 minecraft:stone_bricks", "fill 131 -51 -60 135 -51 -60 minecraft:stone_bricks"}) world.getServer().runCommand("/" + c);
			context.runOnClient(mc -> ChartMod.testGo(138, -50, -71)); context.waitTicks(220); context.computeOnClient(mc -> ChartMod.testSaid()); context.waitTicks(5); String round = context.computeOnClient(mc -> ChartMod.testSaid()); context.takeScreenshot("c-way-void-bridge");
			System.out.println("VOID " + over + " | with a bridge: " + round);
			if (!over.startsWith("VOID Long jump") || !round.isEmpty()) throw new AssertionError("Over the void: " + over + " | with a bridge: " + round);
			System.out.println("TIPS " + String.join(" | ", tips));
			if (!String.join(" | ", tips).equals("High jump: your jump boost makes it / Or teleport up with an Aspect of the End | No way on found: look around / Easier with a God Potion or an Aspect of the End | No way on found: look around or use your teleport / A God Potion lets you jump higher | Long jump: sprint first / Easier with a God Potion or an Aspect of the End")) throw new AssertionError("What helps at hard jumps: " + String.join(" | ", tips));
			// another part of the island, too far to jump: the launch pad with its floating text is the way; the one to the Hub is not. After the flight the trail goes on to the goal
			context.runOnClient(mc -> { ChartMod.testNoPads(); ChartMod.testArea("The Farming Islands"); });
			for (String c : new String[]{"fill 116 -64 -52 226 -61 -8 minecraft:air", "fill 128 -51 -40 150 -51 -20 minecraft:grass_block", "fill 129 -51 -39 131 -51 -37 minecraft:slime_block", "fill 129 -51 -23 131 -51 -21 minecraft:slime_block", "fill 200 -41 -40 215 -41 -20 minecraft:sandstone",
				"summon minecraft:armor_stand 130.5 -47.5 -37.5 {CustomName:\"Travel to:\",CustomNameVisible:1b,Invisible:1b,Marker:1b,NoGravity:1b}", "summon minecraft:armor_stand 130.5 -47.8 -37.5 {CustomName:\"Desert Settlement\",CustomNameVisible:1b,Invisible:1b,Marker:1b,NoGravity:1b}",
				"summon minecraft:armor_stand 130.5 -47.5 -21.5 {CustomName:\"Travel to:\",CustomNameVisible:1b,Invisible:1b,Marker:1b,NoGravity:1b}", "summon minecraft:armor_stand 130.5 -47.8 -21.5 {CustomName:\"Hub\",CustomNameVisible:1b,Invisible:1b,Marker:1b,NoGravity:1b}", "tp @a 146.5 -50 -26.5 130 5"}) world.getServer().runCommand("/" + c);
			context.waitTicks(60); context.runOnClient(mc -> ChartMod.testGo(210, -40, -30)); context.waitTicks(240);
			String[] pad = new String[4]; pad[0] = context.computeOnClient(mc -> ChartMod.testPads()); context.computeOnClient(mc -> ChartMod.testSaid()); context.waitTicks(5); pad[1] = context.computeOnClient(mc -> ChartMod.testSaid()); context.takeScreenshot("c-way-pad");
			world.getServer().runCommand("/tp @a 130.5 -50 -37.5 -90 5"); context.waitTicks(10); world.getServer().runCommand("/tp @a 165.5 -30 -32.5 -90 5"); context.waitTicks(1); world.getServer().runCommand("/tp @a 202.5 -39 -30.5 -90 5"); context.waitTicks(100);
			pad[2] = context.computeOnClient(mc -> ChartMod.testPads()); pad[3] = context.computeOnClient(mc -> ChartMod.testLine()); context.takeScreenshot("c-way-pad-after");
			System.out.println("PADS " + String.join(" | ", pad));
			context.runOnClient(mc -> { ChartMod.testNoPads(); ChartMod.testArea("Hub"); }); world.getServer().runCommand("/kill @e[type=minecraft:armor_stand]");
			if (!pad[0].contains("Desert Settlement 130, -50, -38") || !pad[1].equals("Launch pad to Desert Settlement") || !pad[2].contains("lands 202 -31") || !pad[3].contains("whole")) throw new AssertionError("Over the launch pad: " + String.join(" | ", pad));
			// the recorder of the roads: a walk in a made-up world, then how it looks in this one
			var walked = context.computeOnClient(mc -> ChartMod.testMapping());
			for (String l : walked) System.out.println("MAPPING " + l);
			// "Help us map the roads?": what the recorder makes of made-up walks, the question itself, and a real walk with the yes
			java.util.List<String> noted = context.computeOnClient(mc -> ChartMod.testWalks());
			for (String l : noted) System.out.println("WALKS " + l);
			String unasked = context.computeOnClient(mc -> ChartMod.testRoadsState());
			context.runOnClient(mc -> ChartMod.testAsk()); context.waitTicks(5); context.takeScreenshot("e-roads-ask");
			int[] spots = context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.RoadsAsk) mc.gui.screen()).testSpots());
			context.getInput().setCursorPos(spots[4] * 3, spots[5] * 3); context.waitTicks(2); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4); context.takeScreenshot("e-roads-ask-what");
			context.getInput().setCursorPos(spots[0] * 3, spots[1] * 3); context.waitTicks(2); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4);
			String no = context.computeOnClient(mc -> ChartMod.testRoadsState() + " " + (mc.gui.screen() == null));
			context.runOnClient(mc -> ChartMod.testAsk()); context.waitTicks(3); context.takeScreenshot("e-roads-ask-again");
			context.getInput().setCursorPos(spots[2] * 3, spots[3] * 3); context.waitTicks(2); context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(4);
			String yes = context.computeOnClient(mc -> ChartMod.testRoadsState() + " " + (mc.gui.screen() == null));
			System.out.println("ROADS unasked: " + unasked + " | no: " + no + " | yes: " + yes);
			if (!unasked.equals("null 0") || !no.equals("false 0 true") || !yes.equals("true 0 true")) throw new AssertionError("The question about the roads: " + unasked + " | " + no + " | " + yes);
			context.runOnClient(mc -> { ChartMod.testStop(); ChartMod.testArea("The Farming Islands"); });
			world.getServer().runCommand("/tp @a 131.5 -48 -36.5 -38 28"); context.waitTicks(20); context.runOnClient(mc -> ChartMod.testMappingShow(133, -50, -34)); context.waitTicks(10); context.takeScreenshot("d-mapping");
			context.runOnClient(mc -> ChartMod.testMappingOff());
			String sums = String.join(" / ", walked);
			if (!walked.get(0).endsWith("10 points 9 roads 70 long 1 parts RECORDING") || !walked.get(1).contains("190 long 1 parts") || !walked.get(1).endsWith("crossings 2") || !walked.get(2).endsWith("drops 1") || !walked.get(3).endsWith("high ones 1") || !walked.get(4).endsWith("WAITING") || !walked.get(5).contains("2 parts")
				|| !walked.get(6).startsWith("the file: same") || !walked.get(7).contains("222 long 1 parts") || !walked.get(8).contains("212 long") || !walked.get(9).contains("102 long")) throw new AssertionError("The recorder of the roads: " + sums);
			// really walking: straight on with a sprint and jumps, around a corner, then back onto the first road; the keys; and the file is read again
			for (String c : new String[]{"gamerule minecraft:fall_damage false", "fill 128 -51 -40 150 -51 -20 minecraft:stone_bricks", "effect clear @a", "tp @a 130.5 -50 -22.5 180 20"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20); context.runOnClient(mc -> ChartMod.testMappingToggle());
			var hand = context.getInput();
			hand.holdKeyFor(o -> o.keyUp, 50);
			context.runOnClient(mc -> mc.player.setYRot(-90)); hand.holdKey(o -> o.keyUp); hand.holdKeyFor(o -> o.keyJump, 40); hand.releaseKey(o -> o.keyUp); context.waitTicks(20);
			context.runOnClient(mc -> mc.player.setYRot(0)); hand.holdKeyFor(o -> o.keyUp, 40);
			context.runOnClient(mc -> mc.player.setYRot(90)); hand.holdKeyFor(o -> o.keyUp, 44); context.waitTicks(10);
			String real = context.computeOnClient(mc -> ChartMod.testMappingSum()); context.takeScreenshot("d-mapping-walk");
			// the same walk, as it would be sent after a yes: only the island and points; and in the Garden nothing is noted at all
			String sentWalk = context.computeOnClient(mc -> ChartMod.testWalksSent()), sentSum = context.computeOnClient(mc -> ChartMod.testRoadsState());
			hand.pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_N); context.waitTicks(3); String paused = context.computeOnClient(mc -> ChartMod.testMappingSum());
			hand.pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_U); context.waitTicks(3); String undone = context.computeOnClient(mc -> ChartMod.testMappingSum());
			context.runOnClient(mc -> ChartMod.testMappingToggle()); context.waitTicks(3); context.runOnClient(mc -> ChartMod.testMappingToggle()); String again = context.computeOnClient(mc -> ChartMod.testMappingSum());
			System.out.println("WALKED " + real + " | paused: " + paused + " | undone: " + undone + " | read again: " + again);
			java.util.function.UnaryOperator<String> roadsOf = t -> t.substring(0, t.lastIndexOf(' '));
			if (!real.contains(" 1 parts") || real.startsWith("0 ") || !paused.endsWith("PAUSED") || roadsOf.apply(undone).equals(roadsOf.apply(paused)) || undone.startsWith("0 ") || !roadsOf.apply(again).equals(roadsOf.apply(undone))) throw new AssertionError("Walking the roads: " + real + " | " + paused + " | " + undone + " | " + again);
			context.runOnClient(mc -> { ChartMod.testMappingOff(); ChartMod.testArea("Garden"); }); context.waitTicks(5); hand.holdKeyFor(o -> o.keyUp, 10); String garden = context.computeOnClient(mc -> ChartMod.testWalksState());
			context.runOnClient(mc -> { ChartMod.testRoads(false); ChartMod.testArea("The Farming Islands"); }); context.waitTicks(5); String off = context.computeOnClient(mc -> ChartMod.testWalksState());
			System.out.println("SENT " + sentWalk); System.out.println("SENT sum " + sentSum + " | garden: " + garden + " | after a no: " + off);
			String who = context.computeOnClient(mc -> mc.player.getScoreboardName() + "|" + mc.player.getStringUUID());
			if (!sentWalk.matches("\\{\"v\":1,\"area\":\"The Farming Islands\",\"walks\":\\[[-0-9,\\[\\]]+\\]\\}") || sentWalk.contains(who.split("\\|")[0]) || !sentSum.startsWith("true ") || sentSum.endsWith(" 0") || !garden.equals("Garden false walk 0 ready 0/0") || !off.endsWith("walk 0 ready 0/0")) throw new AssertionError("What is sent of a walk: " + sentWalk + " | " + sentSum + " | " + garden + " | " + off);
			// the question comes by itself on SkyBlock, once; Escape is no answer
			world.getServer().runCommand("/tp @a 139.5 -50 -30.5 180 20"); context.waitTicks(20);
			context.runOnClient(mc -> { ChartMod.testMappingOff(); ChartMod.testRoads(null); ChartMod.testArea("Private Island"); ChartMod.testAuto(true, ""); });
			context.waitTicks(60); boolean early = context.computeOnClient(mc -> mc.gui.screen() != null); context.waitTicks(40);
			boolean came = context.computeOnClient(mc -> mc.gui.screen() instanceof com.sakirablossom.sbpchart.RoadsAsk); hand.pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE); context.waitTicks(130);
			boolean twice = context.computeOnClient(mc -> mc.gui.screen() != null); String open = context.computeOnClient(mc -> ChartMod.testRoadsState());
			// and it is really sent: to a small server of the test, which first is busy and then takes it
			java.util.List<String> got = java.util.Collections.synchronizedList(new java.util.ArrayList<>()); String kept, took;
			try {
				var server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
				server.createContext("/api/mod/roads", x -> { got.add(x.getRequestMethod() + " " + x.getRequestHeaders().getFirst("Content-Type") + " " + new String(x.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8) + " " + x.getRequestHeaders().keySet()); x.sendResponseHeaders(got.size() == 1 ? 503 : 200, -1); x.close(); });
				server.start();
				context.runOnClient(mc -> { ChartMod.testAuto(false, "http://127.0.0.1:" + server.getAddress().getPort() + "/api/mod/roads"); ChartMod.testRoads(true); ChartMod.testArea("Hub"); }); world.getServer().runCommand("/tp @a 130.5 -50 -22.5 180 20"); context.waitTicks(20);
				hand.holdKeyFor(o -> o.keyUp, 60); context.runOnClient(mc -> ChartMod.testWalksSent()); context.waitTicks(30); kept = context.computeOnClient(mc -> ChartMod.testWalksState() + " " + ChartMod.testRoadsState());
				context.runOnClient(mc -> ChartMod.testWalksSent()); context.waitTicks(30); took = context.computeOnClient(mc -> ChartMod.testWalksState() + " " + ChartMod.testRoadsState());
				server.stop(0);
			} catch (java.io.IOException e) { throw new AssertionError(e); }
			System.out.println("ASKED early " + early + " came " + came + " twice " + twice + " " + open + " | busy: " + kept + " | taken: " + took); for (String g : got) System.out.println("GOT " + g);
			if (early || !came || twice || !open.startsWith("null") || got.size() != 2 || kept.contains("ready 0/0") || !took.contains("ready 0/0") || kept.endsWith(took.substring(took.lastIndexOf(' ')))) throw new AssertionError("Asking and sending: " + early + " " + came + " " + twice + " " + open + " | " + kept + " | " + took + " | " + got);
			context.runOnClient(mc -> { ChartMod.testAuto(false, ""); ChartMod.testRoads(false); ChartMod.testArea("Hub"); });
			System.out.println("WAY with a boost (" + boosted + "): " + boost); System.out.println("WAY onto the tower: " + tower + " || without the boost: " + plain + " || nowhere: " + nowhere);
			if (!boost.contains(", reached") || !boost.endsWith(" 0 in blocks") || !boosted.startsWith("1 [jump]") || !tower.contains(", reached") || !tower.endsWith(" 0 in blocks") || !plain.contains("not reached")) throw new AssertionError("The way should fit how high you can jump: " + boost + " / " + boosted + " / " + tower + " / " + plain);
			// a ladder that starts one block up, a walkway with a railing of open trapdoors, and a platform below it
			for (String c : new String[]{"fill 112 -60 -78 112 -54 -78 minecraft:oak_log", "fill 111 -59 -78 111 -54 -78 minecraft:ladder[facing=west]", "fill 112 -54 -78 120 -54 -76 minecraft:oak_planks", "setblock 112 -53 -78 minecraft:air", "fill 112 -53 -75 120 -53 -75 minecraft:air",
				"fill 113 -53 -76 120 -53 -76 minecraft:oak_trapdoor[facing=north,half=bottom,open=true]", "fill 115 -57 -74 118 -57 -72 minecraft:spruce_planks", "tp @a 108.5 -60 -84 -30 -15"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20); String crane = context.computeOnClient(mc -> ChartMod.testWay(117, -56, -72)); context.runOnClient(mc -> ChartMod.testGo(117, -56, -72)); context.waitTicks(40); context.runOnClient(mc -> ChartMod.testTrail(2)); context.waitTicks(4); context.takeScreenshot("c-way-crane"); context.runOnClient(mc -> ChartMod.testTrail(0));
			System.out.println("WAY over the railing: " + crane);
			if (!crane.contains(", reached") || !crane.endsWith(" 0 in blocks")) throw new AssertionError("Up the ladder, over the railing and down to the platform: " + crane);
			System.out.println("WAY into the vault: " + vault); System.out.println("WAY through the painting (" + marked + " marked): " + hidden);
			for (String c : new String[]{"fill 76 -61 -80 84 -57 -72 minecraft:stone_bricks hollow", "setblock 80 -60 -80 minecraft:oak_fence_gate[facing=south]", "setblock 80 -59 -80 minecraft:air", "tp @a 80.5 -60 -86 0 10"}) world.getServer().runCommand("/" + c);
			context.waitTicks(20); String gate = context.computeOnClient(mc -> ChartMod.testWay(80, -60, -76)); System.out.println("WAY through a closed fence gate: " + gate);
			if (!gate.contains("not reached")) throw new AssertionError("A closed fence gate stays closed on Hypixel: " + gate);
			if (!openVault.contains(", reached")) throw new AssertionError("An open hole is a way: " + openVault);
			if (!vault.contains("not reached")) throw new AssertionError("Nobody walks through upright iron trapdoors: " + vault);
			if (!hidden.contains(", reached") || !hidden.endsWith(" 0 in blocks")) throw new AssertionError("The hole behind a painting is a way: " + hidden);
			context.runOnClient(mc -> ChartMod.testGo(29, -60, -65)); world.getServer().runCommand("/tp @a 24 -60 -78 0 10"); context.waitTicks(20);
			// a wrong turn: the line is at your feet again in the same moment
			String[] turn = new String[4]; turn[0] = context.computeOnClient(mc -> ChartMod.testLine());
			world.getServer().runCommand("/tp @a 33.5 -60 -77.5 90 25"); context.waitTicks(4); turn[1] = context.computeOnClient(mc -> ChartMod.testLine()); context.takeScreenshot("c-way-turn");
			world.getServer().runCommand("/tp @a 23.5 -60 -70.5 -20 20"); context.waitTicks(4); context.runOnClient(mc -> ChartMod.testTrail(1)); context.waitTicks(3); turn[2] = context.computeOnClient(mc -> ChartMod.testLine()); context.takeScreenshot("c-way-inside");
			context.runOnClient(mc -> ChartMod.testGo(45, -58, -68)); world.getServer().runCommand("/tp @a 34.5 -60 -74.5 -50 15"); context.waitTicks(14); turn[3] = context.computeOnClient(mc -> ChartMod.testLine()); context.takeScreenshot("c-way-stairs");
			world.getServer().runCommand("/tp @a 34.5 -60 -74.5 100 10"); context.waitTicks(14); context.takeScreenshot("c-way-behind");
			System.out.println("LINE " + String.join(" | ", turn)); context.runOnClient(mc -> ChartMod.testTrail(0));
			for (String each : turn) if (each.equals("no line") || Double.parseDouble(each.split(" ")[0]) > 1.2 || !each.contains("whole, ") || each.contains("not whole") || !each.endsWith(" 0 in blocks")) throw new AssertionError("The line starts at your feet, reaches the goal and goes through nothing: " + String.join(" | ", turn));
			// the recipe book asks for the way to a seller, the way another mod does
			context.runOnClient(mc -> { ChartMod.testStop(); net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypoints("skyblock-progression:lead", java.util.function.Consumer.class).forEach(c -> c.accept(new Object[]{"Weaponsmith", "Hub", 34.0, -60.0, -98.0})); }); context.waitTicks(60); context.takeScreenshot("c-way-seller");
			context.runOnClient(mc -> ChartMod.testStop());
			// the fairy souls: a checklist in the book, and the way from one to the next
			String souls = "hub:fairy-souls-hub", at0 = context.computeOnClient(mc -> ChartMod.testSouls(souls, "Hub", -9, 74, -160));
			System.out.println("SOULS " + at0);
			if (!at0.startsWith("0/81 | next hub:-11,73,-164 | 81 in ") || !at0.endsWith(" | go to ")) throw new AssertionError("The first soul near the coal mine: " + at0);
			String lock = context.computeOnClient(mc -> ChartMod.testSoulLock(souls, "Hub", -9, 74, -160));
			System.out.println("SOULS lock " + lock);
			if (!lock.equals("80 of 80 kept, after a portal the one beside you")) throw new AssertionError("The way stays on one soul until you have it: " + lock);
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

	private static String view(ClientGameTestContext c) { return c.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testView()); }
	private static int[] coin(ClientGameTestContext c, String id) { return c.computeOnClient(mc -> ((ChartScreen) mc.gui.screen()).testCoin(id)); }
	private static void click(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext context, int[] at) {
		double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(at[0] * scale, at[1] * scale); context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(3);
	}
	private static String open(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext context) { return context.computeOnClient(mc -> ((com.sakirablossom.sbpchart.MapScreen) mc.gui.screen()).testOpen()); }
}
