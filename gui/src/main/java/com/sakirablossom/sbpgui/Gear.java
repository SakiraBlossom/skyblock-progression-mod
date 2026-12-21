package com.sakirablossom.sbpgui;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Necklace, cloak, belt and gloves: where they are in Hypixel's menus, and what you wore last (remembered on this PC). */
public final class Gear {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui-equipment.json");
	private static final Pattern KIND = Pattern.compile("\\b(?:NECKLACE|CLOAK|BELT|GLOVES|BRACELET)\\b");
	private static final int[] USUAL = {10, 19, 28, 37};
	private static boolean loaded = false;

	private Gear() {}

	/** The page with your real equipment slots ("Stats & Equipment", older name "Your Equipment and Stats"). */
	static boolean page(String title) { return title.contains("Equipment") && title.contains("Stats"); }

	/** A necklace, cloak, belt or gloves? Hypixel writes it in the last lines: "LEGENDARY NECKLACE". */
	static boolean piece(ItemStack st) {
		if (st.isEmpty()) return false;
		for (String l : Items.lore(st)) if (Rarity.of(List.of(l)) != null && KIND.matcher(l).find()) return true;
		return false;
	}

	/** The four things in one column that are no background, or null while the menu is still filling up. */
	private static int[] column(ChestMenu menu, int c) {
		int[] out = new int[4];
		int n = 0;
		for (int i = c; i < menu.getRowCount() * 9 && n < 4; i += 9) { ItemStack st = menu.getSlot(i).getItem(); if (!st.isEmpty() && !Items.filler(st)) out[n++] = i; }
		return n == 4 ? out : null;
	}

	/** Where the four slots are on the page. */
	static int[] slots(ChestMenu menu) { int[] c = column(menu, 1); return c == null ? USUAL : c; }

	static void read(String title, ChestMenu menu) {
		if (page(title)) keep(menu, column(menu, 1));
		else if (title.contains("Equipment Sets")) for (int i = 36; i < 45 && i < menu.getRowCount() * 9; i++)
			if (menu.getSlot(i).getItem().getItem().toString().contains("lime_dye")) keep(menu, column(menu, i % 9));      // the set you wear has the green dye
	}

	private static void keep(ChestMenu menu, int[] at) {
		if (at == null) return;
		load();
		boolean fresh = !Side.sawEquipment;
		for (int i = 0; i < 4; i++) {
			ItemStack st = menu.getSlot(at[i]).getItem();
			if (SbScreen.free(st)) st = ItemStack.EMPTY;
			if (!ItemStack.matches(st, Side.EQUIPMENT[i])) { Side.EQUIPMENT[i] = st.copy(); fresh = true; }
		}
		Side.sawEquipment = true;
		if (fresh) save();
	}

	static void load() {
		var level = Minecraft.getInstance().level;
		if (loaded || level == null) return;
		loaded = true;
		try {
			if (!Files.exists(FILE)) return;
			var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			JsonArray a = JsonParser.parseString(Files.readString(FILE)).getAsJsonArray();
			for (int i = 0; i < 4 && i < a.size(); i++) if (a.get(i).isJsonObject()) { int n = i; ItemStack.CODEC.parse(ops, a.get(i)).result().ifPresent(st -> Side.EQUIPMENT[n] = st); }
			Side.sawEquipment = true;
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't read the equipment", e); }
	}

	private static void save() {
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		try {
			var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			JsonArray a = new JsonArray();
			for (ItemStack st : new ArrayList<>(List.of(Side.EQUIPMENT))) { var j = st.isEmpty() ? null : ItemStack.CODEC.encodeStart(ops, st).result().orElse(null); a.add(j); }
			Files.writeString(FILE, a.toString());
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't save the equipment", e); }
	}

	/** For the automatic tests: forget everything and read the file again. */
	public static void testReload() { for (int i = 0; i < 4; i++) Side.EQUIPMENT[i] = ItemStack.EMPTY; Side.sawEquipment = false; loaded = false; load(); }
	public static boolean testPiece(ItemStack st) { return piece(st); }
}
