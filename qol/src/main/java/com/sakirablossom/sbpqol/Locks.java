package com.sakirablossom.sbpqol;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Item locks. Press the lock key over an item in any menu and that item gets a small padlock. A locked item cannot leave you by
 * accident: the drop key does nothing for it, it cannot be thrown out of a menu, and it cannot be clicked into an NPC shop, the
 * salvage menu, a trade, the auction house or a dungeon chest. You can still move it around your own inventory and storage.
 *
 * A lock only ever stops one of YOUR OWN clicks or key presses. Nothing is clicked, moved or sent by the mod.
 * In dungeons the drop key stays free, because Hypixel uses it there for your class abilities (and drops nothing).
 */
public final class Locks {
	private Locks() {}

	public static KeyMapping key;
	private static final Pattern UUID = Pattern.compile("(?<![A-Za-z_])uuid:\"([0-9a-fA-F-]{32,36})\""), ID = Pattern.compile("(?<![A-Za-z_])id:\"([A-Za-z0-9_:;.-]+)\"");
	private static final Map<ItemStack, String> SEEN = new IdentityHashMap<>();
	private static String flashed = "";
	private static long flashUntil, noteUntil, rang, dungeonChecked;
	private static String note = "";
	private static boolean dungeon;
	/** Only for the tests: act as if in a dungeon or not (null: look at the board at the side). */
	public static Boolean testDungeon;
	public static String testNote = "";

	private static String plain(String s) { return s.replaceAll("\u00A7.", "").trim(); }

	/**
	 * What a lock holds on to. A SkyBlock item that has its own id number (swords, armor, pets, tools) is locked alone;
	 * anything that stacks is locked by its kind; an item that is not from SkyBlock by its kind and name.
	 */
	public static String keyOf(ItemStack st) {
		if (st.isEmpty()) return "";
		if (SEEN.size() > 800) SEEN.clear();
		return SEEN.computeIfAbsent(st, s -> {
			String data = String.valueOf(s.get(DataComponents.CUSTOM_DATA));
			Matcher m = UUID.matcher(data);
			if (m.find()) return "u:" + m.group(1);
			m = ID.matcher(data);
			if (m.find()) return "i:" + m.group(1);
			return "n:" + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath() + "/" + plain(s.getHoverName().getString());
		});
	}

	private static boolean on() { return QolMod.config().locks && QolMod.onSkyblock() && !QolMod.config().locked.isEmpty(); }
	public static boolean locked(ItemStack st) { return on() && !st.isEmpty() && QolMod.config().locked.contains(keyOf(st)); }

