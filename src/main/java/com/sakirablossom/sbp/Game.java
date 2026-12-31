package com.sakirablossom.sbp;

import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads what the game shows: chat lines, the sidebar, the tab list and menus the player opens.
 * It never clicks, sends packets or changes anything. Each part is wrapped so a game update
 * that renames something only switches that one part off instead of crashing the game.
 */
public final class Game {
	public static final String IRONMAN = "\u2672"; // ♲

	// ---------- where are we ----------
	/** For the tests: the sidebar as if we were on SkyBlock. */
	static List<String> pretend = null, pretendTab = List.of();
	public static boolean onHypixel(Minecraft mc) {
		if (pretend != null) return true;
		try {
			var server = mc.getCurrentServer();
			String ip = server == null ? "" : server.ip.toLowerCase(Locale.ROOT);
			return ip.contains("hypixel.net") || ip.contains("hypixel.io");
		} catch (Throwable t) { return false; }
	}

	/** Sidebar title first, then its lines (formatting removed). Empty when there is no sidebar. */
	public static List<String> sidebar(Minecraft mc) {
		if (pretend != null) return pretend;
		List<String> lines = new ArrayList<>();
		try {
			if (mc.level == null) return lines;
			Scoreboard sb = mc.level.getScoreboard();
			Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
			if (obj == null) return lines;
			lines.add(strip(obj.getDisplayName().getString()));
			for (ScoreHolder h : sb.getTrackedPlayers()) {
				if (!sb.listPlayerScores(h).containsKey(obj)) continue;
				PlayerTeam team = sb.getPlayersTeam(h.getScoreboardName());
				if (team == null) continue;
				String s = strip(team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString());
				if (!s.isBlank()) lines.add(s);
			}
		} catch (Throwable t) { SbpMod.once("sidebar", t); }
		return lines;
	}

	/** The tab list's "Profile: Apple ♲" line, or "" if not shown. */
	public static String tabProfileLine(Minecraft mc) {
		try {
			if (mc.getConnection() == null) return "";
			for (PlayerInfo e : mc.getConnection().getOnlinePlayers()) {
				if (e.getTabListDisplayName() == null) continue;
				String s = strip(e.getTabListDisplayName().getString()).trim();
				if (s.startsWith("Profile: ")) return s;
			}
		} catch (Throwable t) { SbpMod.once("tablist", t); }
		return "";
	}

	/** Every line of the player list, formatting removed. */
	public static List<String> tabLines(Minecraft mc) {
		if (pretend != null) return pretendTab;
		List<String> out = new ArrayList<>();
		try {
			if (mc.getConnection() == null) return out;
			for (PlayerInfo e : mc.getConnection().getOnlinePlayers()) {
				if (e.getTabListDisplayName() == null) continue;
				String s = strip(e.getTabListDisplayName().getString()).trim();
				if (!s.isEmpty()) out.add(s);
			}
		} catch (Throwable t) { SbpMod.once("tablist", t); }
		return out;
	}

	public static String strip(String s) {
		String r = s == null ? "" : ChatFormatting.stripFormatting(s);
		return r == null ? "" : r;
	}

	// ---------- menus and items ----------
	/** Name shown on an item, formatting removed ("" for empty slots). */
	public static String itemName(ItemStack st) {
		try { return st == null || st.isEmpty() ? "" : strip(st.getHoverName().getString()).trim(); }
		catch (Throwable t) { SbpMod.once("itemname", t); return ""; }
	}

	/** Item names in the player's own inventory (hotbar, main, armor). */
	public static List<String> inventoryNames(Minecraft mc) {
		List<String> out = new ArrayList<>();
		try {
			if (mc.player == null) return out;
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) { String n = itemName(inv.getItem(i)); if (!n.isEmpty()) out.add(n); }
		} catch (Throwable t) { SbpMod.once("inventory", t); }
		return out;
	}

	/** An open chest-like menu: its title and the names of the items in the menu's own slots (not the player's inventory). */
	public record Menu(String title, List<String> names) {}

	/** The open screen, tracked through Fabric's screen events (works on every game version). */
	private static Screen openScreen = null;
	public static void trackScreens() {
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			openScreen = screen;
			ScreenEvents.remove(screen).register(gone -> { if (openScreen == gone) openScreen = null; });
		});
	}

	/** One item of an open menu: its name and the lines of its description, formatting removed. */
	public record Item(String name, List<String> lore) {}

	/** The items in the open menu's own slots (not the player's inventory), with their descriptions. */
	public static List<Item> openItems(Minecraft mc) {
		List<Item> out = new ArrayList<>();
		try {
			if (!(openScreen instanceof AbstractContainerScreen<?> s)) return out;
			for (Slot slot : s.getMenu().slots) {
				if (slot.container instanceof Inventory) continue;
				ItemStack st = slot.getItem();
				String n = itemName(st);
				if (n.isEmpty()) continue;
				List<String> lore = new ArrayList<>();
				var lines = st.get(net.minecraft.core.component.DataComponents.LORE);
				if (lines != null) for (var c : lines.lines()) lore.add(strip(c.getString()));
				out.add(new Item(n, lore));
			}
		} catch (Throwable t) { SbpMod.once("menu-items", t); }
		return out;
	}

	public static Menu openMenu(Minecraft mc) {
		try {
			if (!(openScreen instanceof AbstractContainerScreen<?> s)) return null;
			List<String> names = new ArrayList<>();
			for (Slot slot : s.getMenu().slots) {
				if (slot.container instanceof Inventory) continue;
				String n = itemName(slot.getItem());
				if (!n.isEmpty()) names.add(n);
			}
			return new Menu(strip(s.getTitle().getString()).trim(), names);
		} catch (Throwable t) { SbpMod.once("menu", t); return null; }
	}

	/** Menus that hold the player's own items, so everything in them is owned. */
	public static boolean isStorage(String title) {
		return title.startsWith("Accessory Bag") || title.startsWith("Ender Chest") || title.contains("Backpack") || title.startsWith("Personal Vault");
	}

}
