package com.sakirablossom.sbpgui;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The recipe book: every SkyBlock item on the left page, and on the right page everything about one of them: each way to get it, how much of what it
 * takes you have, and what it is good for. Every item on the page is a link to its own page. It opens over the menu you are in and brings you back to it.
 */
public final class RecipeBook extends Screen {
	private static final int CELL = 18, L = 19;
	private record Hit(int x, int y, int w, int h, Runnable click) { boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; } }

	private final Screen back;
	private Recipes.Item item;
	private final Deque<Recipes.Item> before = new ArrayDeque<>();
	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, int[]> testNames = new HashMap<>();
	private final ItemTip tip = new ItemTip();
	private EditBox find;
	private int mid, right, top, bottom, lw, sideScroll = 0, sideMax = 0, listMax = 0;
	private static int listScroll = 0;
	private static String shownFor = "";
	private ItemStack over = ItemStack.EMPTY;
	private String word;

	private RecipeBook(Screen back, Recipes.Item item) { super(Component.literal("Recipe book")); this.back = back; this.item = item; }

	/** Opens the book at an item (or at its first page), over whatever is open now. */
	static void open(Recipes.Item i) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !mc.player.containerMenu.getCarried().isEmpty()) return;      // never with an item on the mouse: it would be dropped
		Recipes.ready();
		if (mc.gui.screen() instanceof RecipeBook b) { b.show(i); return; }
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1f));
		mc.gui.setScreen(new RecipeBook(mc.gui.screen(), i));
	}
	/** The page of an item by its SkyBlock name; the list may still be on its way when it is the first time. */
	static void openId(String id) {
		Recipes.Item i = Recipes.get(id);
		if (i == null && Recipes.ready()) { say("The recipe book doesn't know this item."); return; }
		open(i);
		if (i == null && Minecraft.getInstance().gui.screen() instanceof RecipeBook b) b.wanted = id;
	}
	private static void say(String t) { var me = Minecraft.getInstance().player; if (me != null) me.sendSystemMessage(Component.literal(t)); }
	private String wanted = "";
	static void tap() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2f)); }

	private void show(Recipes.Item i) {
		if (i == null || i == item) return;
		if (item != null) { before.push(item); while (before.size() > 40) before.removeLast(); }
		item = i; sideScroll = 0;
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.4f));
	}
	private void back() { if (before.isEmpty()) return; item = before.pop(); sideScroll = 0; minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f)); }

	@Override public void onClose() { minecraft.gui.setScreen(back); }
	@Override public boolean isPauseScreen() { return false; }

	@Override
	protected void init() {
		top = 25; bottom = height - 11;
		int all = width - 36;
		mid = 9 + (int) Math.round(all * .46);
		right = 9 + all;
		lw = mid - 14 - L;
		find = new EditBox(font, L + 5, top + 14, lw - 12, 10, Component.literal("Search"));
		find.setBordered(false);
		find.setHint(Component.literal(Recipes.ready() ? "Search " + String.format(java.util.Locale.ROOT, "%,d", Recipes.size()) + " items..." : "Search...").withColor(0xA79FB0));
		find.setValue(Recipes.query);
		find.setResponder(s -> Recipes.query = s);
		addRenderableWidget(find);
	}

	private void init2() { find.setHint(Component.literal("Search " + String.format(java.util.Locale.ROOT, "%,d", Recipes.size()) + " items...").withColor(0xA79FB0)); }

	// ---------- drawing ----------

	private void ink(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(font, s, x, y, c, false); }
	private String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "..."; }
	private void small(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(Skin.fine(), Skin.fine()); g.text(font, s, 0, 0, c, false); g.pose().popMatrix(); }
	private int fine(String s) { return Math.round(font.width(s) * Skin.fine()); }
	private static void icon(GuiGraphicsExtractor g, Skin.Icon i, int x, int y) {
		if (Skin.mini(g, i, x + 1, y + 1)) return;
		g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(11 / 16f, 11 / 16f); Skin.icon(g, i, 0, 0); g.pose().popMatrix();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fillGradient(0, 0, width, height, 0xB0100C16, 0xD0100C16);
		hits.clear(); testNames.clear(); over = ItemStack.EMPTY; word = null;
		if (!wanted.isEmpty() && Recipes.ready()) { item = Recipes.get(wanted); wanted = ""; init2(); }
		Skin k = Skin.now();
		int w = Math.min(96, (mid - 28) / 2);
		tab(g, k, 20, w, "All items", Skin.Icon.RECIPES, !Recipes.onlyCan, mx, my, () -> Recipes.onlyCan = false);
		tab(g, k, 22 + w, w, "Can craft", Skin.Icon.CRAFTING, Recipes.onlyCan, mx, my, () -> Recipes.onlyCan = true);
		if (item != null) tab(g, k, mid + 12, Math.min(150, right - mid - 22), item.plain, null, true, mx, my, () -> { });
		k.openBook(g, 2, 20, width - 22, height - 24, mid);
		left(g, k, mx, my);
		if (item != null) side(g, k, mx, my); else { String t = Recipes.ready() ? "Pick an item on the left page." : "Opening the book..."; ink(g, t, mid + (right - mid - font.width(t)) / 2, height / 2 - 4, Skin.INK_SOFT); }
		int y = top + 14;
		if (!before.isEmpty()) y = flag(g, k, y, 1, Skin.Icon.SWAP, "Back to " + before.peek().plain, mx, my, this::back);
		flag(g, k, bottom - 34, 0, Skin.Icon.CLOSE, back == null ? "Close the book" : "Back to your menu", mx, my, this::onClose);
	}
	/** The description of the item under the mouse, above everything else. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		super.extractRenderState(g, mx, my, a);
		tip.clear();
		if (!over.isEmpty()) { tip.show(over, getTooltipFromItem(minecraft, over), mx, my); g.nextStratum(); tip.draw(g, font); }
		else if (word != null) g.setTooltipForNextFrame(font, font.split(Component.literal(word), 180), mx, my);
	}

	private void tab(GuiGraphicsExtractor g, Skin k, int x, int w, String t, Skin.Icon i, boolean on, int mx, int my, Runnable click) {
		boolean hot = !on && mx >= x && mx < x + w && my >= 3 && my < 20;
		k.tab(g, x, hot ? 2 : 3, w, on);
		int tx = x + 8;
		if (i != null) { icon(g, i, x + 5, on ? 6 : 7); tx = x + 18; }
		String s = cut(t, x + w - 6 - tx);
		g.text(font, s, tx + (x + w - 5 - tx - font.width(s)) / 2, on || hot ? 9 : 10, on ? 0xFFFFFFFF : 0xFFE6D2C4, true);
		hits.add(new Hit(x, 2, w, 18, click)); testNames.put(t, new int[]{x + w / 2, 11});
	}
	private int flag(GuiGraphicsExtractor g, Skin k, int y, int color, Skin.Icon i, String name, int mx, int my, Runnable click) {
		int x = right - 1;
		boolean hot = mx >= x && my >= y && my < y + 17;
		k.flag(g, x + (hot ? 1 : 0), y, color);
		icon(g, i, x + (hot ? 7 : 6), y + 3);
		hits.add(new Hit(x, y, 27, 17, click)); testNames.put(name, new int[]{x + 10, y + 8});
		if (hot) word = name;
		return y + 24;
	}

	private void left(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		g.fill(L, top + 10, L + lw, top + 26, find.isFocused() ? k.inkAccent() : 0xFF8A6248);
		g.fill(L + 1, top + 11, L + lw - 1, top + 25, 0xFF2A1C22);
		Recipes.Group[] all = Recipes.Group.values();
		int step = Math.min(24, (lw - CELL) / (all.length - 1)), y = top + 31;
		for (int i = 0; i < all.length; i++) {
			Recipes.Group one = all[i];
			int x = L + i * step;
			k.slot(g, x, y);
			Recipes.Item pic = Recipes.get(one.icon);
			if (pic != null) g.item(pic.stack(), x + 1, y + 1);
			if (one == Recipes.group) g.outline(x - 1, y - 1, CELL + 2, CELL + 2, k.inkAccent());
			if (mx >= x && mx < x + CELL && my >= y && my < y + CELL) word = one.label;
			hits.add(new Hit(x, y, CELL, CELL, () -> Recipes.group = one)); testNames.put(one.name(), new int[]{x + 9, y + 9});
		}
		List<Recipes.Item> list = Recipes.list();
		String now = Recipes.query + Recipes.group + Recipes.onlyCan;
		if (!now.equals(shownFor)) { shownFor = now; listScroll = 0; }
		String n = String.format(java.util.Locale.ROOT, "%,d", list.size()) + (Recipes.onlyCan ? " you can craft now" : " items") + (Recipes.group == Recipes.Group.ALL ? "" : ": " + Recipes.group.label);
		small(g, cut(n, lw * 4 / 3), L, y + CELL + 4, Skin.INK_SOFT);
		int gy = y + CELL + 14, cols = Math.max(1, (lw - 5) / CELL), rows = Math.max(1, (bottom - 10 - gy) / CELL), lines = (list.size() + cols - 1) / cols;
		listMax = Math.max(0, lines - rows);
		listScroll = Math.clamp(listScroll, 0, listMax);
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
			int i = (r + listScroll) * cols + c, x = L + c * CELL, yy = gy + r * CELL;
			if (i >= list.size()) continue;
			Recipes.Item one = list.get(i);
			g.fill(x, yy, x + CELL, yy + CELL, 0xFF2A1C22); // no paper between the places
			RecipeWindow.cell(g, one, x, yy, Recipes.can(one), false);
			if (mx >= x && mx < x + CELL && my >= yy && my < yy + CELL) over = one.stack();
			hits.add(new Hit(x, yy, CELL, CELL, () -> show(one))); testNames.put("item " + one.id, new int[]{x + 9, yy + 9});
		}
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) { int i = (r + listScroll) * cols + c; if (i < list.size() && list.get(i) == item) g.outline(L + c * CELL - 1, gy + r * CELL - 1, CELL + 2, CELL + 2, 0xFFD02A2A); }
		if (listMax > 0) bar(g, L + lw - 2, gy, gy + rows * CELL, listScroll, listMax, Math.max(12, rows * CELL * rows / lines));
		if (list.isEmpty() && Recipes.ready()) ink(g, Recipes.onlyCan ? "Nothing you can craft right now." : "Nothing found.", L + 2, gy + 4, Skin.INK_SOFT);
	}
	private static void bar(GuiGraphicsExtractor g, int x, int y0, int y1, int at, int max, int b) { g.fill(x, y0, x + 2, y1, 0x40000000); int y = y0 + (y1 - y0 - b) * at / Math.max(1, max); g.fill(x, y, x + 2, y + b, 0xFFB03A2A); }

	// ---------- the page of one item ----------

	private int px, pw, start, end;

	private void side(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		px = mid + 16; pw = right - 18 - px; start = top + 8; end = bottom - 36;
		g.enableScissor(px - 4, start, px + pw + 6, end);
		int y = start + 4 - sideScroll, low = page(g, k, y, mx, my);
		g.disableScissor();
		sideMax = Math.max(0, low - y - (end - start) + 6);
		if (sideScroll > sideMax) sideScroll = sideMax;
		if (sideMax > 0) bar(g, px + pw + 5, start, end, sideScroll, sideMax, Math.max(12, (end - start) * (end - start) / (end - start + sideMax)));
		// what you can do with it
		List<Object[]> doing = new ArrayList<>();
		if (item.craft() != null && back instanceof MenuScreen m && m.crafting()) doing.add(RecipeWindow.chosen == item ? new Object[]{"Off my grid", (Runnable) () -> { RecipeWindow.chosen = null; onClose(); }} : new Object[]{"Show in my grid", (Runnable) () -> { RecipeWindow.chosen = item; onClose(); }});
		if (item.craft() != null) doing.add(new Object[]{"Hypixel's page", (Runnable) () -> Screens.open("viewrecipe " + item.id)});
		if (!item.page.isEmpty()) doing.add(new Object[]{"Wiki link", (Runnable) this::wiki});
		int w = doing.isEmpty() ? 0 : (pw - (doing.size() - 1) * 4) / doing.size();
		for (int i = 0; i < doing.size(); i++) {
			int x = px + i * (w + 4), by = bottom - 32;
			String t = (String) doing.get(i)[0];
			boolean hot = mx >= x && mx < x + w && my >= by && my < by + 20;
			k.button(g, x, by, w, 20, hot);
			String s = font.width(t) <= w - 8 ? t : t.startsWith("Show") ? "My grid" : t.startsWith("Off") ? "Off grid" : t.startsWith("Hypixel") ? "Hypixel" : "Wiki";
			g.text(font, s, x + (w - font.width(s)) / 2, by + 6, k.text, k.dark);
			hits.add(new Hit(x, by, w, 20, (Runnable) doing.get(i)[1])); testNames.put(t, new int[]{x + w / 2, by + 10});
			if (hot) word = i == doing.size() - 1 && t.equals("Wiki link") ? "Puts a link to its wiki page in your chat" : t.startsWith("Hypixel") ? "Opens Hypixel's own page for this recipe, with Supercraft" : t.startsWith("Show") ? "Back to the crafting menu, with this recipe in the grid" : t.startsWith("Off") ? "Takes the pale recipe out of your crafting grid" : null;
		}
	}
	/** The mod never opens your browser by itself: the link stands in your chat, and a click on it asks first. */
	private void wiki() {
		if (minecraft.player == null) return;
		String url = "https://hypixelskyblock.minecraft.wiki/w/" + item.page;
		minecraft.player.sendSystemMessage(Component.literal("Wiki: ").append(Component.literal(item.plain + " (click)").withStyle(s -> s.withColor(0x5BC8FF).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(URI.create(url))))));
		word = null;
		onClose();
	}

	private int head(GuiGraphicsExtractor g, Skin k, String t, int y) {
		if (y + 14 > start && y < end) { ink(g, t, px, y + 6, k.inkAccent()); int x = px + font.width(t) + 4; g.fill(x, y + 10, px + pw, y + 11, 0xFFCFAE7C); }
		return y + 18;
	}
	private boolean seen(int y, int h) { return y + h > start && y < end; }

	/** A small slot with an item that leads to its page. */
	private void slot(GuiGraphicsExtractor g, Skin k, String id, double n, int x, int y, int mx, int my) {
		if (!seen(y, CELL)) return;
		k.slot(g, x, y);
		if (id == null) return;
		if (id.equals("SKYBLOCK_COIN")) { Skin.icon(g, Skin.Icon.COIN, x + 1, y + 1); return; }
		Recipes.Item i = Recipes.get(id);
		if (i == null) { ink(g, "?", x + 6, y + 5, 0xFFE8DCE4); return; }
		g.item(i.stack(), x + 1, y + 1);
		if (n > 1) { String t = n < 1000 ? Recipes.brief(n) : Vault.brief((long) n); g.nextStratum(); g.text(font, t, x + 18 - font.width(t), y + 10, 0xFFFFFFFF, true); }
		link(i, x, y, CELL, CELL, mx, my);
	}
	private void link(Recipes.Item i, int x, int y, int w, int h, int mx, int my) {
		int y0 = Math.max(y, start), y1 = Math.min(y + h, end);
		if (y1 <= y0) return;
		if (mx >= x && mx < x + w && my >= y0 && my < y1) over = i.stack();
		hits.add(new Hit(x, y0, w, y1 - y0, () -> show(i))); testNames.putIfAbsent("part " + i.id, new int[]{x + 9, (y0 + y1) / 2});
	}
	/** Everything it takes, a row for each, with how much you have. */
	private int needs(GuiGraphicsExtractor g, Skin k, Map<String, Double> needs, int x, int y, int w, int mx, int my) {
		for (var e : needs.entrySet()) {
			if (seen(y, 19)) {
				Recipes.Item i = Recipes.get(e.getKey());
				boolean coins = e.getKey().equals("SKYBLOCK_COIN");
				slot(g, k, e.getKey(), 1, x, y, mx, my);
				String have;
				int c;
				if (coins) { have = Recipes.brief(e.getValue()); c = Skin.INK; }
				else { long n = Recipes.have().getOrDefault(e.getKey(), 0L); have = Recipes.brief(n) + " of " + Recipes.brief(e.getValue()); c = n >= e.getValue() ? 0xFF2E7D32 : 0xFFB03A2A; }
				String name = coins ? "Coins" : i == null ? e.getKey().toLowerCase(java.util.Locale.ROOT).replace('_', ' ') : i.called();
				ink(g, cut(name, w - 26 - font.width(have) - 6), x + 23, y + 5, Skin.INK);
				ink(g, have, x + w - font.width(have), y + 5, c);
				if (i != null) link(i, x + CELL, y, w - CELL, CELL, mx, my);
			}
			y += 19;
		}
		return y;
	}

	private int page(GuiGraphicsExtractor g, Skin k, int y, int mx, int my) {
		// the item, its name in its own color, what it is and what you need first
		int cx = px + pw / 2;
		k.seal(g, cx - 32, y);
		if (seen(y, 24)) { g.item(item.stack(), cx - 8, y + 4); if (mx >= cx - 12 && mx < cx + 12 && my >= Math.max(y, start) && my < Math.min(y + 24, end)) over = item.stack(); }
		y += 27;
		Rarity r = Items.rarity(item.stack());
		for (FormattedCharSequence line : font.split(Component.literal(item.plain), pw)) { g.text(font, line, cx - font.width(line) / 2, y, r == null ? Skin.INK : Skin.onPaper(r.color), false); y += 11; }
		String kind = item.kind();
		if (r != null && !kind.isEmpty()) { String t = title(kind); small(g, t, cx - fine(t) / 2, y, Skin.INK_SOFT); y += 9; }
		if (!item.need.isEmpty()) for (FormattedCharSequence line : font.split(Component.literal("You need first: " + item.need), pw)) { g.text(font, line, cx - font.width(line) / 2, y + 2, k.inkAccent(), false); y += 11; }
		y += 4;
		char last = 0;
		int same = 0;
		for (int n = 0; n < item.ways.size(); n++) {
			Recipes.Way w = item.ways.get(n);
			if (w.kind != last) { y = head(g, k, switch (w.kind) { case 'c' -> "Craft it"; case 'f' -> "Make it in the Forge"; case 't' -> "Trade for it"; case 'k' -> "Upgrade it at Kat"; case 's' -> "Buy it from"; case 'b' -> "Put two together in an Anvil"; case 'd' -> "Dropped by"; default -> "Where it comes from"; }, y); same = 0; }
			else if (w.kind != 'd' && w.kind != 'w') y += 5;
			last = w.kind; same++;
			switch (w.kind) {
				case 'c' -> {
					if (same > 1 && seen(y, 10)) small(g, "Or like this:", px, y, Skin.INK_SOFT);
					if (same > 1) y += 10;
					int gx = px + 2, side = gx + 3 * 19 + 26;
					for (int i = 0; i < 9; i++) slot(g, k, w.in[i] == null ? null : w.in[i].id(), w.in[i] == null ? 0 : w.in[i].n(), gx + i % 3 * 19, y + i / 3 * 19, mx, my);
					if (seen(y + 24, 10)) { int ax = gx + 3 * 19 + 4, ay = y + 28; g.fill(ax, ay - 1, ax + 12, ay + 2, k.inkAccent()); for (int i = 0; i < 5; i++) g.fill(ax + 12 + i, ay - 4 + i, ax + 13 + i, ay + 5 - i, k.inkAccent()); }
					slot(g, k, item.id, w.count, side, y + 19, mx, my);
					// beside the grid when there is room, under it when not
					if (pw - (side + 28 - px) >= 118) y = Math.max(needs(g, k, w.needs(), side + 28, y, px + pw - side - 28, mx, my), y + 3 * 19 + 2); else y = needs(g, k, w.needs(), px, y + 3 * 19 + 5, pw, mx, my);
				}
				case 'f', 't', 'b' -> {
					y = needs(g, k, w.needs(), px, y, pw, mx, my);
					String t = (w.count > 1 ? "Gives " + w.count + ". " : "") + (w.seconds > 0 ? "Takes " + Recipes.time(w.seconds) + "." : "");
					if (!t.isEmpty()) { if (seen(y, 10)) small(g, t, px, y + 1, Skin.INK_SOFT); y += 11; }
				}
				case 'k' -> {
					Map<String, Double> all = w.needs();
					if (w.coins > 0) all.put("SKYBLOCK_COIN", (double) w.coins);
					y = needs(g, k, all, px, y, pw, mx, my);
					if (w.seconds > 0) { if (seen(y, 10)) small(g, "Kat needs " + Recipes.time(w.seconds) + ".", px, y + 1, Skin.INK_SOFT); y += 11; }
				}
				case 's' -> {
					Recipes.Place at = Recipes.people.get(w.who);
					if (seen(y, 21)) {
						ink(g, cut(w.who + (w.count > 1 ? " (" + w.count + " at once)" : ""), pw - 60), px, y + 1, Skin.INK);
						if (at != null) small(g, (at.island().isEmpty() ? "" : at.island() + ", ") + (int) at.x() + ", " + (int) at.y() + ", " + (int) at.z(), px, y + 12, Skin.INK_SOFT);
						if (at != null && LEAD != null) {
							String t = "Lead me"; int tw = font.width(t) + 10, bx = px + pw - tw;
							boolean hot = mx >= bx && mx < bx + tw && my >= Math.max(y, start) && my < Math.min(y + 14, end);
							k.strip(g, bx, y, tw, 14, hot ? 1 : 0); ink(g, t, bx + 5, y + 3, k.inkAccent());
							int y0 = Math.max(y, start), y1 = Math.min(y + 14, end);
							if (y1 > y0) { testNames.putIfAbsent("Lead me", new int[]{bx + tw / 2, (y0 + y1) / 2}); hits.add(new Hit(bx, y0, tw, y1 - y0, () -> { LEAD.accept(new Object[]{w.who, at.island(), at.x(), at.y(), at.z()}); minecraft.player.closeContainer(); })); }
						}
					}
					y = needs(g, k, w.needs(), px, y + 21, pw, mx, my);
				}
				case 'd' -> {
					if (same == 15) { long more = item.ways.stream().filter(v -> v.kind == 'd').count() - 14; if (seen(y, 11)) small(g, "and " + more + " more", px, y + 2, Skin.INK_SOFT); y += 11; }
					if (same >= 15) break;
					if (seen(y, 12)) {
						Recipes.Place at = Recipes.mobs.get(w.who);
						String where = at == null ? "" : (at.level() > 0 ? "level " + at.level() : "") + (at.level() > 0 && !at.island().isEmpty() ? ", " : "") + at.island();
						int end = px + pw - font.width(w.words) - 6;
						String who = cut(w.who, end - px);
						ink(g, who, px, y + 1, Skin.INK); ink(g, w.words, px + pw - font.width(w.words), y + 1, Skin.INK);
						int sx = px + font.width(who) + 6;
						if (!where.isEmpty() && sx + 30 < end) small(g, cut(where, (end - sx) * 4 / 3), sx, y + 2, Skin.INK_SOFT);
					}
					y += 12;
				}
				default -> { for (FormattedCharSequence line : font.split(Component.literal(w.words), pw - 8)) { if (seen(y, 11)) { g.fill(px, y + 4, px + 3, y + 7, Skin.INK_SOFT); g.text(font, line, px + 7, y + 1, Skin.INK, false); } y += 11; } }
			}
		}
		if (item.ways.isEmpty()) {
			y = head(g, k, "How to get it", y);
			for (FormattedCharSequence line : font.split(Component.literal("The book knows no way to get this one yet." + (item.page.isEmpty() ? "" : " Its wiki page tells more: use the button below.")), pw)) { g.text(font, line, px, y + 1, Skin.INK, false); y += 11; }
		}
		List<Recipes.Item> uses = Recipes.uses(item.id);
		if (!uses.isEmpty()) {
			y = head(g, k, "Good for (" + uses.size() + ")", y + 4);
			int cols = Math.max(1, pw / 19), most = Math.min(uses.size(), cols * 8);
			for (int i = 0; i < most; i++) slot(g, k, uses.get(i).id, 1, px + i % cols * 19, y + i / cols * 19, mx, my);
			y += (most + cols - 1) / cols * 19 + 2;
			if (most < uses.size()) { if (seen(y, 10)) small(g, "and " + (uses.size() - most) + " more", px, y, Skin.INK_SOFT); y += 10; }
		}
		if (seen(y + 6, 10)) small(g, "Items and recipes: NotEnoughUpdates community (MIT)", px, y + 6, 0xFFB08A60);
		return y + 16;
	}
	private static String title(String s) { StringBuilder b = new StringBuilder(); for (String w : s.toLowerCase(java.util.Locale.ROOT).split(" ")) if (w.length() > 1) b.append(b.isEmpty() ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : " " + w); return b.toString(); }

	/** The chart mod can lead you to a person with its trail of petals; null when it is not there. */
	private static final Consumer<Object[]> LEAD = lead();
	@SuppressWarnings("unchecked")
	private static Consumer<Object[]> lead() {
		try { var l = FabricLoader.getInstance().getEntrypoints("skyblock-progression:lead", Consumer.class); return l.isEmpty() ? null : (Consumer<Object[]>) l.getFirst(); } catch (RuntimeException e) { return null; }
	}

	// ---------- mouse and keys ----------

	/** The back button at the side of the mouse. Minecraft counts the buttons from 0 up to 26.2, and from 1 since 26.3 (left, middle, right). */
	public static final int SIDE = InputConstants.MOUSE_BUTTON_LEFT == 0 ? 3 : 4;

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (find.isFocused() && !find.isMouseOver(e.x(), e.y())) { find.setFocused(false); setFocused(null); }
		if (super.mouseClicked(e, doubled)) return true;
		if (e.button() == SIDE) { back(); return true; }
		for (Hit h : hits.reversed()) if (h.has(e.x(), e.y())) { tap(); h.click().run(); return true; }
		return false;
	}
	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (tip.canScroll()) { tip.scroll(dy); return true; }
		if (mx < mid) listScroll = Math.clamp(listScroll - (int) Math.signum(dy) * 2, 0, listMax); else sideScroll = Math.clamp(sideScroll - (int) (dy * 24), 0, sideMax);
		return true;
	}
	@Override
	public boolean keyPressed(KeyEvent e) {
		if (find.isFocused() && e.key() != InputConstants.KEY_ESCAPE) { find.keyPressed(e); return true; }
		if (e.key() == InputConstants.KEY_BACKSPACE) { back(); return true; }
		if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
		return super.keyPressed(e);
	}

	// ---------- for the tests ----------

	public static void testOpen(String id) { open(id == null ? null : Recipes.get(id)); }
	public int[] testSpot(String name) { return testNames.get(name); }
	public String testItem() { return item == null ? "none" : item.id; }
	public void testScroll(int to) { sideScroll = to; }
}
