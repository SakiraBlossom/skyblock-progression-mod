/*
 * Skyblock Progression GUI. Copyright (C) 2026 SakiraBlossom.
 * Free software under the GNU General Public License, version 3; see the file LICENSE.
 */
package com.sakirablossom.sbpgui.test;

import com.sakirablossom.sbpgui.Dungeon;
import com.sakirablossom.sbpgui.Finders;
import com.sakirablossom.sbpgui.GuiMod;
import com.sakirablossom.sbpgui.Livid;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

import java.util.List;

/** Floor V: nine Livids in a row, and the wool on the ceiling says which one is real. */
public final class LividShots implements FabricClientGameTest {
	private static final String[] NAMES = {"Hockey", "Arcade", "Smile", "Frog", "Scream", "Crossed", "Purple", "Doctor", "Vendetta"};
	private static final String[] WOOL = {"red", "yellow", "lime", "green", "blue", "magenta", "purple", "gray", "white"};
	private static final String[] TEXT = {"red", "yellow", "green", "dark_green", "blue", "light_purple", "dark_purple", "gray", "white"};

	private static String look(ClientGameTestContext context) { return context.computeOnClient(mc -> Livid.testState()); }

	@Override
	public void runTest(ClientGameTestContext context) {
		if (Only.not("livid")) return;
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			GuiMod.pretend = true;
			var server = world.getServer();
			for (String c : new String[]{"gamemode survival @a", "effect give @a night_vision infinite 0 true", "execute as @p at @s run tp @s ~ ~ ~ 0 2"}) server.runCommand("/" + c);
			for (String c : new String[]{"scoreboard objectives add dg dummy \"SKYBLOCK\"", "scoreboard objectives setdisplay sidebar dg", "team add dgt", "team modify dgt prefix \"The Catacombs (F5)\"", "team join dgt dgline", "scoreboard players set dgline dg 5"}) server.runCommand("/" + c);
			context.waitTicks(5);
			BlockPos wool = context.computeOnClient(mc -> mc.player.blockPosition().offset(3, 7, 12));
			String at = wool.getX() + " " + wool.getY() + " " + wool.getZ();
			server.runCommand("/setblock " + at + " red_wool");
			context.waitTicks(10);
			context.runOnClient(mc -> { GuiMod.config().mobMarkers = true; Livid.testBlock(wool); Dungeon.testFeed(List.of("[95] Alex \u00A7f(Mage XX)"), List.of("The Catacombs (F5)", "Time Elapsed: 12m 04s", "Cleared: 100% (300)", "[M] Alex 5,210\u2764"), "Player0"); });
			context.waitTicks(30);
			if (!look(context).equals("-1 -")) throw new AssertionError("Before the boss speaks nothing may be marked, but: " + look(context));
			// he speaks: the ceiling is still red as always, which says nothing yet
			context.runOnClient(mc -> Dungeon.chat("\u00A74[BOSS] Livid\u00A7r\u00A7f: Welcome, you've arrived right on time. I am Livid, the Master of Shadows.")); context.waitTicks(30);
			if (!look(context).equals("-1 -")) throw new AssertionError("The red ceiling at the start must not count, but: " + look(context));
			// he blinds everybody and makes his copies; the ceiling stays red: it is the red one
			for (int i = 0; i < 9; i++) server.runCommand("/execute at @p run summon mannequin ~" + (i - 4) * 2 + " ~ ~9 {Rotation:[180f,0f],immovable:1b,CustomName:{text:\"" + NAMES[i] + " Livid\",color:\"" + TEXT[i] + "\"},CustomNameVisible:1b}");
			server.runCommand("/effect give @a blindness 1 0 true"); context.waitTicks(70);
			System.out.println("LIVID " + look(context));
			context.takeScreenshot("l0-red");
			if (!look(context).startsWith("0 -8")) throw new AssertionError("After the blindness a red ceiling means Hockey Livid, but: " + look(context));
			// every other color
			for (int i = 1; i < 9; i++) {
				server.runCommand("/setblock " + at + " " + WOOL[i] + "_wool"); context.waitTicks(20);
				if (!look(context).startsWith(i + " " + (i - 4) * 2)) { context.takeScreenshot("l-WRONG"); throw new AssertionError("A ceiling of " + WOOL[i] + " wool means " + NAMES[i] + " Livid, but: " + look(context)); }
				if (i == 2 || i == 4 || i == 6 || i == 8) context.takeScreenshot("l" + i + "-" + WOOL[i]);
			}
			// in the boss room Hypixel gives everybody another map: still the same run
			for (int id : new int[]{71, 72}) { server.runCommand("/item replace entity @a hotbar.8 with filled_map[map_id=" + id + "]"); context.waitTicks(25); }
			if (!look(context).startsWith("8 8") || !context.computeOnClient(mc -> Dungeon.testBoss())) throw new AssertionError("Another map in the boss room is not a new run, but: " + look(context));
			server.runCommand("/item replace entity @a hotbar.8 with air");
			// the real one is behind you: the marker waits at the edge of the screen
			server.runCommand("/execute as @p at @s run tp @s ~ ~ ~ 150 2"); context.waitTicks(15);
			context.takeScreenshot("l9-behind-you");
			String texts = context.computeOnClient(mc -> Finders.testStatus());
			System.out.println("LIVID " + texts);
			if (!texts.contains("Livid: ceiling white, so the real one is Vendetta Livid.")) throw new AssertionError("The status should name him, but: " + texts);
			// other names than usual: the name tags carry the color too
			server.runCommand("/kill @e[type=mannequin]");
			server.runCommand("/execute as @p at @s run tp @s ~ ~ ~ 0 2"); context.waitTicks(5);
			server.runCommand("/execute at @p run summon armor_stand ~3 ~1 ~6 {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:[{text:\"\uFD3E \",color:\"blue\"},{text:\"Livid\",color:\"blue\",bold:true},{text:\" 7M\",color:\"green\"},{text:\"\u2764\",color:\"red\"}]}");
			server.runCommand("/execute at @p run summon armor_stand ~-3 ~1 ~6 {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"\u00A72\uFD3E \u00A72\u00A7lLivid\u00A7r \u00A7a7M\u00A7c\u2764\"}");
			server.runCommand("/setblock " + at + " blue_wool"); context.waitTicks(20);
			if (!look(context).startsWith("4 3")) throw new AssertionError("The blue name tag is at 3 to the side, but: " + look(context));
			server.runCommand("/setblock " + at + " green_wool"); context.waitTicks(20);
			context.takeScreenshot("l10-name-tags");
			if (!look(context).startsWith("3 -3")) throw new AssertionError("The dark green name tag is at -3 to the side, but: " + look(context));
			// you come in after the last thing he said: the ceiling is enough
			context.runOnClient(mc -> Dungeon.testDoorsReset()); context.waitTicks(20);
			if (!look(context).startsWith("3 -3")) throw new AssertionError("Under his ceiling the fight is on, whatever was said, but: " + look(context));
			// his own switch: off with the mobs on, and on with the mobs off
			context.runOnClient(mc -> GuiMod.config().livid = 0); context.waitTicks(5); context.takeScreenshot("l11-off");
			boolean hidden = context.computeOnClient(mc -> !Finders.testStatus().contains("Livid:"));
			context.runOnClient(mc -> { GuiMod.config().livid = 1; GuiMod.config().mobMarkers = false; }); context.waitTicks(20); context.takeScreenshot("l12-own-switch");
			if (!hidden || !look(context).startsWith("3 -3")) throw new AssertionError("Livid has a switch of his own: " + hidden + " " + look(context));
			context.runOnClient(mc -> { GuiMod.config().livid = -1; GuiMod.config().mobMarkers = true; }); context.waitTicks(10);
			// the run is over
			server.runCommand("/scoreboard objectives setdisplay sidebar"); context.waitTicks(20);      // back in the hub the board does not name the dungeon any more
			context.runOnClient(mc -> Dungeon.testEnd()); context.waitTicks(10);
			if (!look(context).equals("-1 -")) throw new AssertionError("After the run nothing may stay, but: " + look(context));
			context.runOnClient(mc -> { GuiMod.config().mobMarkers = false; Livid.testBlock(null); GuiMod.pretend = false; });
		}
	}
}
