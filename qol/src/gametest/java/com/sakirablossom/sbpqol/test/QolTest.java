package com.sakirablossom.sbpqol.test;

import com.sakirablossom.sbpqol.ChatSwitch;
import com.sakirablossom.sbpqol.QolMod;
import com.sakirablossom.sbpqol.QolScreen;
import com.sakirablossom.sbpqol.Tidy;
import com.sakirablossom.sbpqol.Zoom;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/** Zooms in the real game and picks a chat with the buttons. */
public final class QolTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.runOnClient(mc -> QolMod.pretend = true);
			world.getServer().runCommand("/time set noon");
			world.getServer().runCommand("/execute at @a run fill ~-2 ~ ~8 ~2 ~4 ~8 minecraft:bricks");
			world.getServer().runCommand("/execute at @a run setblock ~ ~2 ~7 minecraft:lantern");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 -8");
			context.waitTicks(40);

			// the zoom: the field of view gets narrower while the key is held, the wheel makes it narrower still, and letting go brings it back
			float plain = context.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
			context.takeScreenshot("q1-zoom-off");
			context.runOnClient(mc -> Zoom.testHeld = true); context.waitTicks(30);
			float zoomed = context.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
			context.takeScreenshot("q2-zoom-on");
			boolean wheel = context.computeOnClient(mc -> Zoom.scroll(4)); context.waitTicks(30);
			float closer = context.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
			System.out.println("ZOOM " + plain + " -> " + zoomed + " -> " + closer + " | " + context.computeOnClient(mc -> Zoom.testState()));
			context.takeScreenshot("q3-zoom-wheel");
			context.runOnClient(mc -> Zoom.testHeld = false); context.waitTicks(30);
			float back = context.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
			if (!(zoomed < plain * .45f) || !wheel || !(closer < zoomed * .7f) || Math.abs(back - plain) > .5f) throw new AssertionError("Zoom: " + plain + " -> " + zoomed + " -> " + closer + " -> " + back);
			if (context.computeOnClient(mc -> Zoom.scroll(1))) throw new AssertionError("Without the key the wheel belongs to the hotbar");

			// the chat buttons: All, Party and Co-op over the chat box; a click picks where the next message goes
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(20);
			context.takeScreenshot("q4-chat-all");
			int high = context.computeOnClient(mc -> mc.gui.screen().height);
			int[] party = context.computeOnClient(mc -> ChatSwitch.testSpot(ChatSwitch.Channel.PARTY, mc.gui.screen().height));
			boolean hit = context.computeOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(party[0], party[1], new MouseButtonInfo(0, 0)), false));
			context.waitTicks(10);
			context.takeScreenshot("q5-chat-party");
			if (!hit || context.computeOnClient(mc -> ChatSwitch.now()) != ChatSwitch.Channel.PARTY) throw new AssertionError("A click on Party should pick the party chat (screen height " + high + ")");
			context.runOnClient(mc -> ((ChatScreen) mc.gui.screen()).handleChatInput("hello team", true)); context.waitTicks(10);
			String sent = context.computeOnClient(mc -> ChatSwitch.testSent);
			System.out.println("CHAT sent " + sent);
			if (!sent.equals("pc hello team")) throw new AssertionError("In the party chat a message goes out as /pc, but: " + sent);
			int[] coop = context.computeOnClient(mc -> ChatSwitch.testSpot(ChatSwitch.Channel.COOP, mc.gui.screen().height));
			context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(coop[0], coop[1], new MouseButtonInfo(0, 0)), false));
			context.runOnClient(mc -> ((ChatScreen) mc.gui.screen()).handleChatInput("hello island", true)); context.waitTicks(10);
			sent = context.computeOnClient(mc -> ChatSwitch.testSent);
			context.takeScreenshot("q6-chat-coop");
			if (!sent.equals("cc hello island")) throw new AssertionError("In the co-op chat a message goes out as /cc, but: " + sent);
			int[] all = context.computeOnClient(mc -> ChatSwitch.testSpot(ChatSwitch.Channel.ALL, mc.gui.screen().height));
			context.runOnClient(mc -> { ChatSwitch.testSent = ""; mc.gui.screen().mouseClicked(new MouseButtonEvent(all[0], all[1], new MouseButtonInfo(0, 0)), false); ((ChatScreen) mc.gui.screen()).handleChatInput("hello everyone", true); });
			context.waitTicks(10);
			if (!context.computeOnClient(mc -> ChatSwitch.testSent).isEmpty()) throw new AssertionError("In the All chat a message goes out as it is");
			context.setScreen(() -> null);

			// chat tidy-up: the lines that only repeat what you saw stay out, the rest comes through
			String[] out = {"This ability is on cooldown for 3s.", "There are blocks in the way!", "Your Implosion hit 3 enemies for 1,234,567.8 damage.", "You healed yourself for 120.5 health!", "Notch healed you for 80 health!",
				"Warped from the Spawn Teleport Pad to the Farm Teleport Pad!", "+5 Kill Combo +3% \u272F Magic Find", "Your Kill Combo has expired! You reached a 12 Kill Combo!"};
			String[] in = {"Notch: This ability is on cooldown for 3s.", "New buff: Gain +100 Mining Speed.", "Autopet equipped your [Lvl 100] Sheep! VIEW RULE", "You healed yourself", "Welcome to Hypixel SkyBlock!"};
			for (String s : out) if (!context.computeOnClient(mc -> Tidy.hide(s))) throw new AssertionError("Should stay out of the chat: " + s);
			for (String s : in) if (context.computeOnClient(mc -> Tidy.hide(s))) throw new AssertionError("Should come through: " + s);
			int before = context.computeOnClient(mc -> Tidy.testHidden);
			for (String s : new String[]{"\u00A7cThis ability is on cooldown for 2s.", "\u00A7aA line that stays"}) world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal(s), false));
			context.waitTicks(20);
			int after = context.computeOnClient(mc -> Tidy.testHidden);
			context.takeScreenshot("q7-chat-tidy");
			if (after != before + 1) throw new AssertionError("One of the two lines from the server should have been kept out, but " + (after - before));

			// the settings page
			context.setScreen(QolScreen::new); context.waitTicks(20);
			context.takeScreenshot("q8-settings");
			context.setScreen(() -> null);
		}
	}
}
