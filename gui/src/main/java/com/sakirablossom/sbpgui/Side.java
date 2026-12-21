package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the sidebar and the menus you opened told us: place, coins, goal, equipment and pet. */
public final class Side {
	private static final Pattern PURSE = Pattern.compile("(?:Purse|Piggy): ?([\\d,.]+)"), BANK = Pattern.compile("(?:Current balance|Balance): ?([\\d,.]+[kKmMbB]?)");
	private static final String AREA_ICONS = "\u23E3\uE067\uE020";
	public static String area = "", purse = "", bank = "", goal = "";
	/** Necklace, cloak, belt, gloves; seen in the equipment menu. */
	public static final ItemStack[] EQUIPMENT = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
	public static ItemStack pet = ItemStack.EMPTY;
	public static boolean sawEquipment = false;

	/** In a dungeon run right now? */
	public static boolean dungeon = false;

	private Side() {}

	static List<String> lines(Minecraft mc) {
		List<String> out = new ArrayList<>();
		if (mc.level == null) return out;
		var sb = mc.level.getScoreboard();
		Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (obj == null) return out;
		record Line(int score, String text) {}
		List<Line> all = new ArrayList<>();
		for (ScoreHolder h : sb.getTrackedPlayers()) {
			var scores = sb.listPlayerScores(h);
			if (!scores.containsKey(obj)) continue;
			PlayerTeam team = sb.getPlayersTeam(h.getScoreboardName());
			String t = team == null ? h.getScoreboardName() : team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString();
			all.add(new Line(scores.getInt(obj), t.replaceAll("\u00A7.", "").trim()));
		}
		all.sort((a, b) -> b.score() - a.score());
		for (Line l : all) if (!l.text().isEmpty()) out.add(l.text());
		return out;
	}

	static void read(Minecraft mc) {
		String newGoal = "";
		List<String> all = lines(mc);
		for (int i = 0; i < all.size(); i++) {
			String s = all.get(i);
			for (char c : AREA_ICONS.toCharArray()) if (s.indexOf(c) >= 0) area = s.replaceAll("[" + AREA_ICONS + "]", "").trim();
			Matcher m = PURSE.matcher(s);
			if (m.find()) purse = m.group(1);
			if (s.startsWith("Objective") && i + 1 < all.size()) newGoal = all.get(i + 1);
		}
		goal = newGoal;
		dungeon = all.stream().anyMatch(l -> l.contains("The Catacombs") || l.startsWith("Cleared: ") || l.startsWith("Dungeon Cleared: "));
	}

	/** Remembers what an open menu shows. Only looks, never clicks. */
	static void readMenu(String title, ChestMenu menu) {
		Pets.menu(title, menu);
		if (title.contains("Equipment") && title.contains("Stats") && menu.getRowCount() >= 5) {
			for (int i = 0; i < 4; i++) EQUIPMENT[i] = real(menu.getSlot(10 + i * 9).getItem());
			if (menu.getRowCount() == 6) Pets.equipped(real(menu.getSlot(47).getItem()));
			sawEquipment = true;
		}
		if (title.contains("Bank")) for (var slot : menu.slots) {
			if (!slot.hasItem()) continue;
			for (String l : Items.lore(slot.getItem())) { Matcher m = BANK.matcher(l); if (m.find()) bank = m.group(1); }
		}
	}

	private static ItemStack real(ItemStack st) { return st.isEmpty() || Items.filler(st) || Items.name(st).startsWith("Empty") ? ItemStack.EMPTY : st.copy(); }
}
