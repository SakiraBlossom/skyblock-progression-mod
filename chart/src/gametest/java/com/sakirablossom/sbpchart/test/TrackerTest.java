package com.sakirablossom.sbpchart.test;

import com.sakirablossom.sbp.SbpMod;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Does the tracker read the menus in the real game? The test server opens them like Hypixel does, with Roman and with normal numbers. */
public final class TrackerTest implements FabricClientGameTest {
	private static void menu(ClientGameTestContext context, TestSingleplayerContext world, String title, String... names) {
		world.getServer().runOnServer(server -> {
			SimpleContainer c = new SimpleContainer(54);
			for (int i = 0; i < 54; i++) { ItemStack st = new ItemStack(i < names.length ? Items.WHEAT : Items.PAPER); st.set(DataComponents.CUSTOM_NAME, Component.literal(i < names.length ? names[i] : " ")); c.setItem(i, st); }
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, c), Component.literal(title)));
		});
		context.waitTicks(25);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(30);
			context.runOnClient(mc -> SbpMod.testOn(true)); context.waitTicks(25);
			context.runOnClient(mc -> SbpMod.testChat("Profile ID: 11111111-2222-3333-4444-555555555555")); context.waitTicks(25);
			String none = context.computeOnClient(mc -> SbpMod.testKnown());
			menu(context, world, "Collections", "\u00A7aFarming Collections", "\u00A7aMining Collections"); String first = context.computeOnClient(mc -> SbpMod.testKnown());
			menu(context, world, "Your Skills", "\u00A7aFarming XXV", "\u00A7aMining 17", "\u00A7aCombat"); String skills = context.computeOnClient(mc -> SbpMod.testKnown());
			menu(context, world, "Farming Collections", "\u00A7eWheat IX", "\u00A7eCarrot 7", "\u00A7cPumpkin", "\u00A7aGo Back", "\u00A7aPage 2"); menu(context, world, "Mining Collections", "\u00A7eCobblestone 5", "\u00A7eCoal IV");
			context.setScreen(() -> null); context.waitTicks(5);
			String all = context.computeOnClient(mc -> SbpMod.testKnown());
			context.runOnClient(mc -> SbpMod.testStatus()); context.waitTicks(5); context.takeScreenshot("t-status");
			context.runOnClient(mc -> { SbpMod.testChat("SKILL LEVEL UP Combat 11\u279C12"); SbpMod.testChat("COLLECTION LEVEL UP Wheat 9\u279C10"); }); String chat = context.computeOnClient(mc -> SbpMod.testKnown());
			context.runOnClient(mc -> SbpMod.testOn(false));
			for (String s : new String[]{none, first, skills, all, chat}) System.out.println("TRACKER " + s);
			if (!none.startsWith("ironman skills {} collections {}") || !first.contains("collections {}") || !skills.contains("skills {farming=25, mining=17}") || !all.contains("collections {carrot=7, coal=4, cobble=5, wheat=9}") || !chat.contains("combat=12") || !chat.contains("wheat=10"))
				throw new AssertionError("What the tracker reads: " + none + " | " + first + " | " + skills + " | " + all + " | " + chat);
		}
	}
}
