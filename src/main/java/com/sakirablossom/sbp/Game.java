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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads what the game shows: chat lines, the sidebar, the tab list and menus the player opens.
 * It never clicks, sends packets or changes anything. Each part is wrapped so a game update
 * that renames something only switches that one part off instead of crashing the game.
 */
public final class Game {
	public static final String IRONMAN = "\u2672"; // ♲

	// ---------- where are we ----------
	public static boolean onHypixel(Minecraft mc) {
		try {
			var server = mc.getCurrentServer();
			String ip = server == null ? "" : server.ip.toLowerCase(Locale.ROOT);
			return ip.contains("hypixel.net") || ip.contains("hypixel.io");
		} catch (Throwable t) { return false; }
	}

	/** Sidebar title first, then its lines (formatting removed). Empty when there is no sidebar. */
	public static List<String> sidebar(Minecraft mc) {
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

	public static String strip(String s) {
		String r = s == null ? "" : ChatFormatting.stripFormatting(s);
		return r == null ? "" : r;
	}

	// ---------- chat ----------
	public static final Pattern PROFILE_MSG = Pattern.compile("^You are playing on profile: (\\S+)(.*)$");
	public static final Pattern PROFILE_ID = Pattern.compile("^Profile ID: ([0-9a-fA-F-]{32,36})\\s*$");
	private static final Pattern LEVEL_TOKEN = Pattern.compile("^([IVXLCDM]+|\\d+)$");

	/** "SKILL LEVEL UP Farming XIV➜XV" -> ["farming", 15]; null if the line isn't one. Anchored at the start, so player chat can't fake it. */
	public static Object[] skillLevelUp(String line) {
		String t = line.trim();
		if (!t.startsWith("SKILL LEVEL UP ")) return null;
		String[] w = t.substring(15).replace("\u279C", " ").replace("->", " ").trim().split("\\s+");
		if (w.length < 2) return null;
		String skill = w[0].toLowerCase(Locale.ROOT);
		int lvl = level(w[w.length - 1]);
		return Rules.ALL_SKILLS.contains(skill) && lvl > 0 ? new Object[]{skill, lvl} : null;
	}

	/** "COLLECTION LEVEL UP Raw Chicken V➜VI" -> ["Raw Chicken", 6]; null if the line isn't one. */
	public static Object[] collectionLevelUp(String line) {
		String t = line.trim();
		if (!t.startsWith("COLLECTION LEVEL UP ")) return null;
		String[] w = t.substring(20).replace("\u279C", " ").replace("->", " ").trim().split("\\s+");
		StringBuilder name = new StringBuilder();
		int i = 0;
		for (; i < w.length && !LEVEL_TOKEN.matcher(w[i]).matches(); i++) name.append(i == 0 ? "" : " ").append(w[i]);
		if (i == w.length || name.isEmpty()) return null;
		int lvl = level(w[w.length - 1]);
		return lvl > 0 ? new Object[]{name.toString(), lvl} : null;
	}

	/** Roman numeral or number -> int (0 if neither). */
	public static int level(String s) {
		if (s == null || s.isEmpty()) return 0;
		if (s.chars().allMatch(Character::isDigit)) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; } }
		int total = 0, prev = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) { case 'I' -> 1; case 'V' -> 5; case 'X' -> 10; case 'L' -> 50; case 'C' -> 100; case 'D' -> 500; case 'M' -> 1000; default -> -1; };
			if (v < 0) return 0;
			total += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return total;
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

	/** "Farming XXV" in the Skills menu -> ["farming", 25]. */
	public static Object[] skillItem(String name) {
		Matcher m = Pattern.compile("^([A-Za-z]+) ([IVXLCDM]+|\\d+)$").matcher(name);
		if (!m.matches()) return null;
		String skill = m.group(1).toLowerCase(Locale.ROOT);
		int lvl = level(m.group(2));
		return Rules.ALL_SKILLS.contains(skill) && lvl > 0 ? new Object[]{skill, lvl} : null;
	}

	/** "Wheat IX" in a "... Collections" menu -> ["Wheat", 9]. */
	public static Object[] collectionItem(String name) {
		Matcher m = Pattern.compile("^(.+?) ([IVXLCDM]+)$").matcher(name);
		if (!m.matches()) return null;
		int lvl = level(m.group(2));
		return lvl > 0 ? new Object[]{m.group(1), lvl} : null;
	}
}
