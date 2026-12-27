/*
 * Skyblock Progression Secrets. Copyright (C) 2026 SakiraBlossom.
 * Free software under the GNU General Public License, version 3; see the file LICENSE.
 */
package com.sakirablossom.sbpsecrets.test;

import com.sakirablossom.sbpsecrets.SecretsMod;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds one real room from its file in an empty world, turned a quarter, and checks that it is recognised and the secrets land in the right places. */
public final class SecretsShots implements FabricClientGameTest {
	private static final String SHAPE = "1x1", ROOM = "trinity-4";
	/** The room is turned so that its first corner is the north-east one of the square from -8 to 22. */
	private static final int CX = 22, CZ = -8;
	private static int ax(int rx, int rz) { return CX - rz; }
	private static int az(int rx, int rz) { return CZ + rx; }

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			int[] blocks = SecretsMod.testBlocks(SHAPE, ROOM);
			String[] names = SecretsMod.testNames();
			int[][] secrets = SecretsMod.testSecrets(SHAPE, ROOM);
			// places to stand: a block of the room with free blocks above it, the ones near the middle first
			Set<Integer> solid = new HashSet<>();
			for (int b : blocks) solid.add(b >>> 8);
			List<int[]> stand = new ArrayList<>();
			for (int b : blocks) {
				int x = b >>> 24, y = b >> 16 & 255, z = b >> 8 & 255;
				if (y < 62 || y > 90 || x < 3 || z < 3 || x > 27 || z > 27) continue;
				boolean free = true;
				for (int k = 1; k <= 3; k++) if (solid.contains(x << 16 | y + k << 8 | z)) free = false;
				if (free) stand.add(new int[]{x, y + 1, z});
			}
			stand.sort((a, b) -> Double.compare(Math.hypot(a[0] - 15, a[2] - 15) + Math.abs(a[1] - 70) * .3, Math.hypot(b[0] - 15, b[2] - 15) + Math.abs(b[1] - 70) * .3));
			List<int[]> spots = new ArrayList<>();
			for (int[] s : stand) { boolean far = true; for (int[] o : spots) if (Math.hypot(s[0] - o[0], s[2] - o[2]) < 7) far = false; if (far && spots.size() < 8) spots.add(s); }
			if (spots.isEmpty()) throw new AssertionError("No place to stand in the room");

