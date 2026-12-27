package com.sakirablossom.sbpgui.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.sakirablossom.sbpgui.GuiMod;
import com.sakirablossom.sbpgui.NpcTalk;
import com.sakirablossom.sbpgui.Skin;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/** The answers to a character in the middle of the screen. */
public final class TalkShots implements FabricClientGameTest {
	private static void tell(TestSingleplayerContext world, Component c) { world.getServer().runOnServer(s -> s.getPlayerList().broadcastSystemMessage(c, false)); }
	private static Component npc(String name, String words) { return Component.literal("\u00A7e[NPC] " + name + "\u00A7f: " + words); }
	/** The way Hypixel sends it: a yellow question and the answers in brackets, each with its click. */
	private static Component ask(boolean command, String... answers) {
		MutableComponent c = Component.literal("Select an option: ").withStyle(ChatFormatting.YELLOW);
		for (int i = 0; i < answers.length; i++) {
			ClickEvent click = command ? new ClickEvent.RunCommand("/selectnpcoption test r_1_" + i) : new ClickEvent.Custom(Identifier.fromNamespaceAndPath("hypixel", "dialogue"), Optional.of(StringTag.valueOf("option_" + i)));
			c.append(Component.literal("[" + answers[i] + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(click))).append(" ");
		}
		return c;
	}
	private static String on(ClientGameTestContext context) { return context.computeOnClient(mc -> mc.gui.screen() instanceof NpcTalk.TalkScreen t ? t.testAnswers() : String.valueOf(mc.gui.screen())); }

	/** Every line that reached the chat. */
	private static final java.util.List<String> chat = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static int asked() { return (int) chat.stream().filter(l -> l.contains("Select an option")).count(); }
	private static void click(ClientGameTestContext context, int i, boolean press) {
		int[] p = context.computeOnClient(mc -> ((NpcTalk.TalkScreen) mc.gui.screen()).testSpot(i));
		context.getInput().setCursorPos(p[0] * 3, p[1] * 3); context.waitTicks(2);
		if (press) { context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT); context.waitTicks(2); }
	}
	/** What went out, and that the window is gone. */
	private static void gave(ClientGameTestContext context, String want) {
		context.waitTicks(4);
		String sent = context.computeOnClient(mc -> NpcTalk.testSent);
		System.out.println("TALK gave " + sent + ", screen " + on(context));
		if (want.isEmpty() ? !sent.isEmpty() : !sent.contains(want)) throw new AssertionError("The answer should be '" + want + "', but it is '" + sent + "'");
		if (!on(context).equals("null")) throw new AssertionError("The window should be closed, but: " + on(context));
		context.runOnClient(mc -> NpcTalk.testSent = "");
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (Only.not("talk")) return;
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			GuiMod.pretend = true;
			net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) chat.add(message.getString()); });
			world.getServer().runCommand("/gamemode survival @a"); world.getServer().runCommand("/effect give @a night_vision infinite 0 true"); world.getServer().runCommand("/execute as @p at @s run tp @s ~ ~ ~ 0 5"); context.waitTicks(5);
			world.getServer().runCommand("/execute at @p run summon mannequin ~ ~ ~3 {Rotation:[180f,0f],immovable:1b}"); context.waitTicks(20);
			String[] three = {"Yes, tell me more!", "How do I sell something?", "Not now"};
			int shot = 0;
			for (Skin s : new Skin[]{Skin.WOOD, Skin.STORYBOOK, Skin.BLOSSOM}) {
				context.runOnClient(mc -> Skin.use(s));
				tell(world, npc("Auctioneer", "Welcome to the Auction House!")); tell(world, npc("Auctioneer", "Would you like to know what kind of auctions we have in store?"));
				boolean one = s == Skin.WOOD;
				tell(world, one ? ask(false, "Sure...") : ask(false, three));
				context.waitTicks(12);
				String at = on(context);
				if (!at.equals(one ? "Sure..." : String.join(" | ", three))) throw new AssertionError("The answers in the window: " + at);
				click(context, 0, false); context.takeScreenshot("k" + shot++ + "-" + s.name().toLowerCase());
				if (one) context.getInput().pressKey(InputConstants.KEY_1); else click(context, 1, true);
				gave(context, "option_" + (one ? 0 : 1));
			}
			// a line with a command behind it, and [YES] [NO]
			tell(world, npc("Bruuh", "You can get access to my house for 1,000,000 coins! Do you want access? Think about it well, because this is a very long sentence that needs more than one line, and even more than two of them."));
			tell(world, Component.literal("\nSelect an option: ").withStyle(ChatFormatting.YELLOW).append(Component.literal("\u00A7a[YES] ").withStyle(x -> x.withClickEvent(new ClickEvent.RunCommand("/selectnpcoption bruuh r_1_1")))).append(Component.literal("\u00A7c[NO]").withStyle(x -> x.withClickEvent(new ClickEvent.RunCommand("/selectnpcoption bruuh r_1_2")))));
			context.waitTicks(12); context.takeScreenshot("k3-yes-no");
			if (!on(context).equals("YES | NO")) throw new AssertionError("YES and NO: " + on(context));
			context.getInput().pressKey(InputConstants.KEY_2); gave(context, "/selectnpcoption bruuh r_1_2");
			// a key in the very first moment doesn't count
			tell(world, ask(false, three));
			for (int i = 0; i < 40 && !on(context).startsWith("Yes"); i++) context.waitTick();
			context.runOnClient(mc -> mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_1, 0, 0)));
			if (!on(context).startsWith("Yes")) throw new AssertionError("A key in the first moment should not answer");
			context.waitTicks(10);
			// Esc: the line goes into the chat, and nothing is sent
			if (asked() != 0) throw new AssertionError("The question should not be in the chat while the window shows it: " + chat);
			context.runOnClient(mc -> NpcTalk.testSent = ""); context.getInput().pressKey(InputConstants.KEY_ESCAPE); context.waitTicks(4); context.takeScreenshot("k4-in-the-chat");
			gave(context, "");
			if (asked() != 1 || !chat.getLast().contains("[Not now]")) throw new AssertionError("Esc should put the line into the chat, once: " + chat);
			// while a menu is open it waits, and comes when that one is closed
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(3);
			tell(world, ask(false, "Later")); context.waitTicks(10);
			if (on(context).equals("Later")) throw new AssertionError("The window should wait until the menu is closed");
			context.setScreen(() -> null); context.waitTicks(12);
			if (!on(context).equals("Later")) throw new AssertionError("The window should come after the menu, but: " + on(context));
			context.runOnClient(mc -> { mc.options.guiScale().set(4); mc.resizeGui(); Skin.use(Skin.DRAGON); }); context.waitTicks(4); context.takeScreenshot("k5-scale4");
			context.getInput().pressKey(InputConstants.KEY_1); gave(context, "option_0");
			context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); GuiMod.config().npcTalk = false; });
			tell(world, ask(false, "In the chat")); context.waitTicks(10);
			if (!on(context).equals("null")) throw new AssertionError("With the setting off nothing should open, but: " + on(context));
			if (asked() != 2) throw new AssertionError("With the setting off the question belongs in the chat: " + chat);
			context.runOnClient(mc -> GuiMod.config().npcTalk = true);
			context.setScreen(() -> null);
		}
	}
}