	/** The lock key went down in a menu while the mouse was over an item: lock it, or take the lock off. */
	public static boolean pressed(KeyEvent e, ItemStack st) {
		if (key == null || !QolMod.config().locks || !QolMod.onSkyblock() || st.isEmpty() || !key.matches(e)) return false;
		String k = keyOf(st);
		Config c = QolMod.config();
		boolean now = !c.locked.remove(k);
		if (now) c.locked.add(k);
		c.save();
		say((now ? "Locked: " : "Unlocked: ") + plain(st.getHoverName().getString()) + (now ? "  (" + keyName() + " again unlocks it)" : ""), 1500);
		Minecraft mc = Minecraft.getInstance();
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, now ? .8f : 1.3f));
		return true;
	}

	/** The key you have set for the locks, by the name the game shows for it. */
	private static String keyName() { return key.getTranslatedKeyMessage().getString(); }
	/** How to take a lock off, with the real key: "press L on it in your inventory". */
	private static String how(String where) { return key == null || key.isUnbound() ? "set the lock key in Options > Controls" : "press " + keyName() + " on it" + (where.isEmpty() ? "" : " " + where); }

	static boolean inDungeon(Minecraft mc) {
		if (testDungeon != null) return testDungeon;
		long now = System.currentTimeMillis();
		if (now - dungeonChecked > 1000) {
			dungeonChecked = now;
			dungeon = false;
			for (String l : Notes.side(mc)) if (l.contains("The Catacombs")) dungeon = true;
		}
		return dungeon;
	}

	/** A menu of an NPC that buys things: it has a "Sell Item" or "Sell Inventory" button, or an item you can buy back. */
	private static boolean shop(AbstractContainerMenu menu) {
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory || !s.hasItem()) continue;
			String name = plain(s.getItem().getHoverName().getString());
			if (name.equals("Sell Item") || name.equals("Sell Inventory")) return true;
			var lore = s.getItem().get(DataComponents.LORE);
			if (lore != null) for (var line : lore.lines()) if (line.getString().contains("buyback")) return true;
		}
		return false;
	}

	/** The menus that take an item away from you for good, or hand it to someone else. */
	private static boolean takes(Minecraft mc, AbstractContainerMenu menu, String title) {
		return title.equals("Salvage Items") || title.startsWith("You  ") || title.endsWith("Auction House") || title.equals("Create Auction") || title.equals("Create BIN Auction")
			|| title.equals("Chest") && inDungeon(mc) || shop(menu);
	}

	/**
	 * A click in a menu, before it goes anywhere: true when it must not go through because it would lose a locked item.
	 * slot is the slot under the mouse (null outside the menu), button is the mouse button, or for a number key the hotbar place.
	 */
	public static boolean stops(AbstractContainerMenu menu, String title, Slot slot, int slotId, int button, ContainerInput input) {
		if (!on()) return false;
		Minecraft mc = Minecraft.getInstance();
		title = plain(title);
		ItemStack held = menu.getCarried();
		// spreading a stack by dragging: every step of it is held back alike, and only in a menu that takes items
		if (input == ContainerInput.QUICK_CRAFT) return locked(held) && takes(mc, menu, title) && refuse(held, "is locked. To unlock: " + how(""));
		if (slotId == AbstractContainerMenu.SLOT_CLICKED_OUTSIDE) return locked(held) && refuse(held, "would be thrown out");
		if (slot == null) return false;
		ItemStack st = slot.getItem();
		if (input == ContainerInput.THROW) return locked(st) && refuse(st, "is locked. To unlock: " + how(""));
		boolean mine = slot.container instanceof Inventory;
		if (mine && locked(st) && takes(mc, menu, title)) return refuse(st, "is locked. To unlock: " + how(""));
		if (!mine && takes(mc, menu, title)) {                             // putting it in from the mouse, or with a number key
			if (locked(held)) return refuse(held, "is locked. To unlock: " + how(""));
			if (input == ContainerInput.SWAP && mc.player != null && button >= 0 && button < 9 && locked(mc.player.getInventory().getItem(button))) return refuse(mc.player.getInventory().getItem(button), "is locked. To unlock: " + how(""));
		}
		return false;
	}

	/** The drop key outside a menu: true when the item in your hand stays where it is. */
	public static boolean stopsDrop(ItemStack inHand) {
		if (!locked(inHand)) return false;
		if (inDungeon(Minecraft.getInstance())) return false;              // there the key is for class abilities
		return refuse(inHand, "is locked. To unlock: " + how("in your inventory"));
	}

	private static boolean refuse(ItemStack st, String why) {
		flashed = keyOf(st);
		flashUntil = System.currentTimeMillis() + 700;
		say(plain(st.getHoverName().getString()) + " " + why, 2200);
		long now = System.currentTimeMillis();
		if (now - rang > 600) { rang = now; Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.1f)); }
		return true;
	}

	static void say(String text, int ms) { note = text; testNote = text; noteUntil = System.currentTimeMillis() + ms; }

	/** The small padlock in the lower left corner of a locked slot; red for a moment when the lock has just stopped something. */
	public static void draw(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
		if (!locked(st)) return;
		boolean red = System.currentTimeMillis() < flashUntil && keyOf(st).equals(flashed);
		padlock(g, x, y + 9, red);
	}

	/** Seven pixels high, five wide: a steel shackle on a golden body with a keyhole. */
	static void padlock(GuiGraphicsExtractor g, int x, int y, boolean red) {
		int edge = 0xFF2A1C08, steel = red ? 0xFFFFB0A8 : 0xFFE4E0EC, body = red ? 0xFFE0463C : 0xFFF2C14E, shade = red ? 0xFFA82A24 : 0xFFC8922A;
		g.fill(x + 1, y, x + 6, y + 1, edge);                                // the shackle with its dark rim
		g.fill(x + 1, y + 1, x + 2, y + 3, edge); g.fill(x + 5, y + 1, x + 6, y + 3, edge);
		g.fill(x + 2, y + 1, x + 5, y + 2, steel);
		g.fill(x + 2, y + 2, x + 3, y + 3, steel); g.fill(x + 4, y + 2, x + 5, y + 3, steel);
		g.fill(x, y + 3, x + 7, y + 7, edge);                                // the body
		g.fill(x + 1, y + 3, x + 6, y + 6, body);
		g.fill(x + 1, y + 5, x + 6, y + 6, shade);
		g.fill(x + 3, y + 4, x + 4, y + 6, edge);                            // the keyhole
	}

	private static final boolean WITH_GUI = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyblock-progression-gui");

	static void register() {
		// The GUI mod draws its own hotbar: it asks this check and puts the padlock on its slots. Without it, the game's hotbar gets them here.
		net.fabricmc.loader.api.FabricLoader.getInstance().getObjectShare().put("skyblock-progression-qol:locked", (java.util.function.Predicate<ItemStack>) Locks::locked);
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblock-progression-qol", "hotbar_locks"), (g, t) -> {
			Minecraft mc = Minecraft.getInstance();
			if (WITH_GUI || mc.player == null || !on()) return;
			for (int i = 0; i < 9; i++) if (locked(mc.player.getInventory().getItem(i))) padlock(g, g.guiWidth() / 2 - 88 + i * 20, g.guiHeight() - 19 + 9, false);
		});
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblock-progression-qol", "locks"), (g, t) -> {
			if (Minecraft.getInstance().gui.screen() == null) note(g, g.guiWidth(), g.guiHeight() / 2 + 14);
		});
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)
				net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterForeground(screen).register((sc, g, mouseX, mouseY, t) -> note(g, g.guiWidth(), 6));
		});
	}

	/** The line that says what a lock just did: just under the crosshair while you play, at the top of the screen over an open menu. */
	static void note(GuiGraphicsExtractor g, int width, int y) {
		if (System.currentTimeMillis() >= noteUntil || note.isEmpty()) return;
		var f = Minecraft.getInstance().font;
		int w = f.width(note) + 16, x = (width - w) / 2;
		g.fill(x, y, x + w, y + 13, 0xD0140E1A);
		g.fill(x, y, x + w, y + 1, 0xFFF2C14E);
		padlock(g, x + 3, y + 3, false);
		g.text(f, note, x + 12, y + 3, 0xFFFFFFFF, true);
	}
}
