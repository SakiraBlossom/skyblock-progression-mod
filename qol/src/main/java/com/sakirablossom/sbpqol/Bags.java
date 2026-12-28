package com.sakirablossom.sbpqol;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The short way into your bags (SakiraBlossom's wish): a click with the mouse wheel on an item in your inventory opens the bag it belongs in (accessories,
 * arrows, potions, bait, sacks and what goes into them), and the item gets a bright frame there, so one shift-click puts it in. One click of yours,
 * one command. The mod never clicks in Hypixel's menu itself: putting the item in stays your own click.
 */
public final class Bags {
	private Bags() {}

	/** An open menu tells which slot the mouse is over, and where its slots start. */
	public interface Hovered { Slot sbpqol$hovered(); int[] sbpqol$corner(); }

	/** Every bag: its command, what is in the title of its menu, and if the command needs the Cookie Buff (without it "Your Bags" opens). */
	public enum Bag {
		ACCESSORIES("accessories", "Accessory Bag", true), QUIVER("quiver", "Quiver", true), POTIONS("potionbag", "Potion Bag", true), BAIT("baitsack", "Bait Sack", false), SACK("sacks", "Sack of Sacks", false), INTO_SACKS("sacks", "Sack of Sacks", false);
		final String command, title;
		final boolean cookie;
		Bag(String command, String title, boolean cookie) { this.command = command; this.title = title; this.cookie = cookie; }
		/** Hypixel's own button ("Insert inventory") puts these in. The Bait Sack is a sack since October 2026: if its menu has such a button it gets the frame, otherwise the bait. */
		boolean button(Screen s) { return this == INTO_SACKS || this == BAIT && s instanceof AbstractContainerScreen<?> c && c.getMenu().slots.stream().anyMatch(Bags::inserts); }
	}

	/** The last line of every SkyBlock item: how rare it is and what it is. */
	private static final Pattern KIND = Pattern.compile("^(?:. )?(?:SHINY )?(?:VERY )?(?:COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|SUPREME|ULTIMATE)\\b ?(.*?)(?: .)?$"),
		ID = Pattern.compile("(?<![A-Za-z_])id:\"([A-Za-z0-9_:;-]+)\"");
	/** The item that is on its way into a bag (see Locks.keyOf), which bag, and until when its frame shows. */
	private static String going = "";
	private static Bag into;
	private static long until;
	private static Set<String> sackable;
	/** For the tests: the last command that went out. */
	public static String testSent = "";
	/** For the pictures: as if the wheel had been clicked on it. */
	public static void testGo(ItemStack st) { going = Locks.keyOf(st); into = of(st); until = System.currentTimeMillis() + 20_000; shownAt = 0; stepped = false; }
	/** For the tests: a frame is on the screen right now. */
	public static boolean testFramed() { return !going.isEmpty() && System.currentTimeMillis() - shownAt < 300; }
	/** When the frame was on the screen last, 0 if not yet. */
	private static long shownAt = 0;
	/** It was on a bag in "Your Bags". */
	private static boolean stepped = false;
	private static boolean stillHere(String key) { var p = Minecraft.getInstance().player; if (p != null) for (int i = 0; i < 36; i++) { ItemStack st = p.getInventory().getItem(i); if (!st.isEmpty() && Locks.keyOf(st).equals(key)) return true; } return false; }

	private static String plain(String s) { return s.replaceAll("\u00A7.", "").trim(); }

	/** What goes into the sacks (list: NotEnoughUpdates community, MIT; see sacks-licence.txt). */
	private static boolean sackable(String id) {
		if (sackable == null) {
			sackable = new HashSet<>();
			try (var in = new BufferedReader(new InputStreamReader(Bags.class.getResourceAsStream("/sacks.txt"), StandardCharsets.UTF_8))) { in.lines().forEach(l -> sackable.add(l.trim())); }
			catch (Exception e) { QolMod.LOG.warn("Couldn't read what goes into the sacks", e); }
		}
		return sackable.contains(id.replace('-', ':'));
	}

	/** The bag an item belongs in, or null. */
	public static Bag of(ItemStack st) {
		if (st.isEmpty()) return null;
		var lore = st.get(DataComponents.LORE);
		String kind = "";
		if (lore != null) for (int i = lore.lines().size() - 1; i >= 0 && kind.isEmpty(); i--) { Matcher m = KIND.matcher(plain(lore.lines().get(i).getString())); if (m.matches()) kind = m.group(1); }
		if (kind.endsWith("CESSORY")) return Bag.ACCESSORIES;               // ACCESSORY and HATCESSORY
		if (kind.equals("ARROW")) return Bag.QUIVER;
		if (kind.equals("BAIT")) return Bag.BAIT;                              // the Fishing Bag became the Bait Sack in October 2026
		if (kind.equals("SACK")) return Bag.SACK;
		Matcher m = ID.matcher(String.valueOf(st.get(DataComponents.CUSTOM_DATA)));
		if (!m.find()) return null;
		String id = m.group(1);
		if (id.equals("POTION") && plain(st.getHoverName().getString()).contains("Potion") || id.startsWith("GOD_POTION") || id.endsWith("_MIXIN")) return Bag.POTIONS;
		if (id.endsWith("_SACK") && !id.equals("INK_SACK")) return Bag.SACK;
		return sackable(id) ? Bag.INTO_SACKS : null;
	}

