package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Key H or /sbpgui: theme, bars and inventory, with a live preview. "New look: Off" brings the normal Minecraft look back. */
public final class SettingsScreen extends Screen {
	private static final int W = 236, H = 288;
	private Bars.Look shown = GuiMod.look();
	private int left, top;

	public SettingsScreen() { super(Component.literal("GUI settings")); }

	@Override
	protected void init() {
		Config c = GuiMod.config();
		left = width / 2 - W / 2; top = Math.max(10, height / 2 - H / 2);
		int x = left + 12, w = W - 24, half = w / 2 - 2, r = x + half + 4, y = top + 90;
		button(x, y, half, () -> "New look: " + (c.enabled ? "On" : "Off"), () -> c.enabled = !c.enabled);
		button(r, y, half, () -> "Themes...", () -> minecraft.gui.setScreen(new ThemeScreen(this)));
		button(x, y + 22, half, () -> "Bars: " + c.style.label, () -> c.style = c.style.next(), "Framed: one long bar each. Hearts: ten hearts and ten drops in sockets.");
		button(r, y + 22, half, () -> "Length: " + c.length.label, () -> c.length = c.length.next());
		button(x, y + 44, half, () -> "Numbers: " + (c.numbers ? "Shown" : "Hover"), () -> c.numbers = !c.numbers, "Shown: the numbers are always on the bars. Hover: only when you point at them.");
		button(r, y + 44, half, () -> "Character: " + (c.character ? "Shown" : "Hidden"), () -> c.character = !c.character, "Shows your character next to your armor in the inventory.");
		button(x, y + 66, 34, () -> "-5%", () -> c.fadeStart = Math.max(10, c.fadeStart - 5), "Below this much health, your heart and its bar start to crack.");
		button(x + w - 34, y + 66, 34, () -> "+5%", () -> c.fadeStart = Math.min(90, c.fadeStart + 5), "Below this much health, your heart and its bar start to crack.");
		button(x, y + 88, half, () -> "Designs: " + (c.keepBestLook ? "Best" : "Current"), () -> { c.keepBestLook = !c.keepBestLook; shown = GuiMod.look(); },
			"More max health and mana give you new heart and drop designs. Best: you keep the best one you ever unlocked. Current: it changes back when you wear weaker gear.");
		button(r, y + 88, half, () -> "Sidebar: " + (c.sidebar ? "Shown" : "Hidden"), () -> c.sidebar = !c.sidebar, "Hypixel's own list at the right edge. It also shows the date, slayer quests, events and dungeon info.");
		button(x, y + 110, half, () -> "Pickup list: " + (c.pickups ? "On" : "Off"), () -> c.pickups = !c.pickups, "The small list of items you just got or lost.");
		button(r, y + 110, half, () -> "Preview: " + shown.label, () -> shown = Bars.Look.values()[(shown.ordinal() + 1) % Bars.Look.values().length], "Shows the next design at the top of this page. It changes nothing in the game.");
		button(x, y + 132, half, () -> "Dungeon team: " + (c.dungeonInfo ? "On" : "Off"), () -> c.dungeonInfo = !c.dungeonInfo, "In a dungeon run: who is alive or dead, the time, secrets, crypts, deaths and puzzles, under your bars. It is what Hypixel's sidebar and player list say.");
		button(r, y + 132, half, () -> "Dungeon map: " + (c.dungeonMap ? "On" : "Off"), () -> c.dungeonMap = !c.dungeonMap, "Shows the map Hypixel gives you in every run (the one in your last hotbar slot) under your bars. Nothing is added to it.");
		button(x, y + 154, half, () -> "Quest: " + c.quest.label, () -> c.quest = c.quest.next(), "How your tracked quest shows while you play. Box: with your place and coins. Bar: one long bar. Off: only Hypixel's own bar.");
		button(r, y + 154, half, () -> "Done", this::onClose);
	}

	/** The preview shows the health and mana looks of the same rank together. */
	private Bars.ManaLook manaShown() { return Bars.ManaLook.values()[shown.ordinal()]; }

	private void button(int x, int y, int w, Supplier<String> label, Runnable click, String help) {
		SkinButton b = new SkinButton(x, y, w, 20, label, click);
		b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(help)));
		addRenderableWidget(b);
	}
	private void button(int x, int y, int w, Supplier<String> label, Runnable click) { addRenderableWidget(new SkinButton(x, y, w, 20, label, click)); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Config c = GuiMod.config();
		Skin k = Skin.now();
		k.panel(g, left, top, W, H - 14);
		k.plate(g, width / 2 - 60, top - 5, 120);
		int mid = width / 2;
		g.text(font, title, mid - font.width(title) / 2, top - 1, k.ribbonText(), false);
		// The preview slowly loses and regains health, so the fade is easy to see.
		float part = .52f + .48f * (float) Math.cos(System.currentTimeMillis() / 1500.0);
		int seg = Bars.fit(c.length, W - 20), bx = mid - Bars.width(seg) / 2;
		boolean hearts = c.style.hearts();
		if (hearts) Bars.hearts(g, mid - 92, top + 16, shown, part, manaShown(), .85f);
		else Bars.both(g, bx - 2, top + 16, seg, shown, part, c.fadeStart, manaShown(), .9f);
		center(g, shown.label + " and " + manaShown().label + " at " + Math.round(part * 100) + "% health", mid, top + 70, k.soft, k.dark);
		center(g, hearts ? "Cracks: bars only" : "Cracks start at " + c.fadeStart + "%", mid, top + 162, k.text, k.dark);
	}

	private void center(GuiGraphicsExtractor g, String t, int x, int y, int color, boolean shadow) { g.text(font, t, x - font.width(t) / 2, y, color, shadow); }

	@Override public void onClose() { GuiMod.config().save(); super.onClose(); }
	@Override public boolean isPauseScreen() { return false; }
}
