package com.sakirablossom.sbpchart.test;

import com.sakirablossom.sbp.SbpMod;
import com.sakirablossom.sbpchart.ChartMod;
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
			// the SkyBlock Level: from your own line in the player list, and from the SkyBlock Menu
			context.runOnClient(mc -> SbpMod.testTab("[300] SomebodyElse", "Players (12)", "[6] %s")); context.waitTicks(45); String six = context.computeOnClient(mc -> SbpMod.testKnown() + " | " + ChartMod.testBook("", ""));
			context.runOnClient(mc -> SbpMod.testTab("[300] SomebodyElse", "[25] \u2665 [MVP+] %s \u2672")); context.waitTicks(45); String more = context.computeOnClient(mc -> SbpMod.testKnown() + " | " + ChartMod.testBook("", ""));
			world.getServer().runOnServer(server -> {
				SimpleContainer c = new SimpleContainer(54);
				ItemStack st = new ItemStack(Items.WHEAT); st.set(DataComponents.CUSTOM_NAME, Component.literal("\u00A7aSkyBlock Leveling"));
				st.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(java.util.List.of(Component.literal("\u00A77Your SkyBlock Level: \u00A78[\u00A7f101\u00A78]")))); c.setItem(22, st);
				server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, c), Component.literal("SkyBlock Menu")));
			});
			context.waitTicks(25); context.setScreen(() -> null); context.waitTicks(3);
			String hundred = context.computeOnClient(mc -> SbpMod.testKnown() + " | " + ChartMod.testBook("", ""));
			System.out.println("SBLEVEL " + six + " || " + more + " || " + hundred);
			if (!six.contains("sblevel=6}") || !more.contains("sblevel=25}") || !hundred.contains("sblevel=101}")) throw new AssertionError("The SkyBlock Level: " + six + " || " + more + " || " + hundred);
			// start over and back again, in the tracker and in the quest book
			String book = context.computeOnClient(mc -> { SbpMod.testReset("yes"); SbpMod.testReset("undo"); return ChartMod.testBook("m1:first-titanium-found", "here"); });
			context.runOnClient(mc -> SbpMod.testReset("")); context.waitTicks(5); context.takeScreenshot("t-reset-ask");
			String zero = context.computeOnClient(mc -> { SbpMod.testReset("yes"); return SbpMod.testKnown() + " | " + ChartMod.testBook("", ""); });
			context.waitTicks(5); context.takeScreenshot("t-reset-done");
			String again = context.computeOnClient(mc -> { SbpMod.testChat("SKILL LEVEL UP Combat 12\u279C13"); SbpMod.testReset("yes"); SbpMod.testReset("undo"); return SbpMod.testKnown() + " | " + ChartMod.testBook("", ""); });
			String nothing = context.computeOnClient(mc -> { SbpMod.testReset("undo"); return SbpMod.testKnown() + " | " + ChartMod.testBook("", ""); });
			System.out.println("RESET book " + book + " || zero " + zero + " || back " + again + " || twice " + nothing);
			if (!zero.contains("skills {} collections {}") || !zero.endsWith("steps 0 souls 0")) throw new AssertionError("Start over should leave nothing: " + zero);
			if (!again.endsWith(book) || !again.contains("wheat=10") || !again.contains("farming=25") || !nothing.equals(again)) throw new AssertionError("Undo should bring everything back: " + book + " || " + again + " || " + nothing);
			// two profiles: the book turns to the one you play on, each keeps its goal, and a minion in the inventory reaches the goal
			context.runOnClient(mc -> { SbpMod.testChat("You are playing on profile: Pear"); SbpMod.testChat("Profile ID: 11111111-2222-3333-4444-555555555555"); }); context.waitTicks(90);
			String pear = context.computeOnClient(mc -> ChartMod.testGoal("start:potato-minion"));
			context.runOnClient(mc -> { SbpMod.testChat("You are playing on profile: Lemon"); SbpMod.testChat("Profile ID: 99999999-2222-3333-4444-555555555555"); }); context.waitTicks(130);
			String lemon = context.computeOnClient(mc -> ChartMod.testGoal(""));
			world.getServer().runOnServer(server -> { ItemStack st = new ItemStack(Items.PLAYER_HEAD); st.set(DataComponents.CUSTOM_NAME, Component.literal("\u00A79Potato Minion IV")); server.getPlayerList().getPlayers().getFirst().getInventory().setItem(2, st); });
			context.waitTicks(150);
			String had = context.computeOnClient(mc -> ChartMod.testGoal("") + " " + SbpMod.testKnown());
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().clearContent());
			context.runOnClient(mc -> { SbpMod.testChat("You are playing on profile: Pear"); SbpMod.testChat("Profile ID: 11111111-2222-3333-4444-555555555555"); }); context.waitTicks(130);
			String back = context.computeOnClient(mc -> ChartMod.testGoal(""));
			System.out.println("PROFILES " + pear + " | " + lemon + " | " + had + " | " + back);
			if (!pear.equals("Pear goal start:potato-minion") || !lemon.equals("Lemon goal start:potato-minion") || !had.startsWith("Lemon goal  ") || !had.contains("min.potato=4") || !back.equals("Pear goal start:potato-minion")) throw new AssertionError("The book should follow the profile: " + pear + " | " + lemon + " | " + had + " | " + back);
			context.runOnClient(mc -> SbpMod.testOn(false));
			for (String s : new String[]{none, first, skills, all, chat}) System.out.println("TRACKER " + s);
			if (!none.startsWith("ironman skills {} collections {}") || !first.contains("collections {}") || !skills.contains("skills {farming=25, mining=17}") || !all.contains("collections {carrot=7, coal=4, cobble=5, wheat=9}") || !chat.contains("combat=12") || !chat.contains("wheat=10"))
				throw new AssertionError("What the tracker reads: " + none + " | " + first + " | " + skills + " | " + all + " | " + chat);
		}
	}
}
