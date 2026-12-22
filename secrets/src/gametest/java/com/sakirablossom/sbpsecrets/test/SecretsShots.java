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

			world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c2,000/2,000\u2764     \u00A771/4 Secrets"), true));
			context.waitTicks(15);
			state = context.computeOnClient(mc -> SecretsMod.testState());
			if (!state.contains("|1/4|")) throw new AssertionError("Hypixel's count was not read: " + state);
			shown = context.computeOnClient(mc -> SecretsMod.testShown());
			if (!shown.equals("Trinity  \u00B7  1/4 secrets | 3")) throw new AssertionError("After one secret the list should say 1/4 and the map 3 (left), but it says: " + shown);
			context.takeScreenshot("1-one-found");
			world.getServer().runOnServer(sv -> sv.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c2,000/2,000\u2764     \u00A774/4 Secrets"), true));
			context.waitTicks(15);
			state = context.computeOnClient(mc -> SecretsMod.testState());
			if (!state.endsWith("|4/4|0")) throw new AssertionError("With all secrets found nothing should be left: " + state);
			context.takeScreenshot("2-all-found");
			com.sakirablossom.sbpgui.GuiMod.pretend = false;
		}
	}
}
