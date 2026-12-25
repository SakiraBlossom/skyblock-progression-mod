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
	private static final int BARS_HEIGHT = 62;
	private static final long NAME_SHOWN = 2200, NAME_FADES = 700;

	static final int HOTBAR_END = LEFT + 9 * SLOT + 8 * GAP + 4;
	/** Under the hotbar and the name of the held item. */
	static final int EFFECTS_Y = NAME_Y + 12;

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
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, old -> (g, t) -> { if (!GuiMod.active() || GuiMod.config().sidebar && !bagOpen()) old.extractRenderState(g, t); });
		// The hotbar left the bottom, so what sat on top of it moves down.
		shift(VanillaHudElements.AIR_BAR, 10);
		shift(VanillaHudElements.OVERLAY_MESSAGE, 50);
		// Potion effects sit just under the hotbar, starting at its left edge.
		HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, old -> (g, t) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!GuiMod.active() || mc.player == null) { old.extractRenderState(g, t); return; }
			int good = 0, bad = 0;
			for (var e : mc.player.getActiveEffects()) if (e.showIcon()) { if (e.getEffect().value().isBeneficial()) good++; else bad++; }
			if (good + bad == 0) return;
			// the game draws both rows from the right edge, so each row is moved on its own: both start at the left edge of the hotbar
			for (int row = 0; row < 2; row++) {
				int n = row == 0 ? good : bad;
				if (n == 0) continue;
				int y = EFFECTS_Y + (good > 0 ? row * 26 : 0);
				g.enableScissor(0, y - 1, LEFT + 25 * n + 1, y + 25);
				g.pose().pushMatrix();
				g.pose().translate(LEFT - (g.guiWidth() - 25 * n), y - 1 - row * 26);
				old.extractRenderState(g, t);
				g.pose().popMatrix();
				g.disableScissor();
			}
		});
	}

	private static void hide(Identifier id) {
		HudElementRegistry.replaceElement(id, old -> (g, t) -> { if (!GuiMod.active()) old.extractRenderState(g, t); });
	}

	private static void shift(Identifier id, int down) {
		HudElementRegistry.replaceElement(id, old -> (g, t) -> {
			g.pose().pushMatrix();
			if (GuiMod.active()) g.pose().translate(0, GuiMod.config().style.hearts() && down == BARS_HEIGHT ? 50 : down);
			old.extractRenderState(g, t);
			g.pose().popMatrix();
		});
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Inventory inv = mc.player.getInventory();
		int selected = inv.getSelectedSlot();
		if (mc.gui.screen() instanceof SbScreen<?>) { XpStar.draw(g, mc.player.experienceProgress, mc.player.experienceLevel); if (!(mc.gui.screen() instanceof BagScreen)) bars(g, mc, -1, -1); return; }

		for (int i = 0; i < 9; i++) {
			int x = LEFT + i * (SLOT + GAP);
			ItemStack st = inv.getItem(i);
			// The slot in your hand lifts up. Nothing is scaled, so every pixel keeps its size.
			g.pose().pushMatrix();
			grow[i] += ((i == selected ? 1 : 0) - grow[i]) * .3f;
			g.pose().translate(0, -Math.round(grow[i]));
			Skin.now().bigSlot(g, x, SLOTS_Y, i == selected);
			number(g, i, x, SLOTS_Y);
			if (!st.isEmpty()) {
				Items.glow(g, st, x + 3, SLOTS_Y + 3);
				g.item(st, x + 3, SLOTS_Y + 3);
				g.itemDecorations(mc.font, st, x + 3, SLOTS_Y + 3);
				if (lockedByQol(st)) padlock(g, x + 3, SLOTS_Y + 12);
			}
			g.pose().popMatrix();
		}
		name(g, mc, inv.getItem(selected), selected);
		Finders.draw(g, mc);
		Pickups.draw(g, mc);
		GoalBox.hud(g);
		Compass.draw(g);
		Dungeon.draw(g);
		bars(g, mc, -1, -1);
		// Bottom left, just under the chat.
		XpStar.draw(g, mc.player.experienceProgress, mc.player.experienceLevel);
	}

	private static final float[] grow = new float[9];

	/**
	 * The item locks of the Skyblock Progression QOL mod, when that mod is there: it shares a check ("is this item locked?") and the
	 * hotbar shows its small padlock, the same one the QOL mod draws in menus.
	 */
	@SuppressWarnings("unchecked")
	private static boolean lockedByQol(ItemStack st) {
		try {
			Object check = net.fabricmc.loader.api.FabricLoader.getInstance().getObjectShare().get("skyblock-progression-qol:locked");
			return check instanceof java.util.function.Predicate<?> p && ((java.util.function.Predicate<ItemStack>) p).test(st);
		} catch (RuntimeException e) { return false; }
	}

	private static void padlock(GuiGraphicsExtractor g, int x, int y) {
		int edge = 0xFF2A1C08, steel = 0xFFE4E0EC, body = 0xFFF2C14E, shade = 0xFFC8922A;
		g.fill(x + 1, y, x + 6, y + 1, edge);
		g.fill(x + 1, y + 1, x + 2, y + 3, edge); g.fill(x + 5, y + 1, x + 6, y + 3, edge);
		g.fill(x + 2, y + 1, x + 5, y + 2, steel);
		g.fill(x + 2, y + 2, x + 3, y + 3, steel); g.fill(x + 4, y + 2, x + 5, y + 3, steel);
		g.fill(x, y + 3, x + 7, y + 7, edge);
		g.fill(x + 1, y + 3, x + 6, y + 6, body);
		g.fill(x + 1, y + 5, x + 6, y + 6, shade);
		g.fill(x + 3, y + 4, x + 4, y + 6, edge);
	}

	/** Small key number in the corner of a hotbar slot. */
	static void number(GuiGraphicsExtractor g, int i, int x, int y) {
		Skin k = Skin.now();
		g.pose().pushMatrix();
		g.pose().translate(x + 3, y + 3);
		int s = (int) Minecraft.getInstance().getWindow().getGuiScale();
		float half = Math.max(1, Math.round(s * .5f)) / (float) s;           // about half size, in whole screen pixels
		g.pose().scale(half, half);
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
		if (GuiMod.active() && mc.player != null && !(mc.gui.screen() instanceof MenuScreen m && m.covers(g.guiWidth() - 6 - Bars.width(segments(g)) - (vat() ? Bars.VAT_MORE : 0), barsBottom(vat()) + 1))) bars(g, mc, mouseX, mouseY);
	}

	private static void bars(GuiGraphicsExtractor g, Minecraft mc, int mouseX, int mouseY) {
		Stats s = GuiMod.STATS;
		Config c = GuiMod.config();
		int seg = segments(g);
		hpShown = glide(hpShown, s.healthPart(mc)); mpShown = glide(mpShown, s.manaPart());
		String hp = label(s.healthNow(mc), s.maxHealth), mp = label(s.mana, s.maxMana);
		if (c.style.hearts()) {
			int x = g.guiWidth() - 187, y = 2;
			Bars.hearts(g, x, y, GuiMod.look(), hpShown, GuiMod.manaLook(), mpShown);
			if (s.knowsHealth() && (c.numbers || in(x, y, 184, 21, mouseX, mouseY))) outlined(g, mc, hp, x - 2 - mc.font.width(hp), y + 7);
			if (s.knowsMana() && (c.numbers || in(x, y + 21, 184, 27, mouseX, mouseY))) outlined(g, mc, mp, x - 2 - mc.font.width(mp), y + 28);
			return;
		}
		if (vat()) {
			// the mana vat dangles under the end of the health bar; its number stands under the bar, next to the glass
			int x = g.guiWidth() - Bars.width(seg) - Bars.VAT_MORE - 11, y = 6, vx = Bars.vatX(x, seg), vy = Bars.vatY(y);
			Bars.withVat(g, x, y, seg, GuiMod.look(), hpShown, c.fadeStart, GuiMod.manaLook(), mpShown);
			if (s.knowsHealth() && (c.numbers || in(x, y, Bars.width(seg), 24, mouseX, mouseY))) outlined(g, mc, hp, x + Bars.middle(seg) - mc.font.width(hp) / 2, y + 9);
			if (s.knowsMana() && (c.numbers || in(vx, vy, ManaVat.W, ManaVat.H, mouseX, mouseY))) outlined(g, mc, mp, vx - 1 - mc.font.width(mp), vy + ManaVat.CY - 4);
			int dp = Bars.defensePieces(seg);                                           // under the health bar, left of the vat
			defense(g, mc, s.defense, x + 12, y + 27, dp, c.numbers || in(x + 5, y + 27, dp * 8 + 14, 12, mouseX, mouseY));
			return;
		}
		int x = g.guiWidth() - Bars.width(seg) - 11, y = 6, small = Bars.small(seg), mx = x + 10 * (seg - small), my = y + 24;
		Bars.both(g, x, y, seg, GuiMod.look(), hpShown, c.fadeStart, GuiMod.manaLook(), mpShown);
		if (s.knowsHealth() && (c.numbers || in(x, y, Bars.width(seg), 24, mouseX, mouseY))) outlined(g, mc, hp, x + Bars.middle(seg) - mc.font.width(hp) / 2, y + 9);
		if (s.knowsMana() && (c.numbers || in(mx, my, Bars.width(small), 26, mouseX, mouseY))) outlined(g, mc, mp, mx + Bars.middle(small) - mc.font.width(mp) / 2, my + 9);
		int dp = Bars.defensePieces(small);                                           // under the mana bar
		defense(g, mc, s.defense, mx + 12, my + 27, dp, c.numbers || in(mx + 5, my + 27, dp * 8 + 14, 12, mouseX, mouseY));
	}

	/** The slim defense bar with its number, when it is switched on and the defense is known. */
	private static void defense(GuiGraphicsExtractor g, Minecraft mc, int defense, int x, int y, int pieces, boolean number) {
		if (!GuiMod.config().defenseBar || defense <= 0) return;
		Bars.defense(g, x, y, pieces, defense);
		if (!number) return;                                                         // without the number the color and the pips tell the defense
		String d = String.format(Locale.ROOT, "%,d", defense);
		outlined(g, mc, d, x + pieces * 4 - mc.font.width(d) / 2, y + 2);
	}

	static boolean bagOpen() {
		var s = Minecraft.getInstance().gui.screen();
		return s instanceof BagScreen || s instanceof MenuScreen m && m.showsBag();
	}

	/** How far down the bars reach. Other mods of ours read it (the QOL mod's list starts under it). */
	private static int toldBottom = -1;
	private static int barsBottom(boolean vat) {
		int bottom = vat ? 6 + Bars.VAT_DOWN + ManaVat.H : 61;
		if (!vat && GuiMod.config().defenseBar && GuiMod.STATS.defense > 0) bottom = 6 + 24 + 27 + Bars.DEFENSE_HIGH + 2;
		if (bottom != toldBottom) net.fabricmc.loader.api.FabricLoader.getInstance().getObjectShare().put("skyblock-progression-gui:bars-bottom", toldBottom = bottom);
		return bottom;
	}

	/** The mana vat takes the place of the mana bar: only with framed bars. */
	static boolean vat() { Config c = GuiMod.config(); return c.manaVat && !c.style.hearts(); }

	/** With the bag open there is less room next to it. */
	private static int segments(GuiGraphicsExtractor g) {
		return Bars.fit(GuiMod.config().length, g.guiWidth() - (bagOpen() ? SbScreen.BAG_W + 2 : LEFT + 9 * SLOT + 8 * GAP) - 19 - (vat() ? Bars.VAT_MORE : 0));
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