			world.getServer().runOnServer(sv -> {
				var lv = sv.overworld();
				Map<String, Block> byName = new HashMap<>();
				for (Block b : BuiltInRegistries.BLOCK) byName.put(BuiltInRegistries.BLOCK.getKey(b).toString(), b);
				BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
				for (int b : blocks) {
					Block k = byName.get("minecraft:" + names[b & 255]);
					int x = b >>> 24, z = b >> 8 & 255;
					if (k != null) lv.setBlock(p.set(ax(x, z), b >> 16 & 255, az(x, z)), k.defaultBlockState(), 2);
				}
				// Hypixel's map: the green entrance, this room, a second room behind a door and a puzzle
				var map = net.minecraft.world.item.MapItem.create(lv, 0, 0, (byte) 0, false, false);
				var md = net.minecraft.world.item.MapItem.getSavedData(map, lv);
				int[][] rooms = {{45, 5, 30}, {45, 25, 63}, {65, 25, 63}, {65, 45, 66}};
				for (int[] rm : rooms) for (int yy = 0; yy < 16; yy++) for (int xx = 0; xx < 16; xx++) md.setColor(rm[0] + xx, rm[1] + yy, (byte) rm[2]);
				for (int yy = 31; yy < 35; yy++) for (int xx = 61; xx < 65; xx++) md.setColor(xx, yy, (byte) 63);
				sv.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, map);
			});
			for (String c : new String[]{"gamemode survival @a", "scoreboard objectives add dg dummy \"SKYBLOCK\"", "scoreboard objectives setdisplay sidebar dg", "team add dgt", "team modify dgt prefix \"The Catacombs (F3)\"",
				"team join dgt dgline", "scoreboard players set dgline dg 5"}) world.getServer().runCommand("/" + c);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.GuiMod.pretend = true);

			String state = "";
			for (int[] s : spots) {
				int x = ax(s[0], s[2]), z = az(s[0], s[2]);
				world.getServer().runCommand("/tp @a[limit=1] " + (x + .5) + " " + s[1] + " " + (z + .5) + " 200 15");
				context.runOnClient(mc -> SecretsMod.testMarker(45 + (x + .5f + 8) * 20 / 32, 25 + (z + .5f + 8) * 20 / 32));
				context.waitTicks(30);
				state = context.computeOnClient(mc -> SecretsMod.testState());
				System.out.println("SECRETS " + state);
				if (state.startsWith(ROOM)) break;
			}
			int[] f = secrets[0];
			String want = ROOM + "|NE|" + secrets.length + "|" + ax(f[0], f[2]) + "," + f[1] + "," + az(f[0], f[2]) + "|-1/-1|";
			if (!state.startsWith(want)) throw new AssertionError("The room was read wrong: " + state + ", but it should start with " + want);
			context.waitTicks(15);
			String shown = context.computeOnClient(mc -> SecretsMod.testShown());
			System.out.println("SECRETS shown " + shown);
			if (!shown.equals("Trinity  \u00B7  0/4 secrets | 4")) throw new AssertionError("Before a secret is found the list should say 0/4 and the map 4 (left), but it says: " + shown);
			context.takeScreenshot("0-room");
			// the GUI mod puts a marker on every secret of the room
			String finders = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + finders);
			java.util.regex.Matcher marked = java.util.regex.Pattern.compile("\\| secrets (\\d+) \\|").matcher(finders);
			if (!marked.find() || Integer.parseInt(marked.group(1)) < 4) throw new AssertionError("Every open secret of the room gets a marker, at least the four that count, but: " + finders);

			world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c2,000/2,000\u2764     \u00A771/4 Secrets"), true));
			context.waitTicks(15);
			state = context.computeOnClient(mc -> SecretsMod.testState());
			if (!state.contains("|1/4|")) throw new AssertionError("Hypixel's count was not read: " + state);
			shown = context.computeOnClient(mc -> SecretsMod.testShown());
			if (!shown.equals("Trinity  \u00B7  1/4 secrets | 3")) throw new AssertionError("After one secret the list should say 1/4 and the map 3 (left), but it says: " + shown);
			context.takeScreenshot("1-one-found");
			// you walk out of the room: its markers stay, because three secrets are left in it; the compass and the list only speak of the room you are in
			var spot = context.computeOnClient(mc -> mc.player.position());
			world.getServer().runCommand("/tp @a[limit=1] 7.5 90 40.5 200 15");
			context.runOnClient(mc -> SecretsMod.testMarker(45 + 16f * 20 / 32, 25 + 49f * 20 / 32));
			context.waitTicks(20);
			String outside = context.computeOnClient(mc -> SecretsMod.testState() + " / " + com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("SECRETS outside " + outside);
			context.takeScreenshot("1b-outside-the-room");
			java.util.regex.Matcher kept = java.util.regex.Pattern.compile("^no room / .*\\| secrets (\\d+) \\|").matcher(outside);
			if (!kept.find() || Integer.parseInt(kept.group(1)) < 3) throw new AssertionError("The markers of a room you have been in should stay, but: " + outside);
			world.getServer().runCommand("/tp @a[limit=1] " + spot.x + " " + spot.y + " " + spot.z + " 200 15");
			context.runOnClient(mc -> SecretsMod.testMarker((float) (45 + (spot.x + 8) * 20 / 32), (float) (25 + (spot.z + 8) * 20 / 32)));
			context.waitTicks(20);
			world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c2,000/2,000\u2764     \u00A774/4 Secrets"), true));
			context.waitTicks(15);
			state = context.computeOnClient(mc -> SecretsMod.testState());
			if (!state.endsWith("|4/4|0")) throw new AssertionError("With all secrets found nothing should be left: " + state);
			context.takeScreenshot("2-all-found");
			String done = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!done.contains("| secrets 0 |")) throw new AssertionError("A finished room has no markers left, but: " + done);

			// A room your team opened: the puzzle room on the map is built now, a room away, and nobody walks in. It is known from afar,
			// and the map shows the picture of its puzzle (the Water Board) in place of the question mark.
			String before = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testPictures());
			System.out.println("PICTURES " + before);
			if (!before.equals("e,p")) throw new AssertionError("The map should show a doorway on the entrance and a question mark on the puzzle room, but: " + before);
			int[] water = SecretsMod.testBlocks("puzzle", "water-puzzle");
			world.getServer().runOnServer(sv -> {
				var lv = sv.overworld();
				Map<String, Block> byName = new HashMap<>();
				for (Block b : BuiltInRegistries.BLOCK) byName.put(BuiltInRegistries.BLOCK.getKey(b).toString(), b);
				BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
				for (int b : water) {
					Block k = byName.get("minecraft:" + names[b & 255]);
					if (k != null) lv.setBlock(p.set(24 + (b >>> 24), b >> 16 & 255, 24 + (b >> 8 & 255)), k.defaultBlockState(), 2);
				}
			});
			String known = "";
			for (int n = 0; n < 12 && !known.contains("#water"); n++) { context.waitTicks(20); known = context.computeOnClient(mc -> SecretsMod.testLabels()); }
			System.out.println("LABELS " + known);
			if (!known.contains("#water")) throw new AssertionError("The puzzle room next door was not recognised from afar: " + known);
			context.waitTicks(10);
			String after = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testPictures());
			context.takeScreenshot("2b-room-pictures");
			if (!after.equals("e,p:water")) throw new AssertionError("The puzzle room should now show the Water Board's picture, but: " + after);

			// The three puzzles that need the room's plan. The test stands in for the room finder: the room's first corner at a free place, not turned.
			context.runOnClient(mc -> com.sakirablossom.sbpgui.GuiMod.config().findPuzzles = true);
			// Quiz: the block of answer B with its button, Oruo's question and the three answers
			world.getServer().runCommand("/forceload add 192 192 239 223");
			context.waitTicks(30);
			for (String c : new String[]{"fill 205 69 195 225 69 215 stone", "setblock 215 70 209 chiseled_stone_bricks", "setblock 215 70 208 stone_button[face=wall,facing=north]", "tp @a[limit=1] 215.5 70 203.5 0 5"}) world.getServer().runCommand("/" + c);
			context.runOnClient(mc -> SecretsMod.testRoom("trivia-room", 200, 200));
			context.waitTicks(10);
			for (String line : new String[]{"                           What is the name of the person that upgrades pets?", "     \u24D0 Elle", "     \u24D1 Kat", "     \u24D2 Jamie"})
				world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal(line), false));
			context.waitTicks(20);
			String puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			System.out.println("PUZZLES " + puzzles);
			context.takeScreenshot("3-quiz");
			if (!puzzles.startsWith("quiz \u24D1 Kat |") || !puzzles.endsWith("1 texts 1 marks 0 lines")) throw new AssertionError("The quiz's answer is B, Kat, with a line of text and one marker, but: " + puzzles);
			world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal("[STATUE] Oruo the Omniscient: Steve answered Question #1 correctly!"), false));
			context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			if (!puzzles.startsWith("quiz none |")) throw new AssertionError("After the answer the quiz hint must be gone, but: " + puzzles);
			// a question about fairy souls: the Hub has 81
			for (String line : new String[]{"                           How many Fairy Souls are there in The Hub?", "     \u24D0 79 Fairy Souls", "     \u24D1 80 Fairy Souls", "     \u24D2 81 Fairy Souls"})
				world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal(line), false));
			context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			System.out.println("PUZZLES " + puzzles);
			if (!puzzles.startsWith("quiz \u24D2 81 Fairy Souls |")) throw new AssertionError("The Hub has 81 fairy souls, answer C, but: " + puzzles);
			world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal("[STATUE] Oruo the Omniscient: Steve answered Question #2 correctly!"), false));
			context.waitTicks(10);

			// Ice Path: the silverfish slides to the far row and then along it, where one block stops it in the middle
			world.getServer().runCommand("/forceload add 304 192 335 239");
			context.waitTicks(30);
			for (String c : new String[]{"fill 307 66 200 323 66 224 packed_ice", "setblock 313 67 224 stone", "summon silverfish 319.5 67 214.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}", "setblock 315 69 204 glass", "tp @a[limit=1] 315.5 70 204.5 0 30"})
				world.getServer().runCommand("/" + c);
			context.runOnClient(mc -> SecretsMod.testRoom("ice-silverfish-room", 300, 200));
			context.waitTicks(30);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			System.out.println("PUZZLES " + puzzles);
			context.takeScreenshot("4-ice-path");
			if (!puzzles.contains("| fish 2 pushes |") || !puzzles.endsWith("0 texts 0 marks 2 lines")) throw new AssertionError("The silverfish needs two pushes, shown as two lines, but: " + puzzles);
			world.getServer().runCommand("/kill @e[type=silverfish]");

			// Water Board: the first of the four boards with the first three doors shut. Four levers are set first, then the water, then two more by the clock
			world.getServer().runCommand("/forceload add 400 192 431 239");
			context.waitTicks(30);
			for (String c : new String[]{"fill 405 60 203 425 60 222 stone", "setblock 415 59 205 stone", "setblock 415 60 205 lever[face=floor,facing=north]",
				"setblock 420 61 210 lever[face=floor,facing=north]", "setblock 420 61 215 lever[face=floor,facing=north]", "setblock 420 61 220 lever[face=floor,facing=north]",
				"setblock 410 61 220 lever[face=floor,facing=north]", "setblock 410 61 215 lever[face=floor,facing=north]", "setblock 410 61 210 lever[face=floor,facing=north]",
				"setblock 416 77 226 gold_block", "setblock 414 77 227 terracotta", "setblock 415 76 226 coal_block", "setblock 416 74 227 quartz_block", "setblock 415 73 227 diamond_block", "setblock 414 68 227 emerald_block",
				"fill 415 57 217 415 57 219 white_wool", "tp @a[limit=1] 415.5 61 222.5 180 12"}) world.getServer().runCommand("/" + c);
			context.runOnClient(mc -> SecretsMod.testRoom("water-puzzle", 400, 200));
			context.waitTicks(30);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			System.out.println("PUZZLES " + puzzles);
			context.takeScreenshot("5-water-board");
			String lines = context.computeOnClient(mc -> SecretsMod.testTexts());
			System.out.println("PUZZLES texts " + lines);
			if (!lines.equals("Water: step 1, pull every lever marked PULL / Then 2 timed pulls: Emerald 7.9s, Quartz 10.0s")) throw new AssertionError("Before the water runs the text must name the step and the two pulls still to come, but: " + lines);
			if (!puzzles.contains("| water waiting: gold=PULL quartz=PULL diamond=PULL emerald=at 7.9s terracotta=PULL water=WAIT |")) throw new AssertionError("Before the water runs, four levers are to be set and the water lever waits, but: " + puzzles);
			for (String at : new String[]{"420 61 215", "420 61 220", "410 61 220", "410 61 210"}) world.getServer().runCommand("/setblock " + at + " lever[face=floor,facing=north,powered=true]");
			context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			if (!puzzles.contains("| water waiting: quartz=at 10.0s emerald=at 7.9s water=START |")) throw new AssertionError("With the four levers set it is the water lever's turn, but: " + puzzles);
			world.getServer().runCommand("/setblock 415 60 205 lever[face=floor,facing=north,powered=true]");
			context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			System.out.println("PUZZLES " + puzzles);
			context.takeScreenshot("6-water-running");
			lines = context.computeOnClient(mc -> SecretsMod.testTexts());
			System.out.println("PUZZLES texts " + lines);
			if (!lines.equals("Water: next Emerald lever in {t}  \u00B7  1 more after it")) throw new AssertionError("Once the water runs the text must name the next lever and how many follow, but: " + lines);
			if (!puzzles.contains("| water running: quartz=PULL@10.0 emerald=PULL@7.9 |") || !puzzles.endsWith("1 texts 2 marks 0 lines")) throw new AssertionError("Once the water runs, two levers count down, but: " + puzzles);
			// A try that went wrong: the water is switched off again. The board is read afresh, and there is a new plan for the next try.
			world.getServer().runCommand("/setblock 415 60 205 lever[face=floor,facing=north]");
			context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			System.out.println("PUZZLES " + puzzles);
			if (!puzzles.contains("| water waiting: gold=PULL quartz=PULL diamond=PULL emerald=at 7.9s terracotta=PULL water=WAIT |")) throw new AssertionError("After the water is switched off there must be a new plan, but: " + puzzles);
			// With another number of doors shut than three there is no plan, and the text says so instead of going quiet.
			world.getServer().runCommand("/setblock 415 57 219 air");
			world.getServer().runCommand("/setblock 415 60 205 lever[face=floor,facing=north,powered=true]"); context.waitTicks(15);
			world.getServer().runCommand("/setblock 415 60 205 lever[face=floor,facing=north]"); context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			lines = context.computeOnClient(mc -> SecretsMod.testTexts());
			System.out.println("PUZZLES " + puzzles + " texts " + lines);
			if (!lines.equals("Water: 2 of 5 doors are shut. There is only a plan for 3, so this one is by hand") || !puzzles.contains("| water doors 12 |")) throw new AssertionError("With two doors shut the text must say that this one is by hand, but: " + lines + " / " + puzzles);
			world.getServer().runCommand("/setblock 415 57 219 white_wool"); context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			if (!puzzles.contains("| water waiting: gold=PULL")) throw new AssertionError("With three doors shut again the plan must come back, but: " + puzzles);
			world.getServer().runCommand("/setblock 415 60 205 lever[face=floor,facing=north,powered=true]"); context.waitTicks(15);
			world.getServer().runCommand("/fill 415 57 217 415 57 219 air");
			context.waitTicks(15);
			puzzles = context.computeOnClient(mc -> SecretsMod.testPuzzles());
			if (!puzzles.contains("| water solved |")) throw new AssertionError("With all doors open the Water Board is solved, but: " + puzzles);
			context.runOnClient(mc -> { SecretsMod.testRoom(null, 0, 0); com.sakirablossom.sbpgui.GuiMod.config().findPuzzles = false; });
			com.sakirablossom.sbpgui.GuiMod.pretend = false;
		}
	}
}
