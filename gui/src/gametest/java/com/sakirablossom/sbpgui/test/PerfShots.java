package com.sakirablossom.sbpgui.test;

import com.sakirablossom.sbpgui.Dungeon;
import com.sakirablossom.sbpgui.GuiMod;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.util.List;

/** Only on demand (SBP_ONLY=perf): a full dungeon, as crowded as a real one, and what our own mods cost in it. */
public final class PerfShots implements FabricClientGameTest {
	private static void set(String type, String field, Object value) {
		try { Class.forName("com.sakirablossom." + type).getField(field).set(null, value); } catch (ReflectiveOperationException e) { System.out.println("PERF without " + type + "." + field); }
	}
	private static Object call(String type, String method, Class<?>[] kinds, Object... with) {
		try { return Class.forName("com.sakirablossom." + type).getMethod(method, kinds).invoke(null, with); } catch (ReflectiveOperationException e) { return null; }
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!"perf".equals(System.getenv("SBP_ONLY"))) return;
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(mc -> mc.options.guiScale().set(2));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			for (String c : new String[]{"gamemode creative @a", "effect give @a night_vision infinite 0 true", "gamerule advance_time false", "scoreboard objectives add dg dummy \"SKYBLOCK\"", "scoreboard objectives setdisplay sidebar dg"}) server.runCommand("/" + c);
			String[] side = {"The Catacombs (F6)", "Time Elapsed: 04m 12s", "Cleared: 45% (132)", "[B] Notch 12,345\u2764", "[H] Alex 9,876\u2764", "[A] Steve 8,765\u2764", "[T] Jeb_ 23,456\u2764"};
			for (int i = 0; i < side.length; i++) for (String c : new String[]{"team add s" + i, "team modify s" + i + " prefix \"" + side[i] + "\"", "team join s" + i + " line" + i, "scoreboard players set line" + i + " dg " + (20 - i)}) server.runCommand("/" + c);
			server.runOnServer(sv -> {
				var lv = sv.overworld();
				var map = net.minecraft.world.item.MapItem.create(lv, 0, 0, (byte) 0, false, false);
				map.set(net.minecraft.core.component.DataComponents.MAP_DECORATIONS, net.minecraft.world.item.component.MapDecorations.EMPTY
					.withDecoration("me", new net.minecraft.world.item.component.MapDecorations.Entry(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.FRAME, -6, -6, 90f)));
				var md = net.minecraft.world.item.MapItem.getSavedData(map, lv);
				byte[] hm = HudShots.hypixelMap();
				for (int q = 0; q < hm.length; q++) if (hm[q] != 0) md.setColor(q % 128, q / 128, hm[q]);
				sv.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, map);
			});
			// mobs with their name on an armor stand above them, armor stands that hold nothing, and heads on the walls
			for (int i = 0; i < 70; i++) {
				String at = "~" + (i % 10 * 3 - 14) + " ~ ~" + (i / 10 * 4 + 5);
				server.runCommand("/execute at @p run summon husk " + at + " {PersistenceRequired:1b,Silent:1b,Invulnerable:1b,Passengers:[{id:\"minecraft:armor_stand\",Invisible:1b,Marker:1b,CustomNameVisible:1b,CustomName:{text:\"\u272F Zombie Soldier 187.5k\u2764\",color:\"gold\"}}]}");
			}
			for (int i = 0; i < 200; i++) server.runCommand("/execute at @p run summon armor_stand ~" + (i % 20 * 2 - 20) + " ~" + (1 + i % 3) + " ~" + (i / 20 * 4 - 12) + " {Invisible:1b,Marker:1b,NoGravity:1b" + (i % 2 == 0 ? ",CustomNameVisible:1b,CustomName:{text:\"" + (i % 4 == 0 ? "\u27271," + (100 + i) + "\u2727" : "Superboom TNT") + "\"}" : "") + "}");
			server.runCommand("/execute at @p run fill ~-20 ~ ~36 ~20 ~5 ~36 player_head");
			set("sbpgui.GuiMod", "pretend", true); set("sbpopt.OptMod", "pretend", true); set("sbpopt.OptMod", "pretendDungeon", true); set("sbpqol.QolMod", "pretend", true);
			context.runOnClient(mc -> {
				var c = GuiMod.config(); c.mobMarkers = true; c.mobsEverywhere = true; c.doorMarkers = true; c.findPuzzles = true; c.secretMarkers = true;
				Dungeon.testFeed(List.of("[212] \u00A7bPlayer0 \u00A7f(Mage XXIV)", "[187] \u00A7b[MVP] Notch \u00A7f(Berserk XXI)", "Puzzles: (1)", " Three Weirdos: [\u2726]", "Team Deaths: 0", "Secrets Found: 7", "Crypts: 3", "Secrets Found: 23.5%", " Completed Rooms: 9"), List.of(side), "Player0");
			});
			context.waitTicks(100);
			context.runOnClient(mc -> call("sbpopt.Check", "start", new Class<?>[]{Thread.class}, Thread.currentThread()));
			long from = System.nanoTime();
			int ticks = 0;
			for (; ticks < 700 && System.nanoTime() - from < 45e9; ticks += 5) { server.runCommand("/execute as @p at @s run tp @s ~ ~ ~ ~3 ~"); context.waitTicks(5); }
			double seconds = (System.nanoTime() - from) / 1e9;
			context.takeScreenshot("perf");
			String all = context.computeOnClient(mc -> String.valueOf(call("sbpopt.Check", "stop", new Class<?>[]{net.minecraft.client.Minecraft.class}, mc)));
			System.out.println(String.format(java.util.Locale.ROOT, "PERF %.1f seconds, %d ticks", seconds, ticks));
			for (String l : all.split("\n")) System.out.println("PERF " + l);
			set("sbpgui.GuiMod", "pretend", false);
		}
	}
}
