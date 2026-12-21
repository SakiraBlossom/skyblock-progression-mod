package com.sakirablossom.sbpgui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** The new HUD: hotbar at the top left, bars at the top right. Everything is drawn from what the game already shows. */
public final class HudView {
	static final int LEFT = 8, SLOTS_Y = 6;
	private static final int SLOT = 22, GAP = 2, NAME_Y = SLOTS_Y + SLOT + 4;
	private static final int BARS_HEIGHT = 5 + 2 * Bars.HEIGHT;
	private static final long NAME_SHOWN = 2200, NAME_FADES = 700;

	static final int HOTBAR_END = LEFT + 9 * SLOT + 8 * GAP + 4;

	private static String lastKey = "";
	private static long nameSince = 0;

	private HudView() {}

	static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?>) ScreenEvents.afterForeground(screen).register((sc, g, mouseX, mouseY, t) -> overMenu(g, mouseX, mouseY));
		});
		HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, old -> (g, t) -> { if (GuiMod.active()) draw(g); else old.extractRenderState(g, t); });
		for (Identifier id : new Identifier[]{VanillaHudElements.HEALTH_BAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.HELD_ITEM_TOOLTIP,
			VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL}) hide(id);
		try { hide(Identifier.withDefaultNamespace("info_bar_foreground")); } catch (RuntimeException e) { /* only exists since 26.3 */ }
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, old -> (g, t) -> { if (!GuiMod.active() || !bagOpen()) old.extractRenderState(g, t); });
		// The hotbar left the bottom, so what sat on top of it moves down.
		shift(VanillaHudElements.AIR_BAR, 10);
		shift(VanillaHudElements.OVERLAY_MESSAGE, 50);
		// Potion effects sit where the bars are now.
		shift(VanillaHudElements.MOB_EFFECTS, BARS_HEIGHT, 22);
	}

	private static void hide(Identifier id) {
		HudElementRegistry.replaceElement(id, old -> (g, t) -> { if (!GuiMod.active()) old.extractRenderState(g, t); });
	}

	private static void shift(Identifier id, int down) { shift(id, down, 0); }
	/** left: extra step to the side while the drops stand in a column at the edge. */
	private static void shift(Identifier id, int down, int left) {
		HudElementRegistry.replaceElement(id, old -> (g, t) -> {
			g.pose().pushMatrix();
			if (GuiMod.active()) g.pose().translate(GuiMod.config().style == Bars.Style.HEARTS ? -left : 0, down);
			old.extractRenderState(g, t);
			g.pose().popMatrix();
		});
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Inventory inv = mc.player.getInventory();
		int selected = inv.getSelectedSlot();
		if (mc.gui.screen() instanceof SbScreen<?>) { XpStar.draw(g, 1, g.guiHeight() - XpStar.SIZE - 2, mc.player.experienceProgress, mc.player.experienceLevel); if (!(mc.gui.screen() instanceof BagScreen)) bars(g, mc, -1, -1); return; }

		for (int i = 0; i < 9; i++) {
			int x = LEFT + i * (SLOT + GAP);
			ItemStack st = inv.getItem(i);
			// Like in Terraria, the slot in your hand is a bit bigger and the others step back.
			g.pose().pushMatrix();
			float big = grow[i] += ((i == selected ? 1 : 0) - grow[i]) * .3f;
			g.pose().translate(x + 11, SLOTS_Y + 11);
			g.pose().scale(.94f + .16f * big, .94f + .16f * big);
			g.pose().translate(-x - 11, -SLOTS_Y - 11);
			Skin.now().bigSlot(g, x, SLOTS_Y, i == selected);
			number(g, i, x, SLOTS_Y);
			if (!st.isEmpty()) {
				Items.glow(g, st, x + 3, SLOTS_Y + 3);
				g.item(st, x + 3, SLOTS_Y + 3);
				g.itemDecorations(mc.font, st, x + 3, SLOTS_Y + 3);
			}
			g.pose().popMatrix();
		}
		name(g, mc, inv.getItem(selected), selected);
		Pickups.draw(g, mc);
		bars(g, mc, -1, -1);
		// Bottom left, just under the chat.
		XpStar.draw(g, 1, g.guiHeight() - XpStar.SIZE - 2, mc.player.experienceProgress, mc.player.experienceLevel);
	}

	private static final float[] grow = new float[9];

	/** Small key number in the corner of a hotbar slot. */
	static void number(GuiGraphicsExtractor g, int i, int x, int y) {
		Skin k = Skin.now();
		g.pose().pushMatrix();
		g.pose().translate(x + 3.5f, y + 3);
		g.pose().scale(.5f, .5f);
		g.text(Minecraft.getInstance().font, Integer.toString(i + 1), 0, 0, k.dark ? 0xC0FFFFFF : 0xC04A2B33, false);
		g.pose().popMatrix();
	}

	/** Name of the item in your hand: shows when it changes, then fades away. */
	private static void name(GuiGraphicsExtractor g, Minecraft mc, ItemStack st, int selected) {
		String key = st.isEmpty() ? "" : selected + "|" + st.getHoverName().getString();
		long now = System.currentTimeMillis();
		if (!key.equals(lastKey)) { lastKey = key; nameSince = now; }
		long age = now - nameSince;
		if (key.isEmpty() || age >= NAME_SHOWN + NAME_FADES) return;
		int alpha = age <= NAME_SHOWN ? 255 : (int) (255 * (NAME_SHOWN + NAME_FADES - age) / NAME_FADES);
		if (alpha < 8) return;
		g.text(mc.font, st.getStyledHoverName(), LEFT + 1, NAME_Y, alpha << 24 | 0xFFFFFF, true);
	}

	/** With the inventory or another menu open, the bars are drawn on top of it, so you can point at them. */
	private static void overMenu(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		drawBars(g, mc, mouseX, mouseY);
		if (mc.gui.screen() instanceof SbScreen<?> s) s.drawTip(g);      // last, so nothing covers it
	}

	private static void drawBars(GuiGraphicsExtractor g, Minecraft mc, int mouseX, int mouseY) {
		if (GuiMod.active() && mc.player != null && !(mc.gui.screen() instanceof MenuScreen m && m.covers(g.guiWidth() - 6 - Bars.width(segments(g)), 56))) bars(g, mc, mouseX, mouseY);
	}

	private static void bars(GuiGraphicsExtractor g, Minecraft mc, int mouseX, int mouseY) {
		Stats s = GuiMod.STATS;
		Config c = GuiMod.config();
		int seg = segments(g);
		hpShown = glide(hpShown, s.healthPart(mc)); mpShown = glide(mpShown, s.manaPart());
		String hp = label(s.healthNow(mc), s.maxHealth), mp = label(s.mana, s.maxMana);
		if (c.style == Bars.Style.HEARTS) {
			// Terraria's classic places: the number on top, two rows of hearts below, the mana in a column at the edge
			int step = Bars.step(seg), col = g.guiWidth() - 20, x = col - 5 - 10 * step;
			boolean health = s.knowsHealth() && (c.numbers || in(x, 0, 10 * step, 44, mouseX, mouseY)), mana = s.knowsMana() && (c.numbers || in(col - 2, 0, 22, 146, mouseX, mouseY));
			Bars.hearts(g, x, 14, step, GuiMod.look(), hpShown);
			Bars.drops(g, col, 4, 14, true, GuiMod.manaLook(), mpShown);
			if (health) outlined(g, mc, "Life: " + hp, x + 5 * step - mc.font.width("Life: " + hp) / 2, 4);
			if (mana) outlined(g, mc, "Mana: " + mp, col - 6 - mc.font.width("Mana: " + mp), 47);
			return;
		}
		int x = g.guiWidth() - Bars.width(seg) - 6, y = 3;
		boolean health = s.knowsHealth() && (c.numbers || in(x, y, Bars.width(seg), Bars.HEIGHT, mouseX, mouseY));
		Bars.health(g, x, y, seg, GuiMod.look(), hpShown, c.fadeStart, health ? mc.font.width(hp) : 0);
		if (health) outlined(g, mc, hp, x + Bars.middle(seg) - mc.font.width(hp) / 2, y + 9);
		y += Bars.HEIGHT;
		boolean mana = s.knowsMana() && (c.numbers || in(x, y, Bars.width(seg), Bars.HEIGHT, mouseX, mouseY));
		Bars.mana(g, x, y, seg, GuiMod.manaLook(), mpShown, mana ? mc.font.width(mp) : 0);
		if (mana) outlined(g, mc, mp, x + Bars.middle(seg) - mc.font.width(mp) / 2, y + 9);
	}

	static boolean bagOpen() {
		var s = Minecraft.getInstance().gui.screen();
		return s instanceof BagScreen || s instanceof MenuScreen m && m.showsBag();
	}

	/** With the bag open there is less room next to it. */
	private static int segments(GuiGraphicsExtractor g) {
		return Bars.fit(GuiMod.config().length, g.guiWidth() - (bagOpen() ? SbScreen.BAG_W + 2 : LEFT + 9 * SLOT + 8 * GAP) - 14);
	}

	private static boolean in(int x, int y, int w, int h, int mouseX, int mouseY) { return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h; }

	private static String label(int now, int max) { return String.format(Locale.ROOT, "%,d / %,d", now, max); }

	private static float hpShown = 1, mpShown = 1;
	private static long glided = 0, frame = 0;
	/** Moves a bar softly to its new value instead of jumping. */
	private static float glide(float from, float to) {
		long now = System.nanoTime();
		if (now - glided > 4_000_000L) { frame = Math.min(now - glided, 100_000_000L); glided = now; }      // the two bars share one frame
		float next = from + (to - from) * (1 - (float) Math.exp(-frame / 110_000_000.0));
		return Math.abs(next - to) < .0008f ? to : next;
	}

	private static void outlined(GuiGraphicsExtractor g, Minecraft mc, String t, int x, int y) {
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(mc.font, t, x + dx, y + dy, 0xFF10282D, false);
		g.text(mc.font, t, x, y, 0xFFFFFFFF, false);
	}
}
