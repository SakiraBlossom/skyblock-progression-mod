package com.sakirablossom.dubbing.test;

import com.sakirablossom.dubbing.DubbingMod;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.util.List;

/** Lets made-up characters talk and checks what gets written down. */
public final class DubbingTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			String name = context.computeOnClient(mc -> mc.player.getGameProfile().name());
			for (String s : new String[]{"\u00A7e[NPC] Test Farmer\u00A7f: Good morning, " + name + "! Lovely day.", "[NPC] Test Farmer: Good morning, " + name + "! Lovely day.", "[NPC] Test Miner: Mind your head: low ceiling!", "Someone: [NPC] Fake: not a character"})
				world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal(s), false));
			context.waitTicks(20);
			List<String> l = Files.readAllLines(DubbingMod.LINES);
			System.out.println("LINES " + l);
			if (l.size() != 3 || !l.get(1).contains("Good morning, {player}! Lovely day.") || !l.get(2).contains("Mind your head: low ceiling!")) throw new AssertionError("Lines written down: " + l);
			double sec = DubbingMod.testRecording("[NPC] Test Miner: Mind your head: low ceiling!");
			System.out.println("RECORDING seconds " + sec);
			if (sec < 1 || sec > 4) throw new AssertionError("Recording length: " + sec);
			world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("[NPC] Test Miner: Mind your head: low ceiling!"), false));
			context.waitTicks(40);
		} catch (java.io.IOException e) { throw new AssertionError(e); }
	}
}
