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
	static byte[] hypixelMap() {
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

	/** Which rooms can drop the next key, step by step through a small dungeon: entrance, a long room, the fairy room, a room, and the blood room. */
	private static String keyRooms() {
		byte[] c = new byte[128 * 128];
		final int S = 16, P = 20, O = 5;
		java.util.function.BiConsumer<int[], Integer> rect = (r, col) -> { for (int y = r[1]; y < r[1] + r[3]; y++) for (int x = r[0]; x < r[0] + r[2]; x++) c[x + y * 128] = (byte) (int) col; };
		java.util.function.BiConsumer<int[], Integer> room = (r, col) -> rect.accept(new int[]{O + r[0] * P, O + r[1] * P, S, S}, col);
		java.util.function.Supplier<String> now = () -> { String k = com.sakirablossom.sbpgui.Dungeon.testKeyRooms(c, S, O, O, false, false); return k.isEmpty() ? "none" : k; };
		java.util.List<String> out = new java.util.ArrayList<>();
		room.accept(new int[]{0, 0}, 30); rect.accept(new int[]{O + 6, O + S, 5, 4}, 63);                                             // the entrance and the way down
		room.accept(new int[]{0, 1}, 63); room.accept(new int[]{0, 2}, 63); rect.accept(new int[]{O, O + P + S, S, 4}, 63);           // a room of two squares
		room.accept(new int[]{1, 1}, 63); rect.accept(new int[]{O + S, O + P + 6, 4, 5}, 63);                                         // a side room: it has no key
		rect.accept(new int[]{O + S, O + 2 * P + 6, 4, 5}, 119); room.accept(new int[]{1, 2}, 85);                                    // a wither door, nobody knows what is behind it
		out.add(now.get());
		// the same with nothing at all drawn behind the door
		room.accept(new int[]{1, 2}, 0); out.add(now.get()); room.accept(new int[]{1, 2}, 85);
		// the team has the key; then the room is cleared
		String has = com.sakirablossom.sbpgui.Dungeon.testKeyRooms(c, S, O, O, true, false); out.add(has.isEmpty() ? "none" : has);
		c[O + 8 + (O + P + S + 1) * 128] = 34; out.add(now.get()); c[O + 8 + (O + P + S + 1) * 128] = 63;
		// the fairy room is entered without a key, and the wither door is behind it: the key is in the room before it. The side room was cleared
		room.accept(new int[]{0, 1}, 82); rect.accept(new int[]{O, O + P + S, S, 4}, 0); rect.accept(new int[]{O + 6, O + P + S, 5, 4}, 63); c[O + P + 8 + (O + P + 8) * 128] = 34;
		rect.accept(new int[]{O + S, O + 2 * P + 6, 4, 5}, 0); room.accept(new int[]{1, 2}, 0); room.accept(new int[]{1, 0}, 85);
		rect.accept(new int[]{O + S, O + P + 6, 4, 5}, 63);
		room.accept(new int[]{1, 1}, 85); rect.accept(new int[]{O + S, O + P + 6, 4, 5}, 119);
		out.add(now.get());
		// that door was opened and its room is known: no locked door is left on the map
		room.accept(new int[]{1, 1}, 63); out.add(now.get());
		// the last room before the blood room
		room.accept(new int[]{2, 1}, 74); rect.accept(new int[]{O + P + S, O + P + 6, 4, 5}, 63); room.accept(new int[]{3, 1}, 18); rect.accept(new int[]{O + 2 * P + S, O + P + 6, 4, 5}, 18);
		out.add(now.get());
		return String.join(" / ", out);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (Only.not("hud")) return;
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(mc -> mc.options.guiScale().set(3));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("/gamemode survival @a");
			world.getServer().runCommand("/difficulty hard");
			world.getServer().runCommand("/gamerule natural_health_regeneration false");
			world.getServer().runCommand("/item replace entity @a hotbar.0 with diamond_sword");
			world.getServer().runCommand("/item replace entity @a hotbar.1 with iron_pickaxe[damage=100]");
			world.getServer().runCommand("/item replace entity @a hotbar.2 with golden_apple 16");
			world.getServer().runCommand("/item replace entity @a hotbar.8 with nether_star");
			world.getServer().runCommand("/effect give @a speed 100");
			world.getServer().runCommand("/bossbar add test:boss \"Lapis Zombie Lord\"");
			world.getServer().runCommand("/bossbar set test:boss players @a");
			world.getServer().runCommand("/bossbar set test:boss color purple");
			world.getServer().runCommand("/bossbar set test:boss value 82");
			world.getServer().runCommand("/experience set @a 27 levels");
			world.getServer().runCommand("/experience set @a 50 points");
			context.waitTicks(40);
			context.takeScreenshot("0-vanilla");

			GuiMod.pretend = true;
			context.runOnClient(mc -> { Skin.use(Skin.BLOSSOM); GuiMod.config().style = Bars.Style.FRAMED; mc.player.getInventory().setSelectedSlot(1); });
			bar(world, "\u00A7c310/310\uE010     \u00A7a40\uE008 Defense     \u00A7b126/140\uE003 Mana");
			context.waitTicks(130);
			bar(world, "\u00A7c310/310\uE010     \u00A7a40\uE008 Defense     \u00A7b126/140\uE003 Mana");
			context.waitTicks(5);
			context.takeScreenshot("1-blossom-full");
			String kept = context.computeOnClient(mc -> GuiMod.STATS.health + "/" + GuiMod.STATS.maxHealth + " " + GuiMod.STATS.mana + "/" + GuiMod.STATS.maxMana);
			if (!kept.equals("310/310 126/140")) throw new AssertionError("Read from the action bar: " + kept);
			// the defense has its own bar, so its text goes too; what else Hypixel writes there stays, and without the bar the defense text comes back
			String barText = "\u00A7c310/310\uE010     \u00A7a3,015\uE008 Defense     \u00A7b126/140\uE003 Mana", barMore = "\u00A7c310/310\u2764     \u00A7a640\u2748 Defense     \u00A7b-45 Mana (\u00A76Instant Transmission\u00A7b)     \u00A7b126/140\u270E Mana";
			String barTexts = com.sakirablossom.sbpgui.Stats.without(barText, true) + "|" + com.sakirablossom.sbpgui.Stats.without(barText, false) + "|" + com.sakirablossom.sbpgui.Stats.without(barMore, true) + "|" + com.sakirablossom.sbpgui.Stats.without("\u00A7c310/310\u2764     \u00A774/7 Secrets", true, true) + "|" + com.sakirablossom.sbpgui.Stats.without("\u00A7c310/310\u2764     \u00A774/7 Secrets", true, false);
			if (!barTexts.equals("|\u00A7a3,015\uE008 Defense|\u00A7b-45 Mana (\u00A76Instant Transmission\u00A7b)||\u00A774/7 Secrets")) throw new AssertionError("The text above the hotbar: " + barTexts);

			world.getServer().runCommand("/damage @a[limit=1] 9");
			context.waitTicks(70);
			bar(world, "\u00A7c3,410/6,200\u2764     \u00A7b1,900/2,000\u270E Mana");
			context.runOnClient(mc -> Skin.use(Skin.CRYSTAL));
			context.waitTicks(5);
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			context.waitTicks(5);
			world.getServer().runCommand("/bossbar set test:boss value 64");
			context.waitTicks(9);
			context.takeScreenshot("2-crystal-starlight-55");

			world.getServer().runCommand("/damage @a[limit=1] 7");
			context.waitTicks(20);
			float hearts = context.computeOnClient(mc -> mc.player.getHealth());
			if (hearts != 4f) throw new AssertionError("Health after damage: " + hearts);
			bar(world, "\u00A7c2,400/12,000\u2764     \u00A7b1,900/2,000\u270E Mana");
			context.runOnClient(mc -> { Skin.use(Skin.GOLD); GuiMod.config().length = Bars.Length.LONG; });
			context.waitTicks(5);
			world.getServer().runCommand("/experience set @a 128 levels");
			world.getServer().runCommand("/experience set @a 10 points");
			context.waitTicks(3);
			world.getServer().runCommand("/bossbar set test:boss value 7");
			world.getServer().runCommand("/bossbar add test:two \"Objective: Talk to the Lazy Miner\"");
			world.getServer().runCommand("/bossbar set test:two players @a");
			world.getServer().runCommand("/bossbar set test:two color yellow");
			world.getServer().runCommand("/bossbar set test:two value 100");
			context.waitTicks(40);
			context.takeScreenshot("3-gold-prismatic-low"); context.runOnClient(mc -> GuiMod.config().quest = com.sakirablossom.sbpgui.Config.Quest.BAR); context.waitTicks(3); context.takeScreenshot("3-quest-bar"); context.runOnClient(mc -> GuiMod.config().quest = com.sakirablossom.sbpgui.Config.Quest.OFF); context.waitTicks(12); context.takeScreenshot("3-quest-off"); context.runOnClient(mc -> GuiMod.config().quest = com.sakirablossom.sbpgui.Config.Quest.BOX); context.waitTicks(3); for (int i = 0; i < 4; i++) { context.waitTicks(3); context.takeScreenshot("3-flow-" + i); }
			context.runOnClient(mc -> GuiMod.config().style = Bars.Style.HEARTS);
			context.waitTicks(2);
			world.getServer().runCommand("/experience set @a 9 levels");
			world.getServer().runCommand("/experience set @a 24 points");
			context.waitTicks(3);
			context.takeScreenshot("4-hearts-low");

			context.runOnClient(mc -> { Skin.use(Skin.BLOSSOM); GuiMod.config().style = Bars.Style.FRAMED; mc.options.guiScale().set(4); mc.resizeGui(); });
			context.waitTicks(5);
			context.takeScreenshot("5-scale-4");
			// Our key must not be used by the game itself.
			String keys = context.computeOnClient(mc -> java.util.Arrays.stream(mc.options.keyMappings).map(k -> k.getName() + "=" + k.saveString()).collect(java.util.stream.Collectors.joining(" ")));
			System.out.println("ALL KEYS " + keys);
			context.getInput().pressKey(InputConstants.KEY_H);
			context.waitForScreen(SettingsScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("6-settings");
			context.runOnClient(mc -> GuiMod.config().style = Bars.Style.HEARTS); context.waitTicks(12); context.takeScreenshot("6-settings-hearts"); context.runOnClient(mc -> GuiMod.config().style = Bars.Style.FRAMED);
			context.setScreen(() -> null);
			context.runOnClient(mc -> { GuiMod.config().numbers = false; GuiMod.config().length = Bars.Length.NORMAL; mc.options.guiScale().set(3); mc.resizeGui(); });
			bar(world, "\u00A7c2,400/12,000\u2764     \u00A7b1,900/2,000\u270E Mana");
			context.waitTicks(5);
			context.takeScreenshot("7-numbers-hidden");
			// a skill, a collection, the SkyBlock level go up: three looks, several levels as one, different things one after the other
			String up = "\u00A7r  \u00A7r\u00A7b\u00A7lSKILL LEVEL UP \u00A7r\u00A73Fishing \u00A7r\u00A78";
			context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testHold = true);
			for (int look = 1; look <= 3; look++) {
				int lk = look; context.runOnClient(mc -> { com.sakirablossom.sbpgui.LevelUp.testClear(); GuiMod.config().levelUp = lk; for (String s : new String[]{"XXIV\u279C\u00A7r\u00A73XXV", "XXV\u279C\u00A7r\u00A73XXVI", "XXVI\u279C\u00A7r\u00A73XXVII"}) com.sakirablossom.sbpgui.LevelUp.chat(up + s);
					com.sakirablossom.sbpgui.LevelUp.chat("\u00A7r  \u00A7r\u00A73\u00A7lSKYBLOCK LEVEL UP"); com.sakirablossom.sbpgui.LevelUp.chat("\u00A7r"); com.sakirablossom.sbpgui.LevelUp.chat("   \u00A7bLevel \u00A7895 \u27A1 \u00A78[\u00A7b96\u00A78]");
					com.sakirablossom.sbpgui.LevelUp.chat("  \u00A76\u00A7lCOLLECTION LEVEL UP \u00A7eLapis Lazuli \u00A78VI\u279C\u00A7eVII"); com.sakirablossom.sbpgui.LevelUp.chat("Someone: SKILL LEVEL UP Mining LX"); });
				context.waitTicks(12); context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(.3f)); context.waitTicks(3); String s1 = context.computeOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testState()); System.out.println("LEVELUP " + s1);
				if (!s1.equals("Skill level up: Fishing 27 (fishing_rod) | SkyBlock Level 96 | Lapis Lazuli 7 # 1")) throw new AssertionError("Level up: only the last level, the others wait, but: " + s1);
				for (float at : look == 1 ? new float[]{.18f, .45f, 1.25f, 2.0f} : new float[]{.4f, 1.3f}) { context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(at)); context.waitTicks(1); context.takeScreenshot("7l-level-up-" + look + "-" + Math.round(at * 100)); }
				context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(9)); context.waitTicks(8); context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(1.2f)); context.waitTicks(1); context.takeScreenshot("7l-level-up-" + look + "-second");
				context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(9)); context.waitTicks(8); String s3 = context.computeOnClient(mc -> { com.sakirablossom.sbpgui.LevelUp.testAt(1.2f); return com.sakirablossom.sbpgui.LevelUp.testState(); }); System.out.println("LEVELUP " + s3); context.waitTicks(1); context.takeScreenshot("7l-level-up-" + look + "-third");
				if (!s3.startsWith("Collection level up: Lapis Lazuli 7") || !s3.endsWith("# 3")) throw new AssertionError("Level up: three things, one after the other, but: " + s3);
			}
			// while a menu is open it waits
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.LevelUp.testClear(); GuiMod.config().levelUp = 1; com.sakirablossom.sbpgui.LevelUp.chat("SKILL LEVEL UP Taming I"); });
			context.setScreen(SettingsScreen::new); context.waitTicks(12); String wait = context.computeOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testState());
			context.setScreen(() -> null); context.waitTicks(12); context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(.3f)); context.waitTicks(3); wait += " / " + context.computeOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testState());
			if (!wait.equals("- | Taming 1 # 0 / Skill level up: Taming 1 (spawner) # 1")) throw new AssertionError("Level up: waits for the menu, but: " + wait);
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.LevelUp.testClear(); });
			// 300 points in a dungeon: a golden S+, in every look, also when the level-up show is off, and before anything else that waits
			for (int look : new int[]{0, 1, 2, 3}) {
				context.runOnClient(mc -> { com.sakirablossom.sbpgui.LevelUp.testClear(); GuiMod.config().levelUp = look; com.sakirablossom.sbpgui.LevelUp.chat("SKILL LEVEL UP Taming I"); com.sakirablossom.sbpgui.Dungeon.testReach(250, 280, 302, 305); });
				context.waitTicks(12); context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(1.25f)); context.waitTicks(2); context.takeScreenshot("7m-splus-" + look);
				String s4 = context.computeOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testState()); System.out.println("SPLUS " + s4);
				if (!s4.equals("S+ reached: Score 300" + (look == 0 ? "" : " | Taming 1") + " # 1")) throw new AssertionError("At 300 points the golden S+ shows, but: " + s4);
			}
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.LevelUp.testClear(); GuiMod.config().levelUp = 1; GuiMod.config().scoreSign = false; com.sakirablossom.sbpgui.Dungeon.testReach(250, 302); }); context.waitTicks(12);
			String off = context.computeOnClient(mc -> { GuiMod.config().scoreSign = true; return com.sakirablossom.sbpgui.LevelUp.testState(); });
			if (!off.equals("- # 0")) throw new AssertionError("The S+ sign is switched off, but: " + off);
			for (Skin look : Skin.values()) if (look != Skin.BLOSSOM) { context.runOnClient(mc -> { Skin.use(look); com.sakirablossom.sbpgui.LevelUp.testClear(); com.sakirablossom.sbpgui.LevelUp.chat("SKILL LEVEL UP Farming XXIV\u279CXXV"); }); context.waitTicks(12); context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testAt(1.3f)); context.waitTicks(1); context.takeScreenshot("7m-level-up-" + look.name().toLowerCase(java.util.Locale.ROOT)); }
			context.runOnClient(mc -> { Skin.use(Skin.BLOSSOM); com.sakirablossom.sbpgui.LevelUp.testClear(); com.sakirablossom.sbpgui.LevelUp.testHold = false; });
			// under water: the breath is in the middle of the screen; and so are the hearts of a horse
			world.getServer().runCommand("/execute as @a at @s run fill ~-1 ~ ~-1 ~1 ~2 ~1 minecraft:glass"); world.getServer().runCommand("/execute as @a at @s run fill ~ ~ ~ ~ ~2 ~ minecraft:water"); context.waitTicks(50);
			context.takeScreenshot("7b-breath");
			world.getServer().runCommand("/execute as @a at @s run fill ~-1 ~-1 ~-1 ~1 ~3 ~1 minecraft:air replace minecraft:glass"); world.getServer().runCommand("/execute as @a at @s run fill ~-3 ~-1 ~-3 ~3 ~3 ~3 minecraft:air replace minecraft:water"); context.waitTicks(5);
			world.getServer().runCommand("/execute at @a run summon horse ~ ~ ~ {Tame:1b,NoAI:1b,Tags:[\"ride\"],attributes:[{id:\"minecraft:max_health\",base:20}],Health:20f}"); world.getServer().runCommand("/ride @p mount @e[tag=ride,limit=1]"); context.waitTicks(10);
			context.takeScreenshot("7c-mount");
			world.getServer().runCommand("/ride @p dismount"); world.getServer().runCommand("/kill @e[tag=ride]"); context.waitTicks(25);
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.getInput().setCursorPos(1600, 48);
			context.waitTicks(3);
			context.takeScreenshot("8-inventory-hover");
			context.setScreen(() -> null);
			// the pause screen as hanging signs; the clock of the wind stands still for the pictures
			context.runOnClient(mc -> com.sakirablossom.sbpgui.PauseLook.testTime = 0);
			for (Skin look : new Skin[]{Skin.BLOSSOM, Skin.DRAGON, Skin.STORYBOOK, Skin.SUPERIOR}) {
				context.runOnClient(mc -> { Skin.use(look); mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)); });
				context.getInput().setCursorPos(800, 395);
				context.waitTicks(5);
				context.takeScreenshot("8-pause-" + look.name().toLowerCase());
				context.setScreen(() -> null);
			}
			for (double moment : new double[]{6.7, 8.5}) {      // a strong gust: to one side, and half a swing later to the other
				context.runOnClient(mc -> { com.sakirablossom.sbpgui.PauseLook.testTime = moment; Skin.use(Skin.BLOSSOM); mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)); });
				context.waitTicks(5);
				float far = context.computeOnClient(mc -> { float most = 0; for (var c : mc.gui.screen().children()) { float s = com.sakirablossom.sbpgui.PauseLook.sway(c); if (Math.abs(s) > Math.abs(most)) most = s; } return most; });
				System.out.println("WIND at " + moment + " s: " + far);
				if (Math.abs(far) < .6f || Math.abs(far) > 3f || far < 0 != moment < 7) throw new AssertionError("The signs in the wind: " + far + " at " + moment);
				context.takeScreenshot("8-pause-wind-" + (moment < 7 ? "a" : "b"));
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
			// the mana vat hanging from the hearts, in every mana look; full, so all 25 rows of water
			String[] max = {"300", "600", "1,200", "3,000", "6,000", "12,000"};
			for (int i = 0; i < max.length; i++) {
				final int n = i;
				bar(world, "\u00A7c2,400/12,000\u2764     \u00A7b" + max[i] + "/" + max[i] + "\u270E Mana");
				context.runOnClient(mc -> { GuiMod.config().numbers = n % 2 == 0; Skin.use(Skin.values()[n * 2 + 1]); GuiMod.config().style = Bars.Style.HEARTS; com.sakirablossom.sbpgui.ManaVat.testFilled = -1; });
				context.waitTicks(40);
				context.takeScreenshot("9-mana-" + i);
				int full = context.computeOnClient(mc -> com.sakirablossom.sbpgui.ManaVat.testFilled);
				if (full != 25) throw new AssertionError("The full vat under the hearts should hold 25 rows of water, but it holds " + full);
			}
			// The mana vat at the end of the health bar: empty, a third, two thirds and full, then in every mana look and with every theme.
			boolean keptBest = context.computeOnClient(mc -> GuiMod.config().keepBestLook);
			context.runOnClient(mc -> { GuiMod.config().numbers = true; GuiMod.config().style = Bars.Style.FRAMED; GuiMod.config().keepBestLook = false; });
			String[][] vats = {{"0", "300"}, {"100", "300"}, {"190", "300"}, {"300", "300"}, {"450", "600"}, {"700", "1,200"}, {"2,400", "3,000"}, {"1,500", "6,000"}, {"11,000", "12,000"}};
			int[] rowsOfWater = {0, 8, 16, 25};
			for (int i = 0; i < vats.length; i++) {
				final int n = i;
				context.runOnClient(mc -> { Skin.use(Skin.values()[n % Skin.values().length]); com.sakirablossom.sbpgui.ManaVat.testFilled = -1; });
				bar(world, "\u00A7c1,700/2,400\u2764     \u00A7b" + vats[i][0] + "/" + vats[i][1] + "\u270E Mana");
				context.waitTicks(60);
				context.takeScreenshot("9-vat-" + i);
				int water = context.computeOnClient(mc -> com.sakirablossom.sbpgui.ManaVat.testFilled);
				System.out.println("VAT " + vats[i][0] + "/" + vats[i][1] + " -> " + water + " rows of water");
				if (i < rowsOfWater.length && Math.abs(water - rowsOfWater[i]) > 1) throw new AssertionError("With " + vats[i][0] + " of " + vats[i][1] + " mana the vat should hold about " + rowsOfWater[i] + " of its 25 rows of water, but it holds " + water);
			}
			context.runOnClient(mc -> { Skin.use(Skin.WOOD); SettingsScreen.testTab("BARS"); });
			context.setScreen(SettingsScreen::new); context.waitTicks(8); context.takeScreenshot("9-vat-settings"); context.runOnClient(mc -> GuiMod.config().style = Bars.Style.HEARTS); context.waitTicks(12); context.takeScreenshot("9-vat-settings-hearts"); context.runOnClient(mc -> GuiMod.config().style = Bars.Style.FRAMED); context.setScreen(() -> null);
			context.runOnClient(mc -> { GuiMod.config().keepBestLook = keptBest; Skin.use(Skin.BLOSSOM); SettingsScreen.testTab("LOOK"); });
			context.runOnClient(mc -> GuiMod.config().style = Bars.Style.HEARTS);
			context.waitTicks(2);
			context.takeScreenshot("9-mana-hearts");
			world.getServer().runCommand("/effect give @a instant_health 1 1"); context.waitTicks(15); world.getServer().runCommand("/damage @a[limit=1] 0.5"); GuiMod.config().numbers = true;
			bar(world, "\u00A7c1,130/2,000\u2764     \u00A7b640/1,500\u270E Mana"); context.waitTicks(40); context.takeScreenshot("9-hearts-half");
			bar(world, "\u00A7c90/2,000\u2764     \u00A7b1,500/1,500\u270E Mana"); context.waitTicks(40); for (int i = 0; i < 12; i++) { context.waitTicks(3); context.takeScreenshot("9-wave-" + i); } context.takeScreenshot("9-hearts-last");
			for (String e : new String[]{"speed", "strength", "night_vision", "poison", "slowness"}) world.getServer().runCommand("/effect give @a[limit=1] " + e + " 600 0");
			context.waitTicks(10); context.takeScreenshot("9-effects");
			world.getServer().runCommand("/effect clear @a slowness"); context.waitTicks(10); context.takeScreenshot("9-effects-uneven");
			world.getServer().runCommand("/effect clear @a speed"); world.getServer().runCommand("/effect clear @a strength"); world.getServer().runCommand("/effect clear @a night_vision"); context.waitTicks(10); context.takeScreenshot("9-effects-bad");
			world.getServer().runCommand("/effect clear @a");
			// Hypixel's dungeon compass: a long line of blanks with short names in it, sent again and again while you turn
			for (String c : new String[]{"remove test:two", "remove test:boss", "add test:friend \"x\"", "set test:friend value 100", "set test:friend color yellow", "set test:friend players @a"}) world.getServer().runCommand("/bossbar " + c);
			context.runOnClient(mc -> BossBars.testName("Not", "Notch"));      // known by name only, not in the player list
			for (int i = 0; i <= 14; i++) {
				int turn = i * 9;                            // 150 degrees over 44 blanks
				world.getServer().runCommand("/tp @a[limit=1] ~ ~ ~ " + turn + " 0");
				StringBuilder line = new StringBuilder(" ".repeat(44));
				int[] who = {40, 75, 110}; String[] name = {"Not", "Pla", "\u2666"};
				for (int n = 0; n < 3; n++) { int at = Math.clamp(Math.round((.5f + (who[n] - turn) / 150f) * 44), 0, 41); line.replace(at, at + name[n].length(), name[n]); }
				world.getServer().runCommand("/bossbar set test:friend name {\"text\":\"" + line + "\",\"color\":\"green\"}");
				context.waitTicks(4);
				if (i % 4 == 2) context.takeScreenshot("9-compass-" + i / 4);
			}
			float span = context.computeOnClient(mc -> BossBars.testSpan());
			if (span < 125 || span > 175) throw new AssertionError("The compass should have learned about 150 degrees, but it is " + span);
			System.out.println("HEAD by name: " + context.computeOnClient(mc -> BossBars.testHead("Not")));
			// the other half of the circle: north-west to south
			for (int t : new int[]{179, -135, -90, -30}) {
				world.getServer().runCommand("/tp @a[limit=1] ~ ~ ~ " + t + " 0");
				world.getServer().runCommand("/bossbar set test:friend name {\"text\":\"" + " ".repeat(20) + "Bas" + " ".repeat(21) + "\",\"color\":\"green\"}");
				context.waitTicks(12); context.takeScreenshot("9-compass-turn" + t);
			}
			context.runOnClient(mc -> { mc.options.guiScale().set(2); mc.resizeGui(); }); context.waitTicks(3); context.takeScreenshot("9-compass-wide");
			// after the Watcher: the same bar, but not full any more and with a longer word in it
			world.getServer().runCommand("/bossbar set test:friend value 40");
			world.getServer().runCommand("/bossbar set test:friend name {\"text\":\"" + " ".repeat(14) + "Bas" + " ".repeat(10) + "Watcher" + " ".repeat(14) + "\",\"color\":\"red\"}");
			context.waitTicks(10); context.takeScreenshot("9-compass-watcher");
			if (!context.computeOnClient(mc -> BossBars.testCompass())) throw new AssertionError("The compass went away when its bar changed");
			world.getServer().runCommand("/bossbar set test:friend value 100"); context.runOnClient(mc -> { mc.options.guiScale().set(3); mc.resizeGui(); });
			// a real run on Hypixel: compass, then only "The Watcher" until the final boss, long after the Watcher is beaten
			for (String c : new String[]{"scoreboard objectives add dg dummy \"SKYBLOCK\"", "scoreboard objectives setdisplay sidebar dg", "team add dgt", "team modify dgt prefix \"The Catacombs (F3)\"", "team join dgt dgline", "scoreboard players set dgline dg 5"}) world.getServer().runCommand("/" + c);
			context.waitTicks(15);
			// the dungeon corner: Hypixel's map item, the team from the player list and the sidebar
			world.getServer().runOnServer(sv -> {
				var lv = sv.overworld();
				var map = net.minecraft.world.item.MapItem.create(lv, 0, 0, (byte) 0, false, false);
				// the marks Hypixel puts on its map: you as the frame mark, your living teammates as blue marks (a pixel of the map is one block here, and its middle is 0 0)
				map.set(net.minecraft.core.component.DataComponents.MAP_DECORATIONS, net.minecraft.world.item.component.MapDecorations.EMPTY
					.withDecoration("me", new net.minecraft.world.item.component.MapDecorations.Entry(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.FRAME, -6, -6, 90f))
					.withDecoration("mate1", new net.minecraft.world.item.component.MapDecorations.Entry(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.BLUE_MARKER, 14, -26, 0f))
					.withDecoration("mate2", new net.minecraft.world.item.component.MapDecorations.Entry(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.BLUE_MARKER, -26, 14, 180f)));
				var md = net.minecraft.world.item.MapItem.getSavedData(map, lv);
				// A map in Hypixel's colors: the green entrance, rooms (63), a puzzle (66), a trap (62), a miniboss (74), the fairy room (82), the blood room (18),
				// rooms nobody has seen (85, with Hypixel's "?"), rooms of two, three and four squares, doors, two locked wither doors (119), the blood door, and check marks.
				byte[] hm = hypixelMap();
				for (int q = 0; q < hm.length; q++) if (hm[q] != 0) md.setColor(q % 128, q / 128, hm[q]);
				sv.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, map);
			});
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testFeed(java.util.List.of("Party (4)", "[212] \u00A7bPlayer0 \u00A7f(Mage XXIV)", "Ult Cooldown: READY", "Revives: 0", "", "[187] \u00A7b[MVP] Notch \u2620 \u00A7f(Berserk XXI)", "Ult Cooldown: 12s", "Revives: 1", "",
				"[95] Alex \u00A7f(DEAD)", "[143] Steve_VeryLong16 \u00A7f(Archer XIX)", "Puzzles: (3)", " Three Weirdos: [\u2714] (Notch)", " Tic Tac Toe: [\u2716]", " ???: [\u2726]", "Team Deaths: 2", "Secrets Found: 7", "Crypts: 3", "Secrets Found: 23.5%", " Completed Rooms: 9"),
				java.util.List.of("12/21/26 m12A", "The Catacombs (F3)", "Time Elapsed: 05m 12s", "Cleared: 45% (132)", "[B] Notch 1,234\u2764", "[H] Alex DEAD", "[A] Steve_VeryLong16 987\u2764"), "Player0"));
			String floorNow = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testFloor());
			if (!floorNow.equals("Floor III: The Professor")) throw new AssertionError("The floor in words: " + floorNow);
			context.waitTicks(30);
			String run = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testTeam());
			if (!run.equals("Notch:Berserk:1,234 Alex:Healer:dead Steve_VeryLong16:Archer:987 | 05m 12s | 45% | 7 (23.5%) | 3 | 2 | 3")) throw new AssertionError("The dungeon team was read wrong: " + run);
			// the score by Hypixel's rules: 9 rooms done at 45% are 20 rooms, 11 count with the blood room and the boss; two puzzles open, two deaths, 3 crypts, 23.5% of the 50% of secrets F3 asks for
			String score = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testScore());
			System.out.println("SCORE " + score);
			if (!score.equals("F3 9 rooms -> 194 B | secrets 23 of 50%, 2 open puzzles, 3 of 5 crypts")) throw new AssertionError("The score of the run: " + score);
			// the ring when a run gets to S and to S+: once each, and S+ straight away also counts as S
			String reached = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testReach(194, 271, 280, 301, 305)) + " / " + context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testReach(250, 302, 275));
			context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testClear());
			if (!reached.equals("194: 271:S 280: 301:S+ 305: / 250: 302:S+ 275:")) throw new AssertionError("Reaching S and S+: " + reached);
			// the tip line: what the run needs next, step by step as Hypixel's chat tells it
			String firstTip = context.computeOnClient(mc -> { com.sakirablossom.sbpgui.Dungeon.testDoorsReset(); return com.sakirablossom.sbpgui.Dungeon.testNext(); });
			StringBuilder tips = new StringBuilder(firstTip);
			for (String line : new String[]{"[MVP+] Notch has obtained Wither Key!", "[MVP+] Notch opened a WITHER door!", "A Blood Key was picked up!", "The BLOOD DOOR has been opened!", "[BOSS] The Watcher: You have proven yourself. You may pass.", "[BOSS] The Professor: I was burdened with terrible news recently..."})
			{
				String tip = context.computeOnClient(mc -> { com.sakirablossom.sbpgui.Dungeon.chat(line); return com.sakirablossom.sbpgui.Dungeon.testNext(); });
				tips.append(" | ").append(tip);
			}
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testDoorsReset());
			System.out.println("TIPS " + tips);
			String status = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testStatus());
			System.out.println("STATUS " + status);
			if (!status.startsWith("[GUI] Floor F3, time 05m 12s, cleared 45%, rooms done 9, secrets 7 (23.5%), crypts 3, deaths 2, puzzles 3 (1 solved), team 3. / [GUI] Score about 194 (B). For more points: secrets 23 of 50%, 2 open puzzles, 3 of 5 crypts. Next: find the key for the next door. / [GUI] Shut doors seen: ")) throw new AssertionError("/sbpgui dungeon: " + status);
			if (!tips.toString().equals("Next: find the key for the next door | Next: open a wither door | Next: find the key for the next door | Next: open the blood door | Next: clear the blood room | Next: secrets and puzzles, then the boss | ")) throw new AssertionError("The tip line: " + tips);
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testMap())) throw new AssertionError("Hypixel's map did not arrive");
			// everyone's head is on the map: the two living teammates at Hypixel's marks, and you where you really stand (inside the room of your mark)
			context.waitTicks(40);
			String spots = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSpots());
			System.out.println("SPOTS " + spots);
			java.util.regex.Matcher sm = java.util.regex.Pattern.compile("^Notch:(\\d+),(\\d+) Steve_VeryLong16:(\\d+),(\\d+) Player0:(\\d+),(\\d+) exact$").matcher(spots);
			int[] want = {78, 38, 38, 78, 58, 58}, slack = {1, 1, 1, 1, 11, 11};
			boolean heads = sm.matches();
			for (int q = 0; heads && q < 6; q++) heads = Math.abs(Integer.parseInt(sm.group(q + 1)) - want[q]) <= slack[q];
			if (!heads) throw new AssertionError("The heads on the map are wrong: " + spots);
			// the map is drawn again by the mod: three rooms nobody has seen, two locked wither doors, the blood door, two white checks, a green one and a red cross
			String signs = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns());
			if (!signs.equals("???BGLLWWX")) throw new AssertionError("The signs on the map should be ???BGLLWWX but are " + signs);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.chat("The BLOOD DOOR has been opened!")); context.waitTicks(4);
			signs = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns());
			if (!signs.equals("???GLLWWX")) throw new AssertionError("An open blood door has no lock, but the signs are " + signs);
			context.runOnClient(mc -> GuiMod.config().mapNear = 0); context.waitTicks(30); context.takeScreenshot("9-map-stone");
			context.runOnClient(mc -> GuiMod.config().mapLook = 1); context.waitTicks(30); context.takeScreenshot("9-map-ink");
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns()).equals("???GLLWWX")) throw new AssertionError("The Ink look lost the signs");
			context.runOnClient(mc -> GuiMod.config().mapNear = 2); context.waitTicks(30); context.takeScreenshot("9-map-ink-close");
			context.runOnClient(mc -> GuiMod.config().mapLook = 2); context.waitTicks(30); context.takeScreenshot("9-map-hypixel");
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns()).isEmpty()) throw new AssertionError("Hypixel's own look has no signs of ours");
			context.runOnClient(mc -> GuiMod.config().mapLook = 0); context.waitTicks(30);
			// what the Secrets add-on would say: the secrets left in the rooms you have been in. One number per room in place of the white check;
			// none left is a green check; Hypixel's own green check wins over a number; a failed puzzle keeps its cross
			context.runOnClient(mc -> {
				int white = 0xFFFFFFFF, some = 0xFFFFE96B, done = 0xFF57E05A;
				com.sakirablossom.sbpgui.Dungeon.testLabels(java.util.List.of(
					new Object[]{30 + 1.5f * 20 + 2, 10 + 2, "\u2714", done, 16}, new Object[]{30 + 3.5f * 20 + 2, 10 + 2.5f * 20 + 2, "5", some, 16}, new Object[]{30 + 2, 10 + 3 * 20 + 2, "2", white, 16},
					new Object[]{30 + 20 + 2, 10 + 20 + 2, "1", some, 16}, new Object[]{30 + 2, 10 + 20 + 2, "2", white, 16}, new Object[]{30 + 2, 10 + 2 * 20 + 2, "1", white, 16}));
				GuiMod.config().mapNear = 0;
			});
			context.waitTicks(30);
			signs = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns());
			System.out.println("MAP numbers " + signs);
			if (!signs.equals("125???GGLLX")) throw new AssertionError("With the secrets left in six rooms the map should show 1, 2, 5, two green checks and the cross, but it shows " + signs);
			System.out.println("MAP pictures " + context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testPictures()));
			context.takeScreenshot("9-map-secrets-stone");
			// the key for the map, pressed in a dungeon: the dungeon map, big, in the middle; pressed again: put away
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.toggleBig()); context.waitTicks(30);
			context.takeScreenshot("9-map-big");
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testBig())) throw new AssertionError("The big dungeon map should be up");
			// it stands in the middle, also on a screen that is larger than the map can get
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.mostAcross = 700); context.waitTicks(10);
			String middle = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testMiddle());
			System.out.println("BIG MAP " + middle);
			context.takeScreenshot("d-big-map-large-screen");
			if (!middle.startsWith("middle")) throw new AssertionError("The big dungeon map is not in the middle: " + middle);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.mostAcross = 1024);
			// and you stand still: a held walking key does nothing
			var stood = context.computeOnClient(mc -> mc.player.position());
			context.getInput().holdKeyFor(InputConstants.KEY_W, 15);
			double walked = context.computeOnClient(mc -> mc.player.position().distanceTo(stood));
			if (walked > .05) throw new AssertionError("You can still walk with the big dungeon map open: " + walked);
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns()).equals(signs)) throw new AssertionError("The big map lost the signs");
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.toggleBig()); context.waitTicks(20);
			context.runOnClient(mc -> GuiMod.config().mapLook = 1); context.waitTicks(30); context.takeScreenshot("9-map-secrets-ink");
			context.runOnClient(mc -> GuiMod.config().mapNear = 2); context.waitTicks(30); context.takeScreenshot("9-map-secrets-ink-close");
			context.runOnClient(mc -> { GuiMod.config().mapLook = 0; com.sakirablossom.sbpgui.Dungeon.testLabels(null); }); context.waitTicks(30); context.takeScreenshot("9-map-secrets-stone-close-none");
			// the doors that are still shut get a marker: two wither doors and the blood door; with a wither key, the two wither doors say so
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.Dungeon.testDoorsReset(); GuiMod.config().doorMarkers = true; }); context.waitTicks(50);
			String doorMarks = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("DOOR MARKERS " + doorMarks);
			if (!doorMarks.contains("| doors 3 |")) throw new AssertionError("Two locked wither doors and the blood door are three doors to mark, but: " + doorMarks);
			// a key that lies on the ground has its own marker
			world.getServer().runCommand("/execute at @a run summon armor_stand ~3 ~ ~6 {NoGravity:1b,Invisible:1b,CustomNameVisible:1b,CustomName:\"Wither Key\",Tags:[\"sbpkey\"]}");
			world.getServer().runCommand("/execute at @a run summon armor_stand ~0.5 ~ ~6 {NoGravity:1b,Invisible:1b,CustomNameVisible:1b,CustomName:\"Blood Key\",Tags:[\"sbpkey\"]}"); context.waitTicks(30);
			doorMarks = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			context.takeScreenshot("9-door-key-on-the-ground");
			if (!doorMarks.contains("| doors 3 drop 2 |")) throw new AssertionError("The two keys on the ground should be marked, but: " + doorMarks);
			world.getServer().runCommand("/kill @e[tag=sbpkey]"); context.waitTicks(30);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.chat("RIGHT CLICK on a WITHER door to open it. This key can only be used to open 1 door!")); context.waitTicks(20);
			doorMarks = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			context.takeScreenshot(doorMarks.contains("| doors 3 key 2 |") ? "9-door-markers" : "9-door-markers-WRONG");
			// the same from the height a dungeon is at, so the doors are around you and not far above
			world.getServer().runCommand("/execute at @a run fill ~-1 ~128 ~-1 ~1 ~128 ~1 minecraft:stone");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~129 ~"); context.waitTicks(30);
			context.takeScreenshot("9-door-markers-at-height");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~-129 ~"); context.waitTicks(10);
			world.getServer().runCommand("/execute at @a run fill ~-1 ~128 ~-1 ~1 ~128 ~1 minecraft:air"); context.waitTicks(10);
			if (!doorMarks.contains("| doors 3 key 2 |")) throw new AssertionError("With a wither key the two wither doors should say so, but: " + doorMarks);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.chat("[MVP+] Notch opened a WITHER door!")); context.waitTicks(20);
			doorMarks = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!doorMarks.contains("| doors 3 |")) throw new AssertionError("A used key is gone, but: " + doorMarks);
			// a wither door that is open stays black on Hypixel's map. The world is asked: here no doorway holds coal blocks, so the locks go away
			String locked = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns());
			// rooms with a check mark on the map are cleared: your own is not, two rooms up is (white), the one up and to the left is (green), the one to the left has a red cross
			String clear = context.computeOnClient(mc -> { double px = mc.player.getX(), pz = mc.player.getZ(); StringBuilder b = new StringBuilder(); for (int[] q : new int[][]{{0, 0}, {0, -2}, {1, -2}, {-1, -1}, {-1, 0}, {3, 1}, {0, -1}}) b.append(com.sakirablossom.sbpgui.Dungeon.testCleared(px + q[0] * 32, pz + q[1] * 32) ? 'y' : 'n'); return b.toString(); });
			System.out.println("CLEARED " + clear);
			if (!clear.equals("nyyynyn")) throw new AssertionError("Which rooms are cleared: " + clear);
			// the next key: the blood door is still shut, and the room that touches it is the mini-boss room, one to the right of you. The wither doors have known rooms on both sides
			String keyRoom = context.computeOnClient(mc -> { double px = mc.player.getX(), pz = mc.player.getZ(); StringBuilder b = new StringBuilder(); for (int[] q : new int[][]{{0, 0}, {1, 0}, {2, 0}, {1, -1}, {0, -1}}) b.append(com.sakirablossom.sbpgui.Dungeon.testKeyRoom(px + q[0] * 32, pz + q[1] * 32) ? 'y' : 'n'); return b.toString(); });
			String keyRooms = keyRooms();
			System.out.println("KEY ROOM " + keyRoom + " / " + keyRooms);
			if (!keyRoom.equals("nynnn")) throw new AssertionError("The key for the blood door is in the room that touches it, but: " + keyRoom);
			if (!keyRooms.equals("0,1 0,2 / 0,1 0,2 / none / none / 0,2 / none / 2,1")) throw new AssertionError("The rooms with the next key on the drawn maps: " + keyRooms);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testDoorCheck = true); context.waitTicks(50);
			String unlocked = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testSigns());
			System.out.println("DOORS " + locked + " -> " + unlocked);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testDoorCheck = false);
			if (!locked.contains("L") || unlocked.contains("L")) throw new AssertionError("Open wither doors should lose their lock: " + locked + " -> " + unlocked);
			context.takeScreenshot("9-map-doors-open");
			doorMarks = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("DOOR MARKERS after " + doorMarks);
			if (doorMarks.contains("| doors 3") || doorMarks.contains("| doors 2")) throw new AssertionError("Open doors need no marker, but: " + doorMarks);
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.Dungeon.testDoorsReset(); GuiMod.config().doorMarkers = false; }); context.waitTicks(30);
			world.getServer().runCommand("/bossbar set test:friend name \"           \u00A7aC0s\u00A7aAKT\u00A7aBas          \u00A7c\u00A7l\u262C                      \""); context.waitTicks(10); context.takeScreenshot("9-run-0-three");
			context.runOnClient(mc -> GuiMod.config().roundMap = false); context.waitTicks(6); context.takeScreenshot("9-run-0-square"); context.runOnClient(mc -> GuiMod.config().roundMap = true);
			// the round map turns with you: looking north-west (yaw 135) turns it 45 degrees, so north-west is up
			world.getServer().runCommand("/tp @a[limit=1] ~ ~ ~ 135 0"); context.waitTicks(12);
			int turned = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testTurn());
			if (Math.abs(turned - 45) > 1) throw new AssertionError("Looking north-west should turn the map 45 degrees, but it is " + turned);
			context.takeScreenshot("9-run-0-turned");
			context.runOnClient(mc -> GuiMod.config().mapTurn = false); context.waitTicks(6);
			if (context.computeOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testTurn()) != 0) throw new AssertionError("With North up the map must not turn");
			context.takeScreenshot("9-run-0-north-up"); context.runOnClient(mc -> GuiMod.config().mapTurn = true);
			context.runOnClient(mc -> GuiMod.config().mapNear = 3); context.waitTicks(30); context.takeScreenshot("9-run-0-closest"); context.runOnClient(mc -> GuiMod.config().mapNear = 0); context.waitTicks(30); context.takeScreenshot("9-run-0-all-rooms"); context.runOnClient(mc -> GuiMod.config().mapNear = 2);
			context.runOnClient(mc -> GuiMod.config().plateSize = 3); context.waitTicks(30); context.takeScreenshot("9-run-0-huge"); context.runOnClient(mc -> GuiMod.config().plateSize = 1); context.waitTicks(30);
			world.getServer().runCommand("/bossbar set test:friend name \"\u00A7c\u00A7lThe Watcher\""); context.waitTicks(40); context.takeScreenshot("9-run-1-watcher");
			if (!context.computeOnClient(mc -> BossBars.testCompass())) throw new AssertionError("The dial went away at the Watcher");
			context.runOnClient(mc -> BossBars.chat("\u00A7c[BOSS] The Watcher\u00A7r\u00A7f: You have proven yourself. You may pass.")); context.waitTicks(40); context.takeScreenshot("9-run-2-after");
			if (!context.computeOnClient(mc -> BossBars.testCompass())) throw new AssertionError("The dial went away after the Watcher");
			if (context.computeOnClient(mc -> BossBars.testFight())) throw new AssertionError("The beaten Watcher still counts as a fight");
			world.getServer().runCommand("/bossbar set test:friend name \"\u00A7c\u00A7lThe Professor\""); context.waitTicks(40); context.takeScreenshot("9-run-3-boss");
			if (context.computeOnClient(mc -> BossBars.testCompass())) throw new AssertionError("The dial should make room for the final boss");
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testEnd()); world.getServer().runCommand("/item replace entity @a hotbar.8 with nether_star");
			world.getServer().runCommand("/scoreboard objectives remove dg"); context.waitTicks(15);
			// a full bar with something unknown
			world.getServer().runCommand("/bossbar set test:friend name \"Something new                      \""); context.waitTicks(40); context.takeScreenshot("9-friend");
			world.getServer().runCommand("/bossbar remove test:friend");
			String[] who = {"Barbarian Duke X", "\u00A7c\u00A7lRevenant Horror", "\u00A7c\u00A7lScarf", "Necron", "Superior Dragon", "Tarantula Broodfather", "The Watcher", "Magma Boss"};
			for (int i = 0; i < who.length; i += 2) {
				for (int k = 0; k < 2; k++) { String id = "test:w" + (i + k); world.getServer().runCommand("/bossbar add " + id + " \"" + who[i + k] + "\""); world.getServer().runCommand("/bossbar set " + id + " players @a"); world.getServer().runCommand("/bossbar set " + id + " value " + (k == 0 ? 100 : 80)); }
				context.waitTicks(30); context.takeScreenshot("9-emblems-" + i / 2);
				for (int k = 0; k < 2; k++) world.getServer().runCommand("/bossbar remove test:w" + (i + k));
				context.waitTicks(25);
			}

			// the finders: a marker of its own kind over the next blaze of the Blaze puzzle, a glowing mushroom, an invisibug's sparks, a lushlilac and a full sea lumie
			context.runOnClient(mc -> { var c = GuiMod.config(); c.findPuzzles = c.findMushrooms = c.findBugs = c.findPlants = true; });
			world.getServer().runCommand("/time set noon");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 8");
			int[] health = {7000, 12000, 9000};
			for (int i = 0; i < 3; i++) {
				world.getServer().runCommand("/execute at @a run summon blaze ~" + (i * 3 - 3) + " ~2 ~10 {NoAI:1b,NoGravity:1b,Silent:1b,PersistenceRequired:1b}");
				world.getServer().runCommand("/execute at @a run summon armor_stand ~" + (i * 3 - 3) + " ~4 ~10 {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"[Lv15] Blaze " + String.format("%,d", health[i]) + "/" + String.format("%,d", health[i]) + "\u2764\"}");
			}
			world.getServer().runCommand("/execute at @a run setblock ~-3 ~-1 ~4 mycelium");
			world.getServer().runCommand("/execute at @a run setblock ~-3 ~ ~4 red_mushroom");
			world.getServer().runCommand("/execute at @a run setblock ~2 ~ ~4 flowering_azalea");
			world.getServer().runCommand("/execute at @a run setblock ~4 ~ ~4 sea_pickle[pickles=4,waterlogged=false]");
			world.getServer().runCommand("/execute at @a run setblock ~5 ~ ~5 sea_pickle[pickles=2,waterlogged=false]");
			context.waitTicks(20);
			context.runOnClient(mc -> { var at = mc.player.blockPosition().offset(-3, 0, 4); com.sakirablossom.sbpgui.Finders.seen(net.minecraft.core.particles.ParticleTypes.ENTITY_EFFECT, at.getX() + .5, at.getY() + .3, at.getZ() + .5); });
			world.getServer().runCommand("/execute at @a run particle minecraft:crit ~ ~1.2 ~3 0 0 0 0 1 force");       // a real spark from the server, as an invisibug makes them
			context.waitTicks(12);
			String found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			context.takeScreenshot("f0-finders");
			if (!found.startsWith("blaze 3: 12000 then 9000 | mushrooms 1 | bugs 1 |")) throw new AssertionError("The finders should see three blazes (strongest first, as they hover low), one glowing mushroom and one invisibug, but: " + found);
			String finderStatus = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testStatus());
			System.out.println("FINDER STATUS " + finderStatus);
			if (!finderStatus.startsWith("[GUI] Finders on: ") || !finderStatus.contains("Puzzles") || !finderStatus.contains(" / [GUI] Seen now: mushrooms 1, ") || !finderStatus.contains(", invisibug sparks 1, ") || !finderStatus.contains(" / [GUI] Puzzle helpers: blaze 3: 12000 then 9000, ")) throw new AssertionError("/sbpgui finders: " + finderStatus);
			context.waitTicks(40);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			if (!found.contains("| lilacs 1 | lumies 1 |")) throw new AssertionError("The finders should see one lushlilac and one full sea lumie (not the half-grown one), but: " + found);
			context.runOnClient(mc -> GuiMod.config().findLook = 1); context.waitTicks(10); context.takeScreenshot("f2-finders-picture");
			context.runOnClient(mc -> { GuiMod.config().findLook = 0; GuiMod.config().findEverywhere = false; }); context.waitTicks(10); context.takeScreenshot("f1-finders-in-sight");
			// a lushlilac in your hand: from then on the bush's marker shows that very item (here a stand-in with the same name), and looking away puts the markers at the edge of the screen
			world.getServer().runCommand("/item replace entity @a hotbar.5 with sweet_berries[custom_name=\"Lushlilac\"]");
			context.runOnClient(mc -> GuiMod.config().findEverywhere = true); context.waitTicks(45); context.takeScreenshot("f5-finders-own-item");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 150 0"); context.waitTicks(15); context.takeScreenshot("f6-finders-at-the-edge");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 8"); world.getServer().runCommand("/item replace entity @a hotbar.5 with air"); context.waitTicks(10);
			context.waitTicks(100);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.contains("| mushrooms 0 | bugs 0 |")) throw new AssertionError("A glitter that isn't repeated should be forgotten after a few seconds, but: " + found);
			// Three Weirdos: three of them stand by their chests; the one whose line can only be true gets the marker on its chest, a liar's line changes nothing
			String[] three = {"Baxter", "Ardis", "Hope"};
			for (int i = 0; i < 3; i++) {
				world.getServer().runCommand("/execute at @a run setblock ~" + (i * 3 - 3) + " ~ ~6 chest");
				world.getServer().runCommand("/execute at @a run summon armor_stand ~" + (i * 3 - 3) + " ~ ~7 {NoGravity:1b,CustomNameVisible:1b,CustomName:\"" + three[i] + "\"}");
			}
			context.waitTicks(20);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testChat("\u00A7e[NPC] \u00A7cBaxter\u00A7f: My chest has the reward!"));
			context.waitTicks(10);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.endsWith("| chest none")) throw new AssertionError("A liar's line must not mark a chest, but: " + found);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testChat("\u00A7e[NPC] \u00A7cHope\u00A7f: My chest has the reward and I'm telling the truth!"));
			context.waitTicks(15);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			if (!found.endsWith("| chest Hope found")) throw new AssertionError("The truthful one's chest should be marked, but: " + found);
			context.takeScreenshot("f4-three-weirdos");
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testChat("\u00A7a\u00A7lPUZZLE SOLVED! \u00A7fYou solved the puzzle."));
			context.waitTicks(5);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.endsWith("| chest none")) throw new AssertionError("A solved puzzle needs no marker, but: " + found);
			// The egg hunt: a head with the lunch egg's skin is the lunch egg, any other head is nothing; a stand wearing it gets the blue marker until the chat says you have it
			String lunchSkin = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvN2FlNmQyZDMxZDgxNjdiY2FmOTUyOTNiNjhhNGFjZDg3MmQ2NmU3NTFkYjVhMzRmMmNiYzY3NjZhMDM1NmQwYSJ9fX0=", otherSkin = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMCJ9fX0=";
			if (com.sakirablossom.sbpgui.Finders.eggKind(lunchSkin) != 1 || com.sakirablossom.sbpgui.Finders.eggKind(otherSkin) != -1 || com.sakirablossom.sbpgui.Finders.eggKind("not a skin") != -1) throw new AssertionError("The lunch egg's skin must be known as egg 1 and other skins as none");
			context.runOnClient(mc -> GuiMod.config().findEggs = true);
			world.getServer().runCommand("/execute at @a run summon armor_stand ~-1 ~ ~3 {NoGravity:1b,Small:1b,Invisible:1b,equipment:{head:{id:\"minecraft:player_head\",components:{\"minecraft:profile\":{properties:[{name:\"textures\",value:\"" + lunchSkin + "\"}]}}}}}");
			context.waitTicks(25);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			boolean egg = found.contains("| eggs 1 |");
			context.takeScreenshot(egg ? "f9-egg-found" : "f9-egg-not-summoned");
			if (egg) {
				// on another island nothing of the last one may stay: no egg, and no beam of light over its old place
				context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testNewWorld()); context.waitTicks(2);
				found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
				if (!found.contains("| eggs 0 |") || context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.farBeams) != 0) throw new AssertionError("After a change of islands the old egg must be forgotten, but: " + found);
				context.waitTicks(12);
				context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testChat("\u00A7d\u00A7lHOPPITY'S HUNT \u00A77You found a \u00A79Chocolate Lunch Egg \u00A77in the bushes!"));
				context.waitTicks(15);
				found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
				if (!found.contains("| eggs 0 |")) throw new AssertionError("An egg you have collected needs no marker, but: " + found);
			}
			context.runOnClient(mc -> GuiMod.config().findEggs = false);
			// Tic Tac Toe: a board on a wall, two X in the top row and one O. The only move that doesn't lose is the square that blocks the row
			world.getServer().runCommand("/execute at @a run fill ~-7 ~1 ~5 ~-5 ~3 ~5 stone");
			int[][] frames = {{-7, 3}, {-6, 3}, {-6, 2}};
			for (int x = -7; x <= -5; x++) for (int y = 1; y <= 3; y++) {
				boolean frame = false;
				for (int[] f : frames) if (f[0] == x && f[1] == y) frame = true;
				world.getServer().runCommand("/execute at @a run " + (frame ? "summon item_frame ~" + x + " ~" + y + " ~4 {Facing:2b}" : "setblock ~" + x + " ~" + y + " ~4 stone_button[face=wall,facing=north]"));
			}
			context.runOnClient(mc -> { var me = mc.player.blockPosition(); com.sakirablossom.sbpgui.Finders.testPieces(java.util.Map.of(me.offset(-7, 3, 4), 'X', me.offset(-6, 3, 4), 'X', me.offset(-6, 2, 4), 'O')); });
			// Creeper Beams: a creeper with two pairs of lanterns across it and one lantern that belongs to no pair
			world.getServer().runCommand("/execute at @a run summon creeper ~8 ~ ~-8 {NoAI:1b,PersistenceRequired:1b,Silent:1b}");
			for (String at : new String[]{"~2 ~1 ~-8", "~14 ~1 ~-8", "~8 ~1 ~-14", "~8 ~1 ~-2", "~13 ~4 ~-5"}) world.getServer().runCommand("/execute at @a run setblock " + at + " sea_lantern");
			context.waitTicks(45);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			if (!found.contains("| ttt 3 move 0,2 |")) throw new AssertionError("Tic Tac Toe: with two X in the top row the move must be the third square of that row, but: " + found);
			if (!found.contains("| beams 2/2 |")) throw new AssertionError("Creeper Beams: two pairs of lanterns lie across the creeper, the fifth lantern belongs to none, but: " + found);
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 56 -12"); context.waitTicks(15);
			context.takeScreenshot("f7-tic-tac-toe");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 8"); context.waitTicks(5);
			world.getServer().runCommand("/execute at @a run setblock ~2 ~1 ~-8 prismarine"); world.getServer().runCommand("/execute at @a run setblock ~14 ~1 ~-8 prismarine");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ -135 -5"); context.waitTicks(30);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.contains("| beams 1/2 |")) throw new AssertionError("Creeper Beams: a pair that was hit (both prismarine) is done, but: " + found);
			context.takeScreenshot("f8-creeper-beams");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 8"); world.getServer().runCommand("/kill @e[type=creeper]"); world.getServer().runCommand("/kill @e[type=item_frame]");
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testPieces(null)); context.waitTicks(10);
			// Teleport Maze: six pads. Four hops use five of them, so the sixth is the one that is left
			for (String at : new String[]{"~-10 ~-1 ~-12", "~-4 ~-1 ~-12", "~-10 ~-1 ~-18", "~-4 ~-1 ~-18", "~-10 ~-1 ~-24", "~-4 ~-1 ~-24"}) world.getServer().runCommand("/execute at @a run setblock " + at + " end_portal_frame");
			for (String hop : new String[]{"~-9.5 ~ ~-11.5", "~6 ~ ~", "~-6 ~ ~-6", "~6 ~ ~", "~-6 ~ ~-6"}) { world.getServer().runCommand("/execute as @a at @s run tp @s " + hop); context.waitTicks(8); }
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ -40 20"); context.waitTicks(10);
			context.takeScreenshot(found.contains("| maze 5 used, last one found |") ? "g0-teleport-maze" : "g0-teleport-maze-WRONG");
			if (!found.contains("| maze 5 used, last one found |")) throw new AssertionError("Teleport Maze: after four hops over five of six pads the sixth must be the one left, but: " + found);
			world.getServer().runCommand("/execute as @a at @s run tp @s ~9.5 ~0.3 ~23.5 0 8"); context.waitTicks(15);       // a pad is lower than a whole block: drop back onto the ground
			// Ice Fill: a floor of three by three with two squares blocked and, a step higher, one of five by five. You walk from the small one to the large one
			world.getServer().runCommand("/execute as @a at @s run tp @s ~60 ~ ~60 -90 35"); context.waitTicks(20);
			for (String build : new String[]{"fill ~2 ~-1 ~-1 ~4 ~-1 ~1 ice", "setblock ~4 ~ ~-1 stone_bricks", "setblock ~2 ~ ~1 stone_bricks", "fill ~7 ~ ~-2 ~11 ~ ~2 ice"}) world.getServer().runCommand("/execute at @a run " + build);
			context.waitTicks(45);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			world.getServer().runCommand("/execute at @a run setblock ~-1 ~2 ~ glass"); world.getServer().runCommand("/execute as @a at @s run tp @s ~-1 ~3 ~ -90 40"); context.waitTicks(10);
			context.takeScreenshot(found.contains("| ice 2 of 2 floors, 30 steps |") ? "g1-ice-fill" : "g1-ice-fill-WRONG");
			if (!found.contains("| ice 2 of 2 floors, 30 steps |")) throw new AssertionError("Ice Fill: 6 steps over the small floor and 24 over the large one, but: " + found);
			// the first step is walked: its ice is packed now, and the walk is still the same
			world.getServer().runCommand("/execute at @a run fill ~3 ~-4 ~-1 ~3 ~-4 ~ packed_ice"); context.waitTicks(30);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.contains("| ice 2 of 2 floors, 30 steps |")) throw new AssertionError("Ice Fill: packed ice is still part of the floor, but: " + found);
			// Boulder: a chest, and a wall of seven boulders across the board. Two pushes get you through
			world.getServer().runCommand("/execute as @a at @s run tp @s ~1 ~-3 ~70 180 12"); context.waitTicks(20);
			for (String build : new String[]{"setblock ~ ~ ~-25 chest", "fill ~-10 ~ ~-15 ~10 ~2 ~-13 birch_planks"}) world.getServer().runCommand("/execute at @a run " + build);
			for (int x = -9; x <= 9; x += 3) world.getServer().runCommand("/execute at @a run setblock ~" + x + " ~ ~-12 stone_button[face=wall,facing=south]");
			context.waitTicks(45);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			world.getServer().runCommand("/execute at @a run setblock ~-5 ~1 ~-4 glass"); world.getServer().runCommand("/execute as @a at @s run tp @s ~-5 ~2 ~-4 180 25"); context.waitTicks(30);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			context.takeScreenshot(found.contains("| boulder 2 pushes |") ? "g2-boulder" : "g2-boulder-WRONG");
			if (!found.contains("| boulder 2 pushes |")) throw new AssertionError("Boulder: a wall of seven boulders takes two pushes, but: " + found);
			// the shy animals and the plants of the Torrhus Canyon: five animals that count and one red parrot that doesn't, a veilshroom, a full hive and a half-full one
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~-2 ~40 0 12"); context.waitTicks(20);
			context.runOnClient(mc -> GuiMod.config().findCritters = true);
			String still = "NoAI:1b,Silent:1b,PersistenceRequired:1b";
			for (String build : new String[]{"summon shulker ~-4 ~ ~7 {Color:13b," + still + "}", "summon turtle ~-2 ~ ~7 {" + still + "}", "summon axolotl ~ ~ ~7 {" + still + "}", "summon shulker ~2 ~ ~7 {Color:4b," + still + "}",
				"summon parrot ~4 ~ ~7 {Variant:1," + still + "}", "summon parrot ~6 ~ ~7 {Variant:0," + still + "}", "setblock ~-3 ~ ~4 crimson_fungus", "setblock ~3 ~ ~4 bee_nest[honey_level=5]", "setblock ~1 ~ ~4 bee_nest[honey_level=2]"})
				world.getServer().runCommand("/execute at @a run " + build);
			context.waitTicks(50);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			context.takeScreenshot(found.contains("| critters 5 | veilshrooms 1 | hives 1 |") ? "g3-critters" : "g3-critters-WRONG");
			if (!found.contains("| critters 5 | veilshrooms 1 | hives 1 |")) throw new AssertionError("Five shy animals (not the red parrot), one veilshroom and one full hive, but: " + found);
			world.getServer().runCommand("/execute at @a run kill @e[type=!player,distance=..25]"); context.waitTicks(25);
			// the Safari: a green shulker is a hideonfloor there, and a name tag that says SPARKLING marks a sparkling critter
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testIsland("Safari"));
			world.getServer().runCommand("/execute at @a run summon shulker ~-3 ~ ~7 {Color:13b," + still + "}");
			world.getServer().runCommand("/execute at @a run summon armor_stand ~2 ~1 ~7 {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"SPARKLING Rockmite\"}");
			// mining: an ender node (a block with five purple and five witch sparks over it), a corpse you can see and one behind a wall
			context.runOnClient(mc -> { GuiMod.config().findMining = true; });
			String corpse = "{NoBasePlate:1b,NoGravity:1b,equipment:{head:{id:\"minecraft:leather_helmet\",components:{\"minecraft:custom_data\":{id:\"%s\"}}}}}";
			for (String build : new String[]{"setblock ~ ~ ~5 end_stone", "summon armor_stand ~5 ~ ~6 " + String.format(corpse, "LAPIS_ARMOR_HELMET"), "fill ~-10 ~ ~5 ~-3 ~3 ~5 stone", "summon armor_stand ~-7 ~ ~7 " + String.format(corpse, "VANGUARD_HELMET")})
				world.getServer().runCommand("/execute at @a run " + build);
			context.waitTicks(25);
			context.runOnClient(mc -> {
				com.sakirablossom.sbpgui.Finders.testIsland("The End");
				var at = mc.player.blockPosition().offset(0, 0, 5);
				for (int i = 0; i < 5; i++) { com.sakirablossom.sbpgui.Finders.seen(net.minecraft.core.particles.ParticleTypes.PORTAL, at.getX() + .5, at.getY() + 1.25, at.getZ() + .5); com.sakirablossom.sbpgui.Finders.seen(net.minecraft.core.particles.ParticleTypes.WITCH, at.getX() + .5, at.getY() + 1.25, at.getZ() + .5); }
				com.sakirablossom.sbpgui.Finders.testIsland("Safari");
			});
			context.waitTicks(25);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			context.takeScreenshot(found.contains("| critters 2 |") && found.contains("| nodes 1 | corpses 1 |") ? "g4-safari-and-mining" : "g4-safari-and-mining-WRONG");
			if (!found.contains("| critters 2 |") || !found.contains("| nodes 1 | corpses 1 |")) throw new AssertionError("In the Safari a hideonfloor and a sparkling critter, one ender node, and only the corpse that can be seen, but: " + found);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testChat("  LAPIS CORPSE LOOT!  ")); context.waitTicks(15);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.contains("| corpses 0 |")) throw new AssertionError("A looted corpse needs no marker, but: " + found);
			// the haunted part of the Safari: a bat is a bloodbat, an item on show that glides in three ticks is a duplico (a head on show is not), a green box on show is a hideonfloor
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testBiome("haunted"));
			world.getServer().runCommand("/execute at @a run summon bat ~-1 ~1 ~5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
			world.getServer().runCommand("/execute at @a run summon item_display ~1 ~1 ~5 {item:{id:\"minecraft:stone\"},teleport_duration:3}");
			world.getServer().runCommand("/execute at @a run summon item_display ~3 ~1 ~5 {item:{id:\"minecraft:player_head\"},teleport_duration:3}");
			world.getServer().runCommand("/execute at @a run summon item_display ~-3 ~1 ~5 {item:{id:\"minecraft:green_shulker_box\"}}");
			context.waitTicks(40);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS haunted " + found);
			context.takeScreenshot(found.contains("| critters 5 |") ? "g4b-safari-haunted" : "g4b-safari-haunted-WRONG");
			if (!found.contains("| critters 5 |")) throw new AssertionError("In the haunted part a bloodbat, a duplico and a hideonfloor on show join the two from before, but: " + found);
			world.getServer().runCommand("/execute at @a run kill @e[type=bat,distance=..25]");
			world.getServer().runCommand("/execute at @a run kill @e[type=item_display,distance=..25]");
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Finders.testBiome(null)); context.waitTicks(20);
			// the mobs you must kill: a name tag with a star in it, and a bat
			context.runOnClient(mc -> GuiMod.config().mobMarkers = GuiMod.config().mobsEverywhere = true);
			world.getServer().runCommand("/execute at @a run summon armor_stand ~1 ~1 ~6 {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"\u272F Zombie Soldier 187.5k\u2764\"}");
			world.getServer().runCommand("/execute at @a run summon armor_stand ~-3 ~1 ~6 {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"CLICK HERE\"}");
			world.getServer().runCommand("/execute at @a run summon husk ~1 ~ ~6 {NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b,Tags:[\"body\"]}");
			// Hypixel sometimes leaves the name tag of a dead mob in the air: no body under it, no star. Also not when it hangs right next to one that lives
			for (String side : new String[]{"~4 ~1 ~6", "~1.9 ~1 ~6.2"}) world.getServer().runCommand("/execute at @a run summon armor_stand " + side + " {Invisible:1b,NoGravity:1b,Marker:1b,CustomNameVisible:1b,CustomName:\"\u272F Dead Soldier 240k\u2764\"}");
			world.getServer().runCommand("/execute at @a run summon bat ~-1 ~1 ~6 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
			// Hypixel draws a door that opens with bats nobody sees, one under each block: a bat that carries a block is no mob to mark
			world.getServer().runCommand("/execute at @a run summon bat ~0 ~2 ~6 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Passengers:[{id:\"minecraft:block_display\",block_state:{Name:\"minecraft:coal_block\"}}]}");
			context.waitTicks(20);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			System.out.println("FINDERS " + found);
			context.takeScreenshot(found.contains("| mobs 2 |") ? "g5-starred-mobs" : "g5-starred-mobs-WRONG");
			if (!found.contains("| mobs 2 |")) throw new AssertionError("A starred name tag and a bat are two mobs to mark (the bat that carries a block is none, and neither are the two tags without a body), but: " + found);
			// those two tags are not drawn any more; the one of the living mob and the sign are
			context.waitTicks(25); String gone = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testHidden()); context.takeScreenshot("g5a-dead-tags-hidden");
			if (!gone.equals("\u272F Dead Soldier 240k\u2764, \u272F Dead Soldier 240k\u2764")) throw new AssertionError("The tags of dead mobs should be hidden, and only those: " + gone);
			// the mob dies and its tag stays: the star goes, the bat stays
			world.getServer().runCommand("/kill @e[tag=body]"); context.waitTicks(45);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			context.takeScreenshot(found.contains("| mobs 1 |") ? "g5b-dead-mobs" : "g5b-dead-mobs-WRONG");
			if (!found.contains("| mobs 1 |")) throw new AssertionError("A dead mob gets no star, also when its name tag stays, but: " + found);
			gone = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testHidden());
			if (gone.split(", ").length != 3 || !gone.contains("Zombie Soldier")) throw new AssertionError("Now the tag of the mob that died should be hidden too: " + gone);
			context.runOnClient(mc -> GuiMod.config().hideDeadTags = false); context.waitTicks(5);
			gone = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testHidden()); context.runOnClient(mc -> GuiMod.config().hideDeadTags = true);
			if (!gone.isEmpty()) throw new AssertionError("Switched off, every tag should be back: " + gone);
			// in the boss room the crowd only watches: once the boss has spoken, no mob gets a marker
			// the points on top: the mimic (told by a teammate's mod), a prince and a bat (Hypixel says so itself), Paul as mayor; and a death counts as soon as the chat tells of it
			String[] sums = new String[6];
			java.util.function.BiConsumer<Integer, String> f6 = (rooms, cleared) -> com.sakirablossom.sbpgui.Dungeon.testFeed(java.util.List.of("Secrets Found: 60.0%", "Crypts: 5", " Completed Rooms: " + rooms), java.util.List.of("The Catacombs (F6)", "Time Elapsed: 06m 00s", "Cleared: " + cleared), "Player0");
			context.runOnClient(mc -> {
				com.sakirablossom.sbpgui.Dungeon.testDoorsReset(); f6.accept(30, "94% (270)");
				sums[0] = com.sakirablossom.sbpgui.Dungeon.testScore();
				com.sakirablossom.sbpgui.Dungeon.chat("\u00A79Party \u00A78> \u00A7a[VIP] Alex\u00A7f: Mimic dead!"); sums[1] = com.sakirablossom.sbpgui.Dungeon.testScore();
				com.sakirablossom.sbpgui.Dungeon.chat("A Prince falls. +1 Bonus Score"); com.sakirablossom.sbpgui.Dungeon.chat("A Bat has been slain. +1 Bonus Score"); sums[2] = com.sakirablossom.sbpgui.Dungeon.testScore();
				com.sakirablossom.sbpgui.Mayor.testPaul(true); sums[3] = com.sakirablossom.sbpgui.Dungeon.testScore(); com.sakirablossom.sbpgui.Mayor.testPaul(false);
				com.sakirablossom.sbpgui.Dungeon.chat(" \u2620 Alex was killed by Skeletor and became a ghost."); sums[4] = com.sakirablossom.sbpgui.Dungeon.testScore();
				// the Watcher is done, but Hypixel counts his room a few seconds later: the score must not dip in between
				com.sakirablossom.sbpgui.Dungeon.chat("[BOSS] The Watcher: You have proven yourself. You may pass."); sums[5] = com.sakirablossom.sbpgui.Dungeon.testScore(); f6.accept(31, "97% (280)"); sums[5] += " / " + com.sakirablossom.sbpgui.Dungeon.testScore();
				com.sakirablossom.sbpgui.Dungeon.testDoorsReset();
			});
			String points = java.util.Arrays.stream(sums).map(t -> t.replaceAll("F6 \\d+ rooms -> (\\d+) S\\+? \\|[^/]*", "$1")).collect(java.util.stream.Collectors.joining(" "));
			System.out.println("POINTS " + points + " || " + String.join(" ; ", sums));
			if (!points.equals("293 295 297 307 295 295/ 295")) throw new AssertionError("The points of the run: " + points + " || " + String.join(" ; ", sums));
			String paul = com.sakirablossom.sbpgui.Mayor.testPerk("{\"mayor\":{\"name\":\"Paul\",\"perks\":[{\"name\":\"Marauder\"},{\"name\":\"EZPZ\"}]}}") + " " + com.sakirablossom.sbpgui.Mayor.testPerk("{\"mayor\":{\"name\":\"Diana\",\"perks\":[{\"name\":\"Pet XP Buff\"}],\"minister\":{\"name\":\"Paul\",\"perk\":{\"name\":\"EZPZ\"}}}}")
				+ " " + com.sakirablossom.sbpgui.Mayor.testPerk("{\"mayor\":{\"name\":\"Aatrox\",\"perks\":[{\"name\":\"SLASHED Pricing\"}],\"minister\":{\"name\":\"Finnegan\",\"perk\":{\"name\":\"Grand Feast\"}}}}");
			if (!paul.equals("true true false")) throw new AssertionError("Paul's perk: " + paul);
			context.runOnClient(mc -> com.sakirablossom.sbpgui.LevelUp.testClear());
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testFeed(java.util.List.of(), java.util.List.of(), "me"));
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.chat("\u00A7c[BOSS] Bonzo\u00A7r\u00A7f: Gratz for making it this far, but I'm basically unbeatable.")); context.waitTicks(20);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			context.runOnClient(mc -> com.sakirablossom.sbpgui.Dungeon.testEnd());
			if (!found.contains("| mobs 0 |")) throw new AssertionError("In the boss room no mob should get a marker, but: " + found);
			context.runOnClient(mc -> GuiMod.config().mobsEverywhere = false); context.waitTicks(10);
			found = context.computeOnClient(mc -> com.sakirablossom.sbpgui.Finders.testState());
			if (!found.contains("| mobs 1 |")) throw new AssertionError("With key rooms only, the bat stays (it is a secret), but: " + found);
			context.runOnClient(mc -> GuiMod.config().mobMarkers = false);
			world.getServer().runCommand("/execute at @a run kill @e[type=!player,distance=..25]"); context.waitTicks(25);
			context.runOnClient(mc -> { com.sakirablossom.sbpgui.Finders.testIsland(null); GuiMod.config().findMining = false; });
			context.runOnClient(mc -> GuiMod.config().findCritters = false);
			world.getServer().runCommand("/execute as @a at @s run tp @s ~-55 ~ ~-166 0 8"); context.waitTicks(15);
			context.runOnClient(mc -> { var c = GuiMod.config(); c.findPuzzles = c.findMushrooms = c.findBugs = c.findPlants = false; c.findEverywhere = true; });
			world.getServer().runCommand("/kill @e[type=blaze]"); world.getServer().runCommand("/kill @e[type=armor_stand]");

			GuiMod.pretend = false;
		}
	}
}