	private static boolean inserts(Slot slot) { return !(slot.container instanceof Inventory) && slot.hasItem() && plain(slot.getItem().getHoverName().getString()).toLowerCase(java.util.Locale.ROOT).startsWith("insert"); }
	private static boolean open(Screen s, Bag bag) { return bag != null && plain(s.getTitle().getString()).contains(bag.title); }
	private static boolean yours(Screen s) { return plain(s.getTitle().getString()).contains("Your Bags"); }

	static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?>)) return;
			ScreenMouseEvents.allowMouseClick(screen).register((sc, click) -> click.button() != 2 || !clicked(mc, sc));
			ScreenEvents.remove(screen).register(sc -> { if (shownAt != 0) going = ""; });      // the menu with the frame in it is closed, or the bag you clicked opens: done
		});
	}

	/** The mouse wheel was pressed: true when it was on one of your items that has a bag, and the bag opens. */
	private static boolean clicked(Minecraft mc, Screen screen) {
		if (!QolMod.config().accessoryClick || !QolMod.onSkyblock() || mc.player == null || !(screen instanceof Hovered h)) return false;
		Slot slot = h.sbpqol$hovered();
		if (slot == null || !(slot.container instanceof Inventory) || !mc.player.containerMenu.getCarried().isEmpty()) return false;
		Bag bag = of(slot.getItem());
		if (bag == null) return false;
		going = Locks.keyOf(slot.getItem());
		into = bag;
		until = System.currentTimeMillis() + 20_000;
		shownAt = 0; stepped = false;
		if (open(screen, bag) || bag.cookie && Cookie.off() && yours(screen)) return true;                                 // the bag is open already: only show the frame again
		testSent = bag.cookie ? Cookie.way(bag.command) : bag.command;
		mc.player.connection.sendCommand(testSent);
		return true;
	}

	/** The frame round the item while the bag is open; it breathes, so you find it at once. What goes into the sacks has a button of Hypixel's for it: then that one gets the frame. */
	public static void draw(GuiGraphicsExtractor g, Screen screen, Slot slot) {
		if (going.isEmpty() || !slot.hasItem()) return;
		// the bag it showed you is open now: done. Or it was on the screen and now is not: you closed the menu, or the item is in its bag
		if (stepped && !yours(screen) || shownAt != 0 && System.currentTimeMillis() - shownAt > 500) { going = ""; return; }
		boolean step = into != null && into.cookie && yours(screen);        // no Cookie Buff: first the right bag in "Your Bags"
		if (!step && !open(screen, into)) return;
		long now = System.currentTimeMillis();
		if (now > until) { going = ""; return; }
		boolean mine = slot.container instanceof Inventory;
		String name = plain(slot.getItem().getHoverName().getString());
		if (step ? mine || !name.contains(into.title) : into.button(screen) ? !inserts(slot) : !mine || !Locks.keyOf(slot.getItem()).equals(going)) return;
		if (into.button(screen) && !step && !stillHere(going)) { going = ""; return; }      // everything is in
		shownAt = now; stepped = step;
		int x = slot.x, y = slot.y, shine = (int) (70 + 50 * Math.sin(now / 160.0)) << 24 | 0xFFD24A, dark = 0xFF5A2E08, light = 0xFFFFE27A, gold = 0xFFF2A81E;
		g.fill(x, y, x + 16, y + 16, shine);                                 // a warm light over the item, and a gold frame with a dark line inside, so it stands out on light and dark menus
		g.fill(x - 1, y - 1, x + 17, y, light); g.fill(x - 1, y, x, y + 17, light);
		g.fill(x, y + 16, x + 17, y + 17, gold); g.fill(x + 16, y, x + 17, y + 16, gold);
		g.fill(x, y, x + 16, y + 1, dark); g.fill(x, y + 15, x + 16, y + 16, dark); g.fill(x, y + 1, x + 1, y + 15, dark); g.fill(x + 15, y + 1, x + 16, y + 15, dark);
		if (step) { until = now + 20_000; Locks.say("No Cookie Buff: click the " + into.title, 300); return; }
		Locks.say(into.button(screen) ? "Insert inventory puts everything into your sacks" : "Shift-click puts it into the bag", 300);
	}
}
