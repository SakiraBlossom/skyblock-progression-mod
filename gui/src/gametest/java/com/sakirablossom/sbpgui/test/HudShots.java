package com.sakirablossom.sbpgui.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.sakirablossom.sbpgui.Bars;
import com.sakirablossom.sbpgui.BossBars;
import com.sakirablossom.sbpgui.GuiMod;
import com.sakirablossom.sbpgui.SettingsScreen;
import com.sakirablossom.sbpgui.Skin;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Starts the real game, pretends to be on SkyBlock and takes pictures of the HUD. */
public final class HudShots implements FabricClientGameTest {
	private static void bar(TestSingleplayerContext world, String text) {
		world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal(text), true));
	}

	/** A made-up dungeon map, drawn the way Hypixel draws its own: 16 wide rooms, 4 apart, doors in the gaps. */
	private static byte[] hypixelMap() {
		byte[] c = new byte[128 * 128];
		final int S = 16, P = 20, OX = 30, OY = 10;
		class Pen {
			void rect(int x0, int y0, int w, int h, int col) { for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) c[x + y * 128] = (byte) col; }
			void room(int i, int j, int col) { rect(OX + i * P, OY + j * P, S, S, col); }
			void door(int i, int j, boolean right, int col) { if (right) rect(OX + i * P + S, OY + j * P + S / 2 - 2, 4, 5, col); else rect(OX + i * P + S / 2 - 2, OY + j * P + S, 5, 4, col); }
			void join(int i, int j, boolean right) { int col = c[OX + i * P + (OY + j * P) * 128]; if (right) rect(OX + i * P + S, OY + j * P, 4, S, col); else rect(OX + i * P, OY + j * P + S, S, 4, col); }
			void check(int cx, int cy, int col) { for (int[] q : new int[][]{{3, 0}, {2, 1}, {3, 1}, {-3, 1}, {-2, 2}, {1, 2}, {2, 2}, {-2, 3}, {-1, 3}, {0, 3}, {1, 3}, {-1, 4}, {0, 4}}) c[cx + q[0] + (cy - 2 + q[1]) * 128] = (byte) col; }
		}
		Pen p = new Pen();
		p.room(0, 0, 30); p.room(1, 0, 63); p.room(2, 0, 63); p.join(1, 0, true); p.room(3, 0, 85); p.room(4, 0, 85);
		p.room(0, 1, 66); p.room(1, 1, 63); p.room(2, 1, 18); p.room(3, 1, 82);
		p.room(0, 2, 63); p.room(1, 2, 62); p.room(2, 2, 74); p.room(3, 2, 63); p.room(4, 2, 63); p.room(3, 3, 63); p.room(4, 3, 63); p.join(3, 2, true); p.join(3, 3, true); p.join(3, 2, false); p.join(4, 2, false); p.rect(OX + 3 * P + S, OY + 2 * P + S, 4, 4, 63);
		p.room(0, 3, 63); p.room(1, 3, 63); p.join(0, 3, true); p.room(0, 4, 63); p.join(0, 3, false); p.room(2, 3, 85);
		p.door(0, 0, true, 63); p.door(1, 0, false, 63); p.door(0, 1, true, 63); p.door(1, 1, false, 119); p.door(1, 2, true, 63); p.door(2, 1, false, 18); p.door(2, 0, true, 85); p.door(0, 1, false, 63);
		p.door(2, 1, true, 63); p.door(2, 2, true, 119); p.door(1, 2, false, 63); p.door(1, 3, true, 85); p.door(3, 1, false, 63);
		p.check(OX + P + S + 2, OY + S / 2, 34); p.check(OX + S / 2, OY + P + S / 2, 30); p.check(OX + S / 2, OY + 2 * P + S / 2, 18); p.check(OX + 3 * P + S + 2, OY + 2 * P + S + 2, 34);
		for (int i : new int[]{3, 4}) { int cx = OX + i * P + 8, cy = OY + 8; for (int[] q : new int[][]{{-1, -3}, {0, -3}, {1, -3}, {2, -2}, {1, -1}, {0, 0}, {0, 2}}) c[cx + q[0] + (cy + q[1]) * 128] = 119; }
		return c;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("/gamemode survival @a");
			context.waitTicks(40); GuiMod.pretend = true;
			// the pause screen as hanging signs
			for (Skin look : new Skin[]{Skin.BLOSSOM, Skin.DRAGON, Skin.STORYBOOK, Skin.SUPERIOR}) {
				context.runOnClient(mc -> { Skin.use(look); mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)); });
				context.getInput().setCursorPos(800, 395);
				context.waitTicks(5);
				context.takeScreenshot("8-pause-" + look.name().toLowerCase());
				context.setScreen(() -> null);
			}
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); Skin.use(Skin.GOLD); mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)); });
			context.waitTicks(5);
			context.takeScreenshot("8-pause-scale4");
			context.runOnClient(mc -> { GuiMod.config().pauseSigns = false; mc.options.guiScale().set(3); mc.resizeGui(); });
			context.waitTicks(5);
			context.takeScreenshot("8-pause-normal");
			context.setScreen(() -> null);
			context.runOnClient(mc -> { GuiMod.config().pauseSigns = true; Skin.use(Skin.BLOSSOM); });
		}
	}
}
