package com.sakirablossom.sbpqol.test;

import com.sakirablossom.sbpqol.Bright;
import com.sakirablossom.sbpqol.ChatLong;
import com.sakirablossom.sbpqol.ChatSwitch;
import com.sakirablossom.sbpqol.Notes;
import com.sakirablossom.sbpqol.QolMod;
import com.sakirablossom.sbpqol.QolScreen;
import com.sakirablossom.sbpqol.Shortcuts;
import com.sakirablossom.sbpqol.Spots;
import com.sakirablossom.sbpqol.SlotLevels;
import com.sakirablossom.sbpqol.Wiki;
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
	private static net.minecraft.world.item.ItemStack thing(net.minecraft.world.item.Item item, int n, String name, String data, String... lore) {
		var st = new net.minecraft.world.item.ItemStack(item, n); st.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(name));
		if (!data.isEmpty()) try { st.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(net.minecraft.nbt.TagParser.parseCompoundFully(data))); } catch (Exception e) { throw new AssertionError(e); }
		if (lore.length > 0) st.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(java.util.Arrays.stream(lore).map(l -> (Component) Component.literal(l)).toList()));
		return st;
	}
	private static net.minecraft.client.gui.screens.Screen shown;
	private static void pretend(boolean on) { try { Class.forName("com.sakirablossom.sbpgui.GuiMod").getField("pretend").setBoolean(null, on); } catch (ReflectiveOperationException e) { throw new AssertionError(e); } }
	/** The reward chests after a boss: the sum in the menu, and the numbers over the chests in the world. */
	/**
	 * What the system's own cursor does (up to 26.2): the game puts it in the middle and takes it; then it lets go, once with the place asked for only before that
	 * and once with the place asked for again after it. By name, because later versions of the game don't have this library.
	 */
	private static String real(long window) {
		try {
			Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
			var set = glfw.getMethod("glfwSetCursorPos", long.class, double.class, double.class); var mode = glfw.getMethod("glfwSetInputMode", long.class, int.class, int.class); var get = glfw.getMethod("glfwGetCursorPos", long.class, double[].class, double[].class);
			var focus = glfw.getMethod("glfwGetWindowAttrib", long.class, int.class);
			StringBuilder out = new StringBuilder("focused " + focus.invoke(null, window, 0x20001));
			for (boolean twice : new boolean[]{false, true}) {
				set.invoke(null, window, 427d, 240d); mode.invoke(null, window, 0x33001, 0x34003);
				set.invoke(null, window, 321d, 234d); mode.invoke(null, window, 0x33001, 0x34001);
				if (twice) set.invoke(null, window, 321d, 234d);
				double[] x = {0}, y = {0};
				get.invoke(null, window, x, y);
				out.append(twice ? ", asked again: " : ", asked once: ").append(Math.round(x[0])).append(',').append(Math.round(y[0]));
			}
			return out.toString();
		} catch (ReflectiveOperationException e) { return e.toString(); }
	}
	/** The mouse over the third thing in the chest: its text must cover the price tags. */
	private static void overStaff(ClientGameTestContext context) {
		double[] at = context.computeOnClient(mc -> {
			var s = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			int[] corner = ((com.sakirablossom.sbpqol.Bags.Hovered) s).sbpqol$corner(); var slot = s.getMenu().getSlot(11); double scale = mc.getWindow().getGuiScale();
			return new double[]{(corner[0] + slot.x + 8) * scale, (corner[1] + slot.y + 8) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]); context.waitTicks(4);
	}
	/** Every mod of ours has its picture for the mod list, square and not empty. With Mod Menu installed (the check with all mods) the list itself is opened. */
	private static void icons(ClientGameTestContext context) {
		var loader = net.fabricmc.loader.api.FabricLoader.getInstance();
		StringBuilder seen = new StringBuilder();
		for (var mod : loader.getAllMods()) {
			String id = mod.getMetadata().getId();
			if (!id.equals("skyblock-progression") && !id.matches("skyblock-progression-(gui|chart|secrets|qol|optimizations)")) continue;
			String path = mod.getMetadata().getIconPath(64).orElseThrow(() -> new AssertionError(id + " has no icon"));
			try (var in = java.nio.file.Files.newInputStream(mod.findPath(path).orElseThrow(() -> new AssertionError(id + ": there is no " + path)))) {
				var picture = javax.imageio.ImageIO.read(in);
				if (picture.getWidth() != 128 || picture.getHeight() != 128) throw new AssertionError(id + ": the icon is " + picture.getWidth() + " x " + picture.getHeight());
				seen.append(id).append(' ');
			} catch (java.io.IOException e) { throw new AssertionError(id + ": " + e); }
		}
		System.out.println("ICONS " + seen);
		if (!seen.toString().contains("skyblock-progression-qol ")) throw new AssertionError("The icons were not looked at: " + seen);
		if (!loader.isModLoaded("modmenu")) return;
		context.runOnClient(mc -> mc.options.guiScale().set(2));
		context.setScreen(() -> {
			try { return (net.minecraft.client.gui.screens.Screen) Class.forName("com.terraformersmc.modmenu.gui.ModsScreen").getConstructor(net.minecraft.client.gui.screens.Screen.class).newInstance(new Object[]{null}); }
			catch (ReflectiveOperationException e) { throw new AssertionError("Mod Menu's list: " + e); }
		});
		context.waitTicks(20);
		context.getInput().typeChars("Skyblock Progression"); context.waitTicks(10);      // only ours in the list
		context.takeScreenshot("q18-mod-menu");
		context.setScreen(() -> null); context.waitTicks(3);
	}
	private static void chests(ClientGameTestContext context) {
		boolean gui = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyblock-progression-gui");      // only in the check with all mods
		context.runOnClient(mc -> {
			com.sakirablossom.sbpqol.Tips.testBazaar("RECOMBOBULATOR_3000", 7_000_000, 6_500_000); com.sakirablossom.sbpqol.Tips.testBazaar("ESSENCE_UNDEAD", 1000, 900); com.sakirablossom.sbpqol.Tips.testBazaar("ENCHANTMENT_REJUVENATE_1", 60_000, 50_000);
			com.sakirablossom.sbpqol.Tips.testBids("{\"at\":" + System.currentTimeMillis() + ",\"bids\":{\"BONZO_STAFF\":1250000}}");
			com.sakirablossom.sbpqol.Locks.testDungeon = true;
		});
		String[] names = {"Wood", "Emerald Chest", "Obsidian"}, wants = {"open Wood +11k (11k/0/0)", "open Emerald +7.36M (7.81M/450k/1)", "open Obsidian -590k (10k/600k/0)"};
		for (int i = 0; i < 3; i++) {
			int n = i;
			context.runOnClient(mc -> { var look = mc.player.getViewVector(1); var side = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x).normalize(); com.sakirablossom.sbpqol.Loot.testAt = mc.player.position().add(look.x * 9, 3.1, look.z * 9).add(side.scale((n - 1) * 5)); });
			context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; var box = new net.minecraft.world.SimpleContainer(54); var I = net.minecraft.world.item.Items.PAPER;
				for (int s = 0; s < 54; s++) box.setItem(s, thing(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("black_stained_glass_pane")), 1, " ", ""));
				box.setItem(9, thing(I, 1, "\u00A7dUndead Essence \u00A78x" + (n == 0 ? 12 : 11), "{id:\"ESSENCE_UNDEAD\"}"));
				if (n == 1) { box.setItem(10, thing(I, 1, "\u00A76Recombobulator 3000", "{id:\"RECOMBOBULATOR_3000\"}")); box.setItem(11, thing(I, 1, "\u00A79Bonzo's Staff", "{id:\"BONZO_STAFF\",timestamp:1798408800000L}", "\u00A77Gear Score: \u00A7d280", "\u00A77Damage: \u00A7c+160", "\u00A77Intelligence: \u00A7a+250", "", "\u00A76Ability: Showtime  \u00A7eRIGHT CLICK", "\u00A77Shoots balloons that create a large", "\u00A77explosion on impact, dealing up to", "\u00A7c1,000 \u00A77damage.", "\u00A78Mana Cost: \u00A7390", "", "\u00A7eClick the chest below to purchase", "\u00A7ethese rewards!")); box.setItem(12, thing(net.minecraft.world.item.Items.ENCHANTED_BOOK, 1, "\u00A7fEnchanted Book", "{enchantments:{rejuvenate:1},id:\"ENCHANTED_BOOK\"}")); box.setItem(13, thing(I, 1, "\u00A7fOdd Thing", "{id:\"ODD_THING\"}")); }
				box.setItem(31, thing(net.minecraft.world.item.Items.CHEST, 1, "\u00A7aOpen Reward Chest", "", "\u00A77Purchase this chest to receive the", "\u00A77rewards above.", "", "\u00A77Cost", n == 0 ? "\u00A7aFREE" : n == 1 ? "\u00A76450,000 Coins" : "\u00A76600,000 Coins"));
				box.setItem(50, thing(net.minecraft.world.item.Items.FEATHER, 1, "\u00A7aReroll Chest", ""));
				return shown = new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(79, me.getInventory(), box), me.getInventory(), Component.literal(names[n])); });
			context.waitTicks(4);
			String got = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Loot.testLoot());
			System.out.println("LOOT " + got);
			if (n == 1) {
				context.takeScreenshot("q17-chest-menu");
				String tip = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Loot.testTip());
				overStaff(context); context.takeScreenshot("q17-chest-menu-item-text");
				String staff = context.computeOnClient(mc -> { var t = new java.util.ArrayList<Component>(); t.add(Component.literal("Click the chest below to purchase")); com.sakirablossom.sbpqol.Tips.testAdd(((net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) shown).getMenu().getSlot(11).getItem(), t); return t.stream().map(Component::getString).collect(java.util.stream.Collectors.joining(" | ")); });
				System.out.println("STAFF " + staff);
				if (staff.contains("Obtained")) throw new AssertionError("What still lies in the chest has not been obtained: " + staff);
				if (!tip.equals("Worth: 7,809,900 (1 thing has no price) | Profit: 7,359,900")) throw new AssertionError("The text of the button: " + tip);
			}
			if (!got.startsWith(wants[n])) throw new AssertionError("The profit of a chest should be '" + wants[n] + "', but: " + got);
			context.setScreen(() -> null); context.waitTicks(3);
			if (gui && n == 1) {                                             // the same menu once more, the way the GUI mod draws it
				context.runOnClient(mc -> pretend(true)); context.setScreen(() -> shown); context.waitTicks(10); context.takeScreenshot("q17-chest-menu-with-gui");
				overStaff(context); context.takeScreenshot("q17-chest-menu-with-gui-item-text");
				context.setScreen(() -> null); context.waitTicks(3); context.runOnClient(mc -> pretend(false));
			}
		}
		context.waitTicks(3); context.takeScreenshot("q17-chests-in-the-world");
		String all = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Loot.testLoot());
		if (!all.equals("Wood +11k Emerald +7.36M Obsidian -590k")) throw new AssertionError("Over the chests: " + all);
		context.runOnClient(mc -> { com.sakirablossom.sbpqol.Loot.testAt = null; com.sakirablossom.sbpqol.Loot.testClear(); com.sakirablossom.sbpqol.Locks.testDungeon = null; });
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.runOnClient(mc -> { QolMod.pretend = true; Notes.testNow = 1798088400L; });      // a quiet moment in the SkyBlock calendar, so no event line comes and goes with the real clock
			world.getServer().runCommand("/time set noon");
			world.getServer().runCommand("/execute at @a run fill ~-2 ~ ~8 ~2 ~4 ~8 minecraft:bricks");
			world.getServer().runCommand("/execute at @a run setblock ~ ~2 ~7 minecraft:lantern");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 -8");
			context.waitTicks(40);

			// from one menu to the next the cursor stays where it was; a while later it starts in the middle again
			String cursor = "";
			for (boolean on : new boolean[]{true, false}) {
				context.runOnClient(mc -> QolMod.config().cursor = on);
				context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(3);
				context.getInput().setCursorPos(321, 234); context.waitTicks(2);
				String before = context.computeOnClient(mc -> Math.round(mc.mouseHandler.xpos()) + "," + Math.round(mc.mouseHandler.ypos()) + (mc.mouseHandler.isMouseGrabbed() ? " held" : " free") + " " + com.sakirablossom.sbpqol.Cursor.kept);
				context.setScreen(() -> null); context.waitTicks(3);
				boolean held = context.computeOnClient(mc -> mc.mouseHandler.isMouseGrabbed());
				context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(3);
				cursor += (held ? "taken, then " : "never taken, ") + context.computeOnClient(mc -> Math.round(mc.mouseHandler.xpos()) + "," + Math.round(mc.mouseHandler.ypos())) + " | ";
				System.out.println("CURSOR was " + before + ", then kept " + context.computeOnClient(mc -> com.sakirablossom.sbpqol.Cursor.kept));
				context.setScreen(() -> null); context.waitTicks(30);
			}
			context.runOnClient(mc -> QolMod.config().cursor = true);
			System.out.println("CURSOR " + cursor);
			// since 26.3 the game asks the system where the cursor really is, and the test kit never moves the real one: there only "was it put back once, and not with the setting off" can be seen
			boolean asks = java.util.Arrays.stream(net.minecraft.client.MouseHandler.class.getDeclaredMethods()).anyMatch(m -> m.getName().equals("resyncMousePosition"));
			if (asks ? context.computeOnClient(mc -> com.sakirablossom.sbpqol.Cursor.kept) != 1 : !cursor.startsWith("taken, then 321,234 | taken, then ") || cursor.endsWith("321,234 | ")) throw new AssertionError("The cursor between two menus: " + cursor);
			// a slow server: the next menu comes after three seconds. It is still the next one of the same click when you stood still, and a new start when you looked around
			String slow = "";
			for (boolean turned : new boolean[]{false, true}) {
				context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(3);
				context.getInput().setCursorPos(321, 234); context.waitTicks(2);
				int kept = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Cursor.kept);
				context.setScreen(() -> null); context.waitTicks(30);
				if (turned) context.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 40));
				context.waitTicks(30);
				context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(3);
				slow += context.computeOnClient(mc -> com.sakirablossom.sbpqol.Cursor.kept) - kept + " ";
				if (turned) context.runOnClient(mc -> mc.player.setYRot(0));
				if (turned && !asks) System.out.println("CURSOR for real: " + context.computeOnClient(mc -> real(mc.getWindow().handle())));
				context.setScreen(() -> null); context.waitTicks(130);
			}
			int putAgain = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Cursor.put), keptAll = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Cursor.kept);
			System.out.println("CURSOR slow " + slow + ", kept " + keptAll + ", put again " + putAgain);
			if (!slow.equals("1 0 ")) throw new AssertionError("The next menu after three seconds: kept when you stood still, not when you turned, but: " + slow);
			if (!asks && putAgain != keptAll) throw new AssertionError("Every time the cursor is kept it must also be put there after the system moved it: " + putAgain + " of " + keptAll);
			// the lowest Buy It Now price under an item, for a pet by its kind and rarity, and how old the list is when it is not fresh
			String price = context.computeOnClient(mc -> {
				com.sakirablossom.sbpqol.Tips.testBids("{\"at\":" + (System.currentTimeMillis() - 5 * 3_600_000L) + ",\"bids\":{\"ASPECT_OF_THE_DRAGON\":1000000,\"PET:TIGER:EPIC\":2000000.4}}");
				var out = new StringBuilder();
				for (String data : new String[]{"{id:\"ASPECT_OF_THE_DRAGON\"}", "{id:\"PET\",petInfo:'{\"type\":\"TIGER\",\"active\":false,\"exp\":12.5,\"tier\":\"EPIC\",\"hideInfo\":false}'}", "{id:\"PET\",petInfo:'{\"type\":\"BEE\",\"tier\":\"EPIC\"}'}"}) {
					var st = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
					try { st.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(net.minecraft.nbt.TagParser.parseCompoundFully(data))); } catch (Exception e) { throw new AssertionError(e); }
					out.append('[').append(com.sakirablossom.sbpqol.Tips.testLines(st)).append(']');
				}
				return out.toString();
			});
			System.out.println("PRICES " + price);
			if (!price.equals("[Lowest BIN: 1,000,000 (5 h old)][Lowest BIN: 2,000,000 (5 h old)][]")) throw new AssertionError("The lowest price under an item: " + price);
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
			// the zoom you scrolled to is kept for the next press
			context.runOnClient(mc -> Zoom.testHeld = true); context.waitTicks(30);
			float again = context.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov());
			context.runOnClient(mc -> { Zoom.testHeld = false; QolMod.config().zoomTimes = 4; }); context.waitTicks(30);
			if (Math.abs(again - closer) > .5f) throw new AssertionError("The zoom was not remembered: " + closer + ", then " + again);
			if (context.computeOnClient(mc -> Zoom.scroll(1))) throw new AssertionError("Without the key the wheel belongs to the hotbar");
			// or every zoom starts the same: the wheel still works, but only for this one
			context.runOnClient(mc -> { QolMod.config().zoomKeeps = false; Zoom.testHeld = true; }); context.waitTicks(20);
			context.runOnClient(mc -> Zoom.scroll(4)); context.waitTicks(20);
			String scrolled = context.computeOnClient(mc -> { Zoom.testHeld = false; return Zoom.testState(); }); context.waitTicks(20);
			context.runOnClient(mc -> Zoom.testHeld = true); context.waitTicks(30);
			String same = context.computeOnClient(mc -> Zoom.testState() + " set " + QolMod.config().zoomTimes);
			context.runOnClient(mc -> { Zoom.testHeld = false; QolMod.config().zoomKeeps = true; }); context.waitTicks(30);
			System.out.println("ZOOM always the same: scrolled " + scrolled + ", then " + same);
			if (!scrolled.endsWith("wanted 8.29") || !same.equals("zoom 4.00 wanted 4.00 set 4.0")) throw new AssertionError("Every zoom should start the same: " + scrolled + ", then " + same);

			// the chat buttons: All, Party and Co-op over the chat box; a click picks where the next message goes
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(20);
			context.takeScreenshot("q4-chat-all");
			int high = context.computeOnClient(mc -> mc.gui.screen().height);
			int[] party = context.computeOnClient(mc -> ChatSwitch.testSpot(ChatSwitch.Channel.PARTY, mc.gui.screen().height));
			boolean hit = context.computeOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(party[0], party[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false));
			context.waitTicks(10);
			context.takeScreenshot("q5-chat-party");
			if (!hit || context.computeOnClient(mc -> ChatSwitch.now()) != ChatSwitch.Channel.PARTY) throw new AssertionError("A click on Party should pick the party chat (screen height " + high + ")");
			context.runOnClient(mc -> ((ChatScreen) mc.gui.screen()).handleChatInput("hello team", true)); context.waitTicks(10);
			String sent = context.computeOnClient(mc -> ChatSwitch.testSent);
			System.out.println("CHAT sent " + sent);
			if (!sent.equals("pc hello team")) throw new AssertionError("In the party chat a message goes out as /pc, but: " + sent);
			int[] coop = context.computeOnClient(mc -> ChatSwitch.testSpot(ChatSwitch.Channel.COOP, mc.gui.screen().height));
			context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(coop[0], coop[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false));
			context.runOnClient(mc -> ((ChatScreen) mc.gui.screen()).handleChatInput("hello island", true)); context.waitTicks(10);
			sent = context.computeOnClient(mc -> ChatSwitch.testSent);
			context.takeScreenshot("q6-chat-coop");
			if (!sent.equals("cc hello island")) throw new AssertionError("In the co-op chat a message goes out as /cc, but: " + sent);
			int[] all = context.computeOnClient(mc -> ChatSwitch.testSpot(ChatSwitch.Channel.ALL, mc.gui.screen().height));
			context.runOnClient(mc -> { ChatSwitch.testSent = ""; mc.gui.screen().mouseClicked(new MouseButtonEvent(all[0], all[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false); ((ChatScreen) mc.gui.screen()).handleChatInput("hello everyone", true); });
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

			// levels on slots: read from the name, shown as a number
			String[][] levels = {{"[Lvl 87] Wolf", "", "87"}, {"[Lvl 100] Sheep", "", "!100"}, {"Cobblestone Minion XI", "", "11"}, {"Farming XXV", "", "25"}, {"Speed VIII Potion", "", "8"}, {"Combat LX", "", "60"},
				{"Aspect of the End", "", ""}, {"Hyperion", "", ""}, {"Plan B", "", ""}, {"Vitamin C", "", ""}, {"Mining L", "", "50"}, {"MIX", "", ""}};
			for (String[] l : levels) { String got = SlotLevels.of(l[0], l[1], false); if (!got.equals(l[2])) throw new AssertionError("Level of " + l[0] + ": " + got + ", should be " + l[2]); }
			if (!SlotLevels.of("Enchanted Book", "Sharpness VII", true).equals("7")) throw new AssertionError("An enchanted book shows the level of its enchantment");
			world.getServer().runCommand("/item replace entity @a container.9 with bone[custom_name=\"[Lvl 87] Wolf\"]");
			world.getServer().runCommand("/item replace entity @a container.10 with bone[custom_name=\"[Lvl 100] Sheep\"]");
			world.getServer().runCommand("/item replace entity @a container.11 with cobblestone[custom_name=\"Cobblestone Minion XI\"]");
			world.getServer().runCommand("/item replace entity @a container.12 with golden_hoe[custom_name=\"Farming XXV\"]");
			world.getServer().runCommand("/item replace entity @a container.13 with potion[custom_name=\"Speed VIII Potion\"]");
			world.getServer().runCommand("/item replace entity @a container.14 with diamond_sword[custom_name=\"Aspect of the End\"]");
			context.waitTicks(10);
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(20);
			context.takeScreenshot("q9-slot-levels");

			// the wiki key: a link in the chat for the item under the mouse, nothing opens by itself
			String[][] terms = {{"\u00A76Heroic Aspect of the End \u00A76\u272A\u272A", "Heroic Aspect of the End"}, {"[Lvl 100] Sheep", "Sheep Pet"}, {"Cobblestone Minion XI", "Cobblestone Minion"}};
			for (String[] t : terms) { String got = Wiki.term(t[0], "", false); if (!got.equals(t[1])) throw new AssertionError("Wiki term for " + t[0] + ": " + got); }
			if (!Wiki.term("Enchanted Book", "Sharpness VII", true).equals("Sharpness")) throw new AssertionError("An enchanted book is looked up by its enchantment");
			boolean linked = context.computeOnClient(mc -> Wiki.pressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_I, 0, 0), mc.player.getInventory().getItem(9)));
			boolean other = context.computeOnClient(mc -> Wiki.pressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_K, 0, 0), mc.player.getInventory().getItem(9)));
			String link = context.computeOnClient(mc -> Wiki.testLast);
			System.out.println("WIKI " + link);
			if (!linked || other || !link.equals("https://hypixelskyblock.minecraft.wiki/w/Special:Search?search=Wolf+Pet")) throw new AssertionError("Wiki key: " + linked + " " + other + " " + link);
			context.setScreen(() -> null); context.waitTicks(10);
			context.takeScreenshot("q10-wiki-link-in-chat");

			// the mouse wheel on an accessory opens the accessory bag (one command), and there it gets a bright frame; on anything else it does nothing
			world.getServer().runCommand("/item replace entity @a inventory.5 with player_head[custom_name=\"Speed Talisman\",custom_data={id:\"SPEED_TALISMAN\",uuid:\"1c2d3e4f-5a6b-7c8d-9e0f-1a2b3c4d5e6f\"},lore=[\"Gives +1 Speed.\",\"\",\"COMMON ACCESSORY\"]]");
			world.getServer().runCommand("/item replace entity @a inventory.6 with stick[custom_name=\"Not One\",lore=[\"Put an ACCESSORY next to it\",\"COMMON\"]]");
			context.waitTicks(10);
			String wheels = "";
			world.getServer().runCommand("/item replace entity @a inventory.7 with arrow[custom_name=\"Flint Arrow\",custom_data={id:\"ARROW\"},lore=[\"\",\"COMMON ARROW\"]] 64");
			world.getServer().runCommand("/item replace entity @a inventory.8 with cobblestone[custom_name=\"Cobblestone\",custom_data={id:\"COBBLESTONE\"},lore=[\"\",\"COMMON\"]] 64"); context.waitTicks(5);
			for (int spot : new int[]{15, 17, 16, 14}) {                        // inventory.5 is place 14, inventory.6 place 15
				context.runOnClient(mc -> com.sakirablossom.sbpqol.Bags.testSent = "nothing");
				context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(3);
				int[] place = context.computeOnClient(mc -> {
					var sc = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.gui.screen();
					double scale = mc.getWindow().getGuiScale();
					for (var sl : mc.player.inventoryMenu.slots) if (sl.container == mc.player.getInventory() && sl.getContainerSlot() == spot) return new int[]{(int) (((sc.width - 176) / 2 + sl.x + 8) * scale), (int) (((sc.height - 166) / 2 + sl.y + 8) * scale)};
					return new int[]{0, 0};
				});
				context.getInput().setCursorPos(place[0], place[1]); context.waitTicks(3);
				context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE); context.waitTicks(3);
				wheels += spot + ": " + context.computeOnClient(mc -> com.sakirablossom.sbpqol.Bags.testSent) + " | ";
				context.setScreen(() -> null); context.waitTicks(3);
			}
			System.out.println("ACCESSORY " + wheels);
			if (!wheels.equals("15: nothing | 17: sacks | 16: quiver | 14: accessories | ")) throw new AssertionError("The mouse wheel on an accessory: " + wheels);
			context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; return new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(77, me.getInventory(), new net.minecraft.world.SimpleContainer(54)), me.getInventory(), Component.literal("Accessory Bag (1/2)")); });
			context.waitTicks(6); context.takeScreenshot("q10a-accessory-bag");
			context.setScreen(() -> null); context.waitTicks(5);
			// without the Cookie Buff Hypixel refuses the short commands: then "Your Bags" opens, and the right bag gets the frame
			String ways = context.computeOnClient(mc -> { String r = ""; for (String f : new String[]{"Active Effects\n\u00A7d\u00A7lCookie Buff\n\u00A7f3d 4h\n\nx", "\u00A7d\u00A7lCookie Buff\u00A7r\n\u00A77Not active! Obtain booster cookies from the community\n\u00A77shop in the hub.\n", ""}) { com.sakirablossom.sbpqol.Cookie.footer(f); r += com.sakirablossom.sbpqol.Cookie.way("quiver") + " "; }
				com.sakirablossom.sbpqol.Cookie.chat("Someone: I need the Cookie Buff"); r += com.sakirablossom.sbpqol.Cookie.way("quiver") + " "; com.sakirablossom.sbpqol.Cookie.chat("\u00A7cYou need the Cookie Buff to use this command!"); return r + com.sakirablossom.sbpqol.Cookie.way("quiver"); });
			if (!ways.equals("quiver bags quiver quiver bags")) throw new AssertionError("Cookie Buff: " + ways);
			context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; com.sakirablossom.sbpqol.Bags.testGo(me.getInventory().getItem(16)); var box = new net.minecraft.world.SimpleContainer(54);
				String[] names = {"Sack of Sacks", "Quiver", "Accessory Bag", "Potion Bag"}; for (int i = 0; i < 4; i++) { var st = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST); st.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("\u00A7a" + names[i])); box.setItem(20 + i, st); }
				return new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(79, me.getInventory(), box), me.getInventory(), Component.literal("Your Bags")); });
			context.waitTicks(6); context.takeScreenshot("q10c-your-bags");
			// it goes away as soon as the quiver opens, and it is not back when you open your bags again
			boolean[] framed = new boolean[3]; framed[0] = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Bags.testFramed());
			for (int round = 1; round <= 2; round++) {
				String title = round == 1 ? "Quiver" : "Your Bags";
				if (round == 2) context.setScreen(() -> null);
				context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; var box = new net.minecraft.world.SimpleContainer(54); var st = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST); st.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("\u00A7aQuiver")); box.setItem(21, st);
					return new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(81, me.getInventory(), box), me.getInventory(), Component.literal(title)); });
				context.waitTicks(8); framed[round] = context.computeOnClient(mc -> com.sakirablossom.sbpqol.Bags.testFramed());
			}
			context.takeScreenshot("q10c-your-bags-again");
			if (!framed[0] || framed[1] || framed[2]) throw new AssertionError("The frame: in Your Bags " + framed[0] + ", in the quiver " + framed[1] + ", after closing " + framed[2]);
			// Your Bags closed without opening one: gone as well
			for (int round = 0; round < 2; round++) {
				boolean first = round == 0; if (!first) { context.setScreen(() -> null); context.waitTicks(1); }
				context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; if (first) com.sakirablossom.sbpqol.Bags.testGo(me.getInventory().getItem(16)); var box = new net.minecraft.world.SimpleContainer(54); var st = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST); st.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("\u00A7aQuiver")); box.setItem(21, st);
					return new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(82, me.getInventory(), box), me.getInventory(), Component.literal("Your Bags")); });
				context.waitTicks(8); if (context.computeOnClient(mc -> com.sakirablossom.sbpqol.Bags.testFramed()) != first) throw new AssertionError("The frame in Your Bags, " + (first ? "at first" : "closed and opened again") + ": should be " + first);
			}
			context.runOnClient(mc -> com.sakirablossom.sbpqol.Cookie.footer("Cookie Buff\n1d 2h")); context.setScreen(() -> null); context.waitTicks(5);
			// cobblestone goes into the sacks: there Hypixel's own button gets the frame
			context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; com.sakirablossom.sbpqol.Bags.testGo(me.getInventory().getItem(17)); var box = new net.minecraft.world.SimpleContainer(54);
				var button = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST); button.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("\u00A7aInsert inventory")); box.setItem(48, button);
				return new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(78, me.getInventory(), box), me.getInventory(), Component.literal("Sack of Sacks")); });
			context.waitTicks(6); context.takeScreenshot("q10b-insert-button"); context.setScreen(() -> null); context.waitTicks(5);
			chests(context);
			// and the other bags: what belongs where, and what belongs nowhere
			String[][] things = {{"arrow", "Flint Arrow", "ARROW", "COMMON ARROW"}, {"ink_sac", "Toxic Arrow Poison", "TOXIC_ARROW_POISON", "UNCOMMON ARROW POISON"}, {"potion", "Speed VIII Potion", "POTION", "RARE"}, {"potion", "Water Bottle", "POTION", "COMMON"},
				{"player_head", "God Potion", "GOD_POTION_2", "SPECIAL"}, {"paper", "Whale Bait", "WHALE_BAIT", "RARE BAIT"}, {"cod", "Raw Cod", "RAW_FISH", "COMMON"}, {"player_head", "Large Mining Sack", "LARGE_MINING_SACK", "EPIC SACK"},
				{"cobblestone", "Cobblestone", "COBBLESTONE", "COMMON"}, {"lapis_lazuli", "Lapis Lazuli", "INK_SACK:4", "COMMON"}, {"diamond_sword", "Aspect of the End", "ASPECT_OF_THE_END", "RARE SWORD"}, {"player_head", "Balloon Hat", "BALLOON_HAT_2024", "UNCOMMON HATCESSORY"}};
			String bags = "";
			for (String[] t : things) {
				world.getServer().runCommand("/item replace entity @a inventory.6 with " + t[0] + "[custom_name=\"" + t[1] + "\",custom_data={id:\"" + t[2] + "\"},lore=[\"\",\"" + t[3] + "\"]]"); context.waitTicks(3);
				bags += t[1] + ": " + context.computeOnClient(mc -> String.valueOf(com.sakirablossom.sbpqol.Bags.of(mc.player.getInventory().getItem(15)))) + " | ";
			}
			System.out.println("BAGS " + bags);
			if (!bags.equals("Flint Arrow: QUIVER | Toxic Arrow Poison: INTO_SACKS | Speed VIII Potion: POTIONS | Water Bottle: null | God Potion: POTIONS | Whale Bait: BAIT | Raw Cod: INTO_SACKS | Large Mining Sack: SACK | Cobblestone: INTO_SACKS | Lapis Lazuli: INTO_SACKS | Aspect of the End: null | Balloon Hat: ACCESSORIES | ")) throw new AssertionError("Which bag an item belongs in: " + bags);
			// the Bait Sack: with an Insert button that one gets the frame, without it the bait
			world.getServer().runCommand("/item replace entity @a inventory.6 with paper[custom_name=\"Whale Bait\",custom_data={id:\"WHALE_BAIT\"},lore=[\"\",\"RARE BAIT\"]]"); context.waitTicks(3);
			for (boolean insert : new boolean[]{true, false}) {
				context.setScreen(() -> { var me = net.minecraft.client.Minecraft.getInstance().player; com.sakirablossom.sbpqol.Bags.testGo(me.getInventory().getItem(15)); var box = new net.minecraft.world.SimpleContainer(54);
					if (insert) { var button = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST); button.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("\u00A7aInsert Inventory")); box.setItem(48, button); }
					return new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(80, me.getInventory(), box), me.getInventory(), Component.literal("Large Bait Sack")); });
				context.waitTicks(6); context.takeScreenshot(insert ? "q10d-bait-button" : "q10d-bait-item"); context.setScreen(() -> null); context.waitTicks(5);
			}
			world.getServer().runCommand("/item replace entity @a inventory.5 with air"); world.getServer().runCommand("/item replace entity @a inventory.6 with air"); world.getServer().runCommand("/item replace entity @a inventory.7 with air"); world.getServer().runCommand("/item replace entity @a inventory.8 with air"); context.waitTicks(5);

			// the names of our keys must fit beside the buttons on Minecraft's Controls page
			String tooLong = context.computeOnClient(mc -> java.util.Arrays.stream(mc.options.keyMappings).filter(k -> k.getName().startsWith("key.skyblock-progression")).map(k -> net.minecraft.client.resources.language.I18n.get(k.getName())).filter(n -> n.startsWith("key.") || mc.font.width(n) > 150).collect(java.util.stream.Collectors.joining(", ")));
			if (!tooLong.isEmpty()) throw new AssertionError("Key names that are too long or missing: " + tooLong);
			// item locks: the lock key puts a padlock on the item; a locked item cannot be dropped, thrown out or clicked into a menu that takes it
			world.getServer().runCommand("/item replace entity @a hotbar.0 with diamond_sword[custom_name=\"Aspect of the End\",custom_data={id:\"ASPECT_OF_THE_END\",uuid:\"0b4e2f5a-1c7d-4e8a-9b3f-6d2a1c0e9f87\"}]");
			world.getServer().runCommand("/item replace entity @a hotbar.1 with diamond_sword[custom_name=\"Aspect of the End\",custom_data={id:\"ASPECT_OF_THE_END\",uuid:\"7a1d9c3e-5b2f-4a6c-8e0d-3f9b1a2c4d5e\"}]");
			world.getServer().runCommand("/item replace entity @a hotbar.2 with wheat[custom_name=\"Enchanted Hay Bale\",custom_data={id:\"ENCHANTED_HAY_BLOCK\"}] 5");
			context.waitTicks(10);
			String lockRun = context.computeOnClient(mc -> {
				var inv = mc.player.getInventory();
				var menu = mc.player.inventoryMenu;
				var lKey = new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_L, 0, 0);
				StringBuilder res = new StringBuilder();
				res.append(com.sakirablossom.sbpqol.Locks.keyOf(inv.getItem(0)).startsWith("u:0b4e") ? "own-id " : "NO-ID:" + com.sakirablossom.sbpqol.Locks.keyOf(inv.getItem(0)) + " ");
				res.append(com.sakirablossom.sbpqol.Locks.keyOf(inv.getItem(2)).equals("i:ENCHANTED_HAY_BLOCK") ? "kind " : "NO-KIND:" + com.sakirablossom.sbpqol.Locks.keyOf(inv.getItem(2)) + " ");
				res.append(com.sakirablossom.sbpqol.Locks.pressed(lKey, inv.getItem(0)) && com.sakirablossom.sbpqol.Locks.locked(inv.getItem(0)) ? "locked " : "NOT-LOCKED ");
				res.append(com.sakirablossom.sbpqol.Locks.locked(inv.getItem(1)) ? "TWIN-LOCKED " : "twin-free ");                  // the same sword with another id number stays free
				com.sakirablossom.sbpqol.Locks.pressed(lKey, inv.getItem(2));
				com.sakirablossom.sbpqol.Locks.pressed(lKey, inv.getItem(9));                                                      // the wolf, an item without SkyBlock data
				net.minecraft.world.inventory.Slot sword = null, twin = null;
				for (var sl : menu.slots) if (sl.container == inv && sl.getContainerSlot() == 0) sword = sl; else if (sl.container == inv && sl.getContainerSlot() == 1) twin = sl;
				var pick = net.minecraft.world.inventory.ContainerInput.PICKUP;
				com.sakirablossom.sbpqol.Locks.testDungeon = false;
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Ender Chest (1/2)", sword, sword.index, 0, pick) ? "STORAGE-STOPPED " : "storage-free ");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Salvage Items", sword, sword.index, 0, pick) ? "salvage-stopped " : "SALVAGE-FREE ");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Salvage Items", twin, twin.index, 0, pick) ? "TWIN-STOPPED " : "twin-salvage-free ");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "You                  Steve", sword, sword.index, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE) ? "trade-stopped " : "TRADE-FREE ");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Storage", sword, sword.index, 0, net.minecraft.world.inventory.ContainerInput.THROW) ? "throw-stopped " : "THROW-FREE ");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Chest", sword, sword.index, 0, pick) ? "CHEST-STOPPED " : "chest-free ");
				com.sakirablossom.sbpqol.Locks.testDungeon = true;
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Chest", sword, sword.index, 0, pick) ? "dungeon-chest-stopped " : "DUNGEON-CHEST-FREE ");
				inv.setSelectedSlot(0);
				res.append(com.sakirablossom.sbpqol.Locks.stopsDrop(inv.getSelectedItem()) ? "DUNGEON-DROP-STOPPED " : "dungeon-drop-free ");
				com.sakirablossom.sbpqol.Locks.testDungeon = false;
				menu.setCarried(inv.getItem(0).copy());
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Crafting", null, net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, pick) ? "outside-stopped" : "OUTSIDE-FREE");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Crafting", null, net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, net.minecraft.world.inventory.ContainerInput.QUICK_CRAFT) ? " DRAG-STOPPED" : " drag-free");
				res.append(com.sakirablossom.sbpqol.Locks.stops(menu, "Salvage Items", null, net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, net.minecraft.world.inventory.ContainerInput.QUICK_CRAFT) ? " salvage-drag-stopped" : " SALVAGE-DRAG-FREE");
				menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
				return res.toString();
			});
			System.out.println("LOCKS " + lockRun);
			if (!lockRun.equals("own-id kind locked twin-free storage-free salvage-stopped twin-salvage-free trade-stopped throw-stopped chest-free dungeon-chest-stopped dungeon-drop-free outside-stopped drag-free salvage-drag-stopped")) throw new AssertionError("Item locks: " + lockRun);
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); context.waitTicks(20);
			context.takeScreenshot("q10b-item-locks");
			context.setScreen(() -> null); context.waitTicks(10);
			// the real drop key (Q): the locked sword in your hand stays, and the mod says why
			context.runOnClient(mc -> { mc.player.getInventory().setSelectedSlot(0); com.sakirablossom.sbpqol.Locks.testNote = ""; });
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_Q);
			context.waitTicks(8);
			context.takeScreenshot("q10c-drop-key-held-back");
			String dropRun = context.computeOnClient(mc -> (mc.player.getInventory().getItem(0).isEmpty() ? "DROPPED" : "kept") + " / " + com.sakirablossom.sbpqol.Locks.testNote);
			System.out.println("DROP KEY " + dropRun);
			if (!dropRun.equals("kept / Aspect of the End is locked. To unlock: press L on it in your inventory")) throw new AssertionError("The drop key with a locked item in the hand: " + dropRun);
			context.runOnClient(mc -> { com.sakirablossom.sbpqol.Locks.testDungeon = null; });
			// /sbpqol unlock takes every lock off (typed like any command of the mod: it never leaves your game)
			int lockedBefore = context.computeOnClient(mc -> QolMod.config().locked.size());
			context.runOnClient(mc -> mc.player.connection.sendCommand("sbpqol unlock"));
			context.waitTicks(5);
			int lockedAfter = context.computeOnClient(mc -> QolMod.config().locked.size());
			if (lockedBefore != 3 || lockedAfter != 0) throw new AssertionError("/sbpqol unlock: " + lockedBefore + " locks before, " + lockedAfter + " after");

			// shortcuts: a short command goes out as the long one, a command key sends its command once
			String[][] shorts = {{"dh", "warp dungeon_hub"}, {"DH", "warp dungeon_hub"}, {"gd now", "warp garden now"}, {"dhx", "dhx"}, {"warp hub", "warp hub"}};
			for (String[] s : shorts) { String got = context.computeOnClient(mc -> Shortcuts.expand(s[0])); if (!got.equals(s[1])) throw new AssertionError("Short command " + s[0] + " went out as " + got); }
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(10);
			context.runOnClient(mc -> { Shortcuts.testTyped = ""; ((ChatScreen) mc.gui.screen()).handleChatInput("/fg", false); });
			context.waitTicks(10);
			context.setScreen(() -> null); context.waitTicks(5);
			String typed = context.computeOnClient(mc -> Shortcuts.testTyped);
			context.runOnClient(mc -> { Shortcuts.press(mc, 0); Shortcuts.press(mc, 1); });      // the second comes right after the first: too soon, it does not go out
			context.waitTicks(5);
			String key = context.computeOnClient(mc -> Shortcuts.testKey);
			System.out.println("SHORTCUTS typed /fg -> " + typed + ", key -> " + key);
			if (!typed.equals("warp forge") || !key.equals("pets")) throw new AssertionError("Shortcuts: typed /fg -> " + typed + ", key -> " + key);

			// the chat: a line that repeats the one before it is folded into it, and more than a hundred lines are kept
			int folded = context.computeOnClient(mc -> ChatLong.testFolded);
			for (String s : new String[]{"The same line", "The same line", "The same line", "Another line"}) world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal(s), false));
			context.waitTicks(20);
			context.takeScreenshot("q7b-chat-folded");
			if (context.computeOnClient(mc -> ChatLong.testFolded) != folded + 2) throw new AssertionError("Three equal lines in a row are one line with a count: folded " + (context.computeOnClient(mc -> ChatLong.testFolded) - folded));
			if (context.computeOnClient(mc -> ChatLong.keep()) != 1000) throw new AssertionError("The chat should keep 1000 lines");

			// Fetchur's riddle: off by default; switched on, the answer comes as a line of its own
			if (!"Yellow Stained Glass (20 of it)".equals(com.sakirablossom.sbpqol.Hints.fetchur("\u00A7e[NPC] Fetchur\u00A7f: theyre yellow and see through")) || !"a Compass".equals(com.sakirablossom.sbpqol.Hints.fetchur("[NPC] Fetchur: its circular and sometimes moves"))
				|| com.sakirablossom.sbpqol.Hints.fetchur("[NPC] Fetchur: thanks thats probably what i needed") != null) throw new AssertionError("Fetchur's riddles are read wrong");
			world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7e[NPC] Fetchur\u00A7f: theyre red and soft"), false));
			context.waitTicks(10);
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpqol.Hints.testLast).isEmpty()) throw new AssertionError("The Fetchur helper is off until it is switched on");
			context.runOnClient(mc -> QolMod.config().fetchur = true);
			world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7e[NPC] Fetchur\u00A7f: theyre red and soft"), false));
			context.waitTicks(10);
			context.takeScreenshot("q7e-fetchur");
			if (!context.computeOnClient(mc -> com.sakirablossom.sbpqol.Hints.testLast).equals("Red Wool")) throw new AssertionError("Fetchur's answer: " + context.computeOnClient(mc -> com.sakirablossom.sbpqol.Hints.testLast));
			context.runOnClient(mc -> QolMod.config().fetchur = false);

			// the Show button: only one chat's lines stay on screen, and all are back afterwards
			String[][] kinds = {{"Party > [MVP+] Notch: hi", "PARTY"}, {"\u00A79Party \u00A78> \u00A7b[MVP\u00A7c+\u00A7b] Notch\u00A7f: hi", "PARTY"}, {"Co-op > Alex: yo", "COOP"}, {"Guild > Steve [Member]: hey", "GUILD"}, {"From [VIP] Bob: psst", "PRIVATE"}, {"To Bob: hi", "PRIVATE"}, {"[NPC] Farmer: Party > hello", "ALL"}};
			for (String[] k : kinds) if (!com.sakirablossom.sbpqol.ChatView.kind(k[0]).name().equals(k[1])) throw new AssertionError("Chat of the line " + k[0] + ": " + com.sakirablossom.sbpqol.ChatView.kind(k[0]));
			for (String s : new String[]{"\u00A79Party \u00A78> \u00A7b[MVP\u00A7c+\u00A7b] Notch\u00A7f: at the blood room", "\u00A7bCo-op > \u00A7aAlex\u00A7f: minions are full", "\u00A72Guild > \u00A77Steve \u00A7e[Member]\u00A7f: anyone for F3?", "\u00A7dFrom \u00A7a[VIP] Bob\u00A77: psst", "\u00A79Party \u00A78> \u00A7aAlex\u00A7f: key picked up"})
				world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal(s), false));
			context.waitTicks(20);
			int allLines = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.chat.sbpqol$visible());
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(10);
			int[] show = context.computeOnClient(mc -> ChatSwitch.testViewSpot(mc.gui.screen().height));
			context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(show[0], show[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false));
			context.waitTicks(10);
			int partyLines = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.chat.sbpqol$visible());
			context.takeScreenshot("q7c-chat-show-party");
			context.setScreen(() -> null); context.waitTicks(10);
			context.takeScreenshot("q7d-chat-show-party-tag");
			// the tag goes away by itself after a few seconds, and is back when the chat box was open again
			float tagThere = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.strength());
			context.waitTicks(130);
			float tagGone = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.strength());
			context.takeScreenshot("q7d-chat-show-party-tag-gone");
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(5); context.setScreen(() -> null); context.waitTicks(5);
			float tagBack = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.strength());
			System.out.println("CHATTAG there " + tagThere + " gone " + tagGone + " back " + tagBack);
			if (tagThere != 1 || tagGone != 0 || tagBack != 1) throw new AssertionError("The tag of the Show button: there " + tagThere + ", gone " + tagGone + ", back " + tagBack);
			world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7bCo-op > \u00A7aAlex\u00A7f: hidden for now"), false));
			context.waitTicks(10);
			int stillParty = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.chat.sbpqol$visible());
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(10);
			context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(show[0], show[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT, 0)), false));      // right click: back to all
			context.waitTicks(10);
			int backLines = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.chat.sbpqol$visible());
			String viewNow = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.now().name());
			context.setScreen(() -> null); context.waitTicks(5);
			System.out.println("CHATVIEW all " + allLines + " party " + partyLines + " still " + stillParty + " back " + backLines + " " + viewNow);
			// Hide chat: nothing of the chat over the game, lines still arrive, and the chat box shows them all
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(5);
			int[] hide = context.computeOnClient(mc -> ChatSwitch.testHideSpot(mc.gui.screen().height));
			context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(hide[0], hide[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false)); context.waitTicks(5);
			context.takeScreenshot("q7f-chat-hide-button");
			world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7eThis line came while the chat was hidden"), false));
			context.setScreen(() -> null); context.waitTicks(10);
			boolean hidden = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.hidden());
			int hiddenLines = context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.chat.sbpqol$visible());
			context.takeScreenshot("q7g-chat-hidden");
			context.waitTicks(130); context.takeScreenshot("q7h-chat-hidden-later");
			context.setScreen(() -> new ChatScreen("", false)); context.waitTicks(5); context.takeScreenshot("q7i-chat-hidden-box-open");
			int[] hideOff = context.computeOnClient(mc -> ChatSwitch.testHideSpot(mc.gui.screen().height));
			context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(hideOff[0], hideOff[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false)); context.waitTicks(3);
			context.setScreen(() -> null); context.waitTicks(5); context.takeScreenshot("q7j-chat-back");
			boolean shown = !context.computeOnClient(mc -> com.sakirablossom.sbpqol.ChatView.hidden());
			System.out.println("CHATHIDE hidden " + hidden + " lines " + hiddenLines + " of " + (backLines + 1) + " shown again " + shown);
			if (!hidden || hiddenLines != backLines + 1 || !shown) throw new AssertionError("Hide chat: hidden " + hidden + ", lines " + hiddenLines + " of " + (backLines + 1) + ", shown again " + shown);
			// in the party view: the two party lines and the mod's own lines; the co-op line that came meanwhile is back afterwards
			if (partyLines < 2 || partyLines >= allLines || stillParty != partyLines || backLines != allLines + 1 || !viewNow.equals("ALL")) throw new AssertionError("Show button: all " + allLines + ", party " + partyLines + ", then " + stillParty + ", back " + backLines + " " + viewNow);

			// full brightness: at midnight, off and on
			world.getServer().runCommand("/time set midnight"); context.waitTicks(40);
			context.takeScreenshot("q7c-night");
			int raised = context.computeOnClient(mc -> Bright.testRaised);
			context.runOnClient(mc -> QolMod.config().bright = true); context.waitTicks(40);
			context.takeScreenshot("q7d-night-bright");
			if (context.computeOnClient(mc -> Bright.testRaised) <= raised) throw new AssertionError("Full brightness did not reach the game's light");
			context.runOnClient(mc -> QolMod.config().bright = false);
			world.getServer().runCommand("/time set noon"); context.waitTicks(20);

			// the small list at the left edge: commissions from the player list, the slayer quest from the board at the side, the fishing line
			context.runOnClient(mc -> {
				Notes.testTab = java.util.List.of("Info", "Commissions:", " Mithril Miner: 45.5%", " Goblin Slayer: DONE", " Titanium Miner: 0%", "Powders:", " Mithril: 1,234");
				Notes.testSide = java.util.List.of("12/24/26 m12A", "Slayer Quest", "Revenant Horror IV", "(1,250/2,000) Combat XP", "www.hypixel.net");
				Notes.testCast = System.currentTimeMillis() - 12_300;
			});
			context.waitTicks(25);
			String rows = context.computeOnClient(mc -> Notes.testRows());
			System.out.println("NOTES " + rows);
			context.takeScreenshot("q11-notes");
			if (!rows.equals("Commissions | Mithril Miner  45.5% | Goblin Slayer  done | Titanium Miner  0% | Revenant Horror IV | (1,250/2,000) Combat XP | fishing")) throw new AssertionError("The list at the left edge: " + rows);
			context.runOnClient(mc -> { Notes.testBite = true; Notes.testSide = java.util.List.of("Slayer Quest", "Sven Packmaster III", "Slay the boss!"); Notes.testTab = java.util.List.of(); });
			context.waitTicks(25);
			rows = context.computeOnClient(mc -> Notes.testRows());
			context.takeScreenshot("q12-notes-bite");
			if (!rows.matches("Sven Packmaster III \\| Slay the boss! 0:\\d\\d \\| bite")) throw new AssertionError("The list at the left edge with a bite: " + rows);
			context.runOnClient(mc -> Notes.testSide = java.util.List.of("Slayer Quest", "Sven Packmaster III", "Boss slain!"));
			context.waitTicks(25);
			rows = context.computeOnClient(mc -> Notes.testRows());
			if (!rows.matches("Sven Packmaster III \\| Boss slain! in 0:\\d\\d \\| bite")) throw new AssertionError("The slayer fight is timed: " + rows);
			world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("\u00A7c\u00A7lSLAYER MINI-BOSS \u00A7r\u00A7fPack Enforcer \u00A7chas spawned!"), false));
			context.waitTicks(25);
			rows = context.computeOnClient(mc -> Notes.testRows());
			if (!rows.contains("| Mini-boss: Pack Enforcer |")) throw new AssertionError("A slayer mini-boss should be on the list: " + rows);

			// the SkyBlock calendar, counted from the clock: the date the wiki gives for one moment, and the lines for the list
			String[] times = {com.sakirablossom.sbpqol.Events.clock(1560275700L), com.sakirablossom.sbpqol.Events.clock(1560275700L + 600), com.sakirablossom.sbpqol.Events.clock(1560275700L + 675), com.sakirablossom.sbpqol.Events.clock(1560275700L + 1199), com.sakirablossom.sbpqol.Events.dateAndTime(1706800500L + 790)};
			if (!String.join(" ", times).equals("12:00am 12:00pm 1:30pm 11:50pm Late Spring 27, 3:40pm")) throw new AssertionError("SkyBlock time of day: " + String.join(" ", times));
			if (!com.sakirablossom.sbpqol.Events.date(1706800500L).equals("Late Spring 27, Year 329")) throw new AssertionError("SkyBlock date: " + com.sakirablossom.sbpqol.Events.date(1706800500L));
			context.runOnClient(mc -> { Notes.testQuiet(); Notes.testBite = false; Notes.testCast = 0; Notes.testSide = java.util.List.of(); Notes.testNow = 1798093500L; });      // 24 Dec 2026, 06:25 UTC: half an hour before the Traveling Zoo (and five minutes into a Jacob's Contest, which the quiet setting leaves out)
			context.waitTicks(25);
			rows = context.computeOnClient(mc -> Notes.testRows());
			if (!rows.equals("Traveling Zoo in 30m |")) throw new AssertionError("Events, the yearly ones: " + rows);
			context.runOnClient(mc -> { QolMod.config().noteEvents = 2; Notes.testNow = 1706800500L; });
			context.waitTicks(25);
			rows = context.computeOnClient(mc -> Notes.testRows());
			System.out.println("EVENTS " + rows);
			context.takeScreenshot("q12b-notes-events");
			if (!rows.equals("Coming up | Jacob's Contest now, 20m left | Dark Auction in 40m | New mayor now | Traveling Zoo in 1h 40m | Election opens in 1d 7h |")) throw new AssertionError("Events, always: " + rows);
			context.runOnClient(mc -> Notes.testSide = java.util.List.of("SKYBLOCK", " \u23E3 The Catacombs (F1)")); context.waitTicks(25);
			rows = context.computeOnClient(mc -> Notes.testRows());
			if (!rows.isEmpty()) throw new AssertionError("In a dungeon the events should be gone: " + rows);
			context.runOnClient(mc -> Notes.testSide = java.util.List.of());
			context.runOnClient(mc -> { QolMod.config().noteEvents = 1; Notes.testNow = 1798088400L; });
			context.runOnClient(mc -> { Notes.testBite = false; Notes.testCast = 0; Notes.testSide = java.util.List.of(); });
			context.waitTicks(25);
			if (!context.computeOnClient(mc -> Notes.testRows()).isEmpty()) throw new AssertionError("With nothing to say the list is gone");

			// places from the chat: a pin for "x: .., y: .., z: .." with the name of who wrote it; your own key writes yours
			context.runOnClient(mc -> {
				int x = mc.player.getBlockX(), y = mc.player.getBlockY(), z = mc.player.getBlockZ();
				Spots.chat("Party > [MVP+] Notch: come here x: " + x + ", y: " + (y + 1) + ", z: " + (z + 6));
				Spots.chat("Co-op > Alex: x: " + (x + 3) + " y: " + (y + 2) + " z: " + (z + 9) + " chest");
				Spots.chat("Notch: nothing to see x 1 y 2 z 3");
			});
			context.waitTicks(10);
			String pins = context.computeOnClient(mc -> Spots.testSpots());
			int[] me = context.computeOnClient(mc -> new int[]{mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()});
			System.out.println("SPOTS " + pins);
			context.takeScreenshot("q13-places");
			if (!pins.equals("Notch@" + me[0] + "," + (me[1] + 1) + "," + (me[2] + 6) + " Alex@" + (me[0] + 3) + "," + (me[1] + 2) + "," + (me[2] + 9))) throw new AssertionError("Pins: " + pins);
			context.runOnClient(mc -> Spots.send(mc)); context.waitTicks(10);
			String place = context.computeOnClient(mc -> Spots.testSent);
			if (!place.equals("x: " + me[0] + ", y: " + me[1] + ", z: " + me[2])) throw new AssertionError("Your place went out as: " + place);

			// the mouse lock and the yaw and pitch line
			context.runOnClient(mc -> { com.sakirablossom.sbpqol.Zoom.locked = true; QolMod.config().noteAngles = true; }); context.waitTicks(15);
			context.takeScreenshot("q14-mouse-lock");
			context.runOnClient(mc -> { com.sakirablossom.sbpqol.Zoom.locked = false; QolMod.config().noteAngles = false; });

			icons(context);

			// the settings page, section by section
			for (int i = 0; i < 5; i++) {
				int n = i;
				context.runOnClient(mc -> QolScreen.tab = n);
				context.setScreen(QolScreen::new); context.waitTicks(15);
				context.takeScreenshot("q8-settings-" + (i + 1));
				String clash = context.computeOnClient(mc -> {      // no button may lie over another one
					var widgets = new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
					for (var w : mc.gui.screen().children()) if (w instanceof net.minecraft.client.gui.components.AbstractWidget a && a.visible) widgets.add(a);
					for (int a = 0; a < widgets.size(); a++) for (int b = a + 1; b < widgets.size(); b++) {
						var p = widgets.get(a); var q = widgets.get(b);
						if (p.getX() < q.getX() + q.getWidth() && q.getX() < p.getX() + p.getWidth() && p.getY() < q.getY() + q.getHeight() && q.getY() < p.getY() + p.getHeight()) return p.getX() + "," + p.getY() + " over " + q.getX() + "," + q.getY();
					}
					return "";
				});
				if (!clash.isEmpty()) throw new AssertionError("Buttons overlap in section " + (n + 1) + ": " + clash);
				context.setScreen(() -> null);
			}
		}
	}
}
