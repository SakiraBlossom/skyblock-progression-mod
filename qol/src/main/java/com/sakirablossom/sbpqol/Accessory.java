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

import java.util.regex.Pattern;

/**
 * The short way into the accessory bag (SakiraBlossom's wish): a click with the mouse wheel on an accessory in your inventory opens the bag, and the
 * accessory gets a bright frame there, so one shift-click puts it in. One click of yours, one command (/accessories). The mod never clicks in Hypixel's
 * menu itself: putting the accessory in stays your own click.
 */
public final class Accessory {
	private Accessory() {}

	/** An open menu tells which slot the mouse is over. */
	public interface Hovered { Slot sbpqol$hovered(); }

	/** The last line of every SkyBlock item: how rare it is and what it is. */
	private static final Pattern KIND = Pattern.compile("^(?:. )?(?:VERY )?(?:COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|SUPREME|ULTIMATE)\\b.*\\b(?:ACCESSORY|HATCESSORY)\\b.*$");
	/** The accessory that is on its way into the bag (see Locks.keyOf), and until when its frame shows. */
	private static String going = "";
	private static long until;
	/** For the tests: the last command that went out. */
	public static String testSent = "";

	private static String plain(String s) { return s.replaceAll("\u00A7.", "").trim(); }

	public static boolean is(ItemStack st) {
		var lore = st.isEmpty() ? null : st.get(DataComponents.LORE);
		if (lore == null) return false;
		for (int i = lore.lines().size() - 1; i >= 0; i--) if (KIND.matcher(plain(lore.lines().get(i).getString())).matches()) return true;
		return false;
	}

	private static boolean bag(Screen s) { return plain(s.getTitle().getString()).startsWith("Accessory Bag"); }

	static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?>)) return;
			ScreenMouseEvents.allowMouseClick(screen).register((sc, click) -> click.button() != 2 || !clicked(mc, sc));
		});
	}

	/** The mouse wheel was pressed: true when it was on one of your accessories, and the bag opens. */
	private static boolean clicked(Minecraft mc, Screen screen) {
		if (!QolMod.config().accessoryClick || !QolMod.onSkyblock() || mc.player == null || !(screen instanceof Hovered h)) return false;
		Slot slot = h.sbpqol$hovered();
		if (slot == null || !(slot.container instanceof Inventory) || !is(slot.getItem()) || !mc.player.containerMenu.getCarried().isEmpty()) return false;
		going = Locks.keyOf(slot.getItem());
		until = System.currentTimeMillis() + 20_000;
		if (bag(screen)) return true;                                       // the bag is open already: only show the frame again
		testSent = "accessories";
		mc.player.connection.sendCommand("accessories");
		return true;
	}

	/** The frame round the accessory while the bag is open; it breathes, so you find it at once. */
	public static void draw(GuiGraphicsExtractor g, Screen screen, Slot slot) {
		if (going.isEmpty() || !(slot.container instanceof Inventory) || !bag(screen)) return;
		long now = System.currentTimeMillis();
		if (now > until) { going = ""; return; }
		if (!slot.hasItem() || !Locks.keyOf(slot.getItem()).equals(going)) return;
		int x = slot.x, y = slot.y, shine = (int) (70 + 50 * Math.sin(now / 160.0)) << 24 | 0xFFD24A, dark = 0xFF5A2E08, light = 0xFFFFE27A, gold = 0xFFF2A81E;
		g.fill(x, y, x + 16, y + 16, shine);                                 // a warm light over the item, and a gold frame with a dark line inside, so it stands out on light and dark menus
		g.fill(x - 1, y - 1, x + 17, y, light); g.fill(x - 1, y, x, y + 17, light);
		g.fill(x, y + 16, x + 17, y + 17, gold); g.fill(x + 16, y, x + 17, y + 16, gold);
		g.fill(x, y, x + 16, y + 1, dark); g.fill(x, y + 15, x + 16, y + 16, dark); g.fill(x, y + 1, x + 1, y + 15, dark); g.fill(x + 15, y + 1, x + 16, y + 15, dark);
		Locks.say("Shift-click puts it into the bag", 300);
	}
}
