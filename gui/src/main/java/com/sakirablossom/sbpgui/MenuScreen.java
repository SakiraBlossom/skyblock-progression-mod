package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Every chest-like SkyBlock menu in our look. Three layouts: a neat grid, a list of cards, and the crafting table. */
public final class MenuScreen extends SbScreen<ChestMenu> {
	private enum Layout { GRID, CARDS, CRAFTING }
	private static final Pattern CARDS = Pattern.compile("(?:Your )?Skills|(?:\\w+ )?Collections?|Slayer");
	private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30}, QUICK = {16, 25, 34};
	private static final int RESULT = 23, CARD_H = 23;

	private record Card(Slot slot, Box box) {}

	private final String name;
	private final int size;
	private final Layout layout;
	private final List<Card> cards = new ArrayList<>();
	private final List<Slot> row = new ArrayList<>();
	private Box box = new Box(0, 0, 0, 0);
	private static final int MENU_Y = BAG_Y + BAG_H + 9;
	private int cardsShown = -1, step = 24;
	/** Moves the menu down a little when the theme's art needs room above it. */
	private int drop(int menuHeight) { return Math.clamp(height - 6 - MENU_Y - menuHeight, 0, Skin.now().reach()); }

	static MenuScreen of(ContainerScreen old, Inventory inv) { return new MenuScreen(old.getMenu(), inv, old.getTitle()); }

	private MenuScreen(ChestMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		name = title.getString().replaceAll("\u00A7.", "").trim();
		size = menu.getRowCount() * 9;
		layout = name.equals("Craft Item") && size == 54 ? Layout.CRAFTING : CARDS.matcher(name).matches() && size == 54 ? Layout.CARDS : Layout.GRID;
	}

	/** The bars on the right may be covered by a wide menu; then they stay behind it. */
	boolean covers(int x, int y) { return layout == Layout.CARDS && box.x() + box.w() > x && box.y() < y; }
	/** Your bag stays where it always is, except in the card menus, which don't need it. */
	boolean showsBag() { return layout != Layout.CARDS; }

	@Override
	void build() {
		search = null;
		switch (layout) {
			case GRID -> {
				buildBag();
				buildQuick();
				step = height >= 330 ? 24 : 22;
			}
			case CARDS -> { cardsShown = -1; place(); }
			case CRAFTING -> {
				buildBag();
				buildQuick();
				int d = drop(94);
				box = new Box(34 + Math.min(d, 10), MENU_Y + 1 + d, 190, 94);
				boxes.add(box);
				addRenderableWidget(new SkinButton(8, MENU_Y - 3, 22, Skin.Icon.CRAFTING, "Close crafting", this::onClose).asSlot());
			}
		}
		place();
	}

	/** Puts every slot where it belongs. Runs all the time, because Hypixel fills menus piece by piece. */
	private void place() {
		switch (layout) {
			case GRID -> placeGrid();
			case CARDS -> placeCards();
			case CRAFTING -> {
				placeBag();
				row.clear();
				for (Slot s : menu.slots) {
					if (s.index >= size) continue;
					int g = find(GRID, s.index), q = find(QUICK, s.index);
					if (g >= 0) put(s, box.x() + 11 + g % 3 * 24 + 3, box.y() + 14 + g / 3 * 24 + 3);
					else if (s.index == RESULT) put(s, box.x() + 117, box.y() + 14 + 12 + 3);
					else if (q >= 0) put(s, box.x() + 159, box.y() + 14 + q * 24 + 3);
					else if (s.getItem().isEmpty() || Items.filler(s.getItem()) || row.size() >= 3) away(s);
					else { put(s, box.x() + 95 + row.size() * 20, box.y() + 14 + 52); row.add(s); }
				}
			}
		}
	}

	@Override protected boolean smallBars() { return layout != Layout.CARDS; }

	private static int find(int[] a, int v) { for (int i = 0; i < a.length; i++) if (a[i] == v) return i; return -1; }

	/** Like a chest in Terraria: right under the bag, in the same columns. Rows with only background glass shrink to a small gap. */
	private void placeGrid() {
		placeBag();
		int rows = size / 9, d = drop(used() * step + 25), y = MENU_Y + 15 + d, top = y;
		boolean gap = false, any = false;
		for (int r = 0; r < rows; r++) {
			boolean empty = true;
			for (int c = 0; c < 9; c++) if (!Items.filler(menu.getSlot(r * 9 + c).getItem())) empty = false;
			if (empty) { gap = any; for (int c = 0; c < 9; c++) away(menu.getSlot(r * 9 + c)); continue; }
			if (gap) y += 5;
			gap = false; any = true;
			for (int c = 0; c < 9; c++) {
				Slot s = menu.getSlot(r * 9 + c);
				if (Items.filler(s.getItem())) away(s); else put(s, HudView.LEFT + c * 24 + 3, y + 3);
			}
			y += step;
		}
		if (!any) y = top + 22;
		box = new Box(1, MENU_Y + d, 228, y - MENU_Y - d + (step == 24 ? 5 : 7));
		if (boxes.size() > 3) boxes.removeLast();
		boxes.add(box);
	}

	/** Rows that have more than background glass in them. */
	private int used() { int n = 0; for (int r = 0; r < size / 9; r++) for (int c = 0; c < 9; c++) if (!Items.filler(menu.getSlot(r * 9 + c).getItem())) { n++; break; } return n; }

	private void placeCards() {
		List<Slot> shown = new ArrayList<>();
		row.clear();
		for (Slot s : menu.slots) {
			ItemStack st = s.getItem();
			if (s.index >= size || st.isEmpty() || st.getItem().toString().contains("stained_glass_pane") && Items.name(st).isEmpty()) { away(s); continue; }
			int c = s.index % 9, r = s.index / 9;
			if (r >= 1 && r <= 4 && c >= 1 && c <= 7) shown.add(s); else row.add(s);
		}
		int per = shown.size() <= 10 ? 2 : shown.size() <= 21 || width < 600 ? 3 : 4, cw = Math.min(136, (width - 40) / per), lines = Math.max(1, (shown.size() + per - 1) / per);
		int w = per * cw + 22, h = 16 + lines * CARD_H + 34;
		if (cardsShown != shown.size() || box.w() != w) {
			cardsShown = shown.size();
			boxes.clear();
			box = new Box((width - w) / 2, Math.max(8, (height - h) / 2), w, h);
			boxes.add(box);
			if (search == null) searchBox(0, 0, 90);
		}
		search.setX(box.x() + 11 + 4); search.setY(box.y() + h - 24);
		cards.clear();
		for (int i = 0; i < shown.size(); i++) {
			Box b = new Box(box.x() + 11 + i % per * cw, box.y() + 16 + i / per * CARD_H, cw - 3, CARD_H - 2);
			cards.add(new Card(shown.get(i), b));
			put(shown.get(i), b.x() + 3, b.y() + 3);
		}
		int x = box.x() + w - 11 - row.size() * 20;
		for (Slot s : row) { put(s, x + 2, box.y() + h - 26); x += 20; }
	}

	/** The whole card counts as its slot, so you can click and point anywhere on it. */
	@Override
	protected boolean isHovering(int x, int y, int w, int h, double mx, double my) {
		if (layout == Layout.CARDS && w == 16 && h == 16) for (Card c : cards) if (c.slot().x == x && c.slot().y == y) return c.box().has(mx, my);
		return super.isHovering(x, y, w, h, mx, my);
	}

	@Override
	protected void containerTick() { super.containerTick(); Side.readMenu(name, menu); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		place();
		Skin k = Skin.now();
		if (showsBag()) { drawBag(g); drawQuick(g); }
		else g.fillGradient(0, 0, width, height, 0x60100C16, 0x90100C16);
		if (layout == Layout.GRID) panel(g, box); else k.plainPanel(g, box.x(), box.y(), box.w(), box.h());
		if (showsBag()) g.enableScissor(0, MENU_Y - 5, width, height);         // never over the bag
		k.grow(g, box.x(), box.y(), box.w(), box.h());
		if (showsBag()) g.disableScissor();
		switch (layout) {
			case GRID -> {
				for (int i = 0; i < size; i++) { Slot s = menu.getSlot(i); if (s.x != AWAY) k.bigSlot(g, s.x - 3, s.y - 3, false); }
			}
			case CARDS -> {
				for (Card c : cards) card(g, c, c.box().has(mx, my));
				for (Slot s : row) k.slot(g, s.x - 1, s.y - 1);
				searchBack(g);
			}
			case CRAFTING -> {
				for (int i = 0; i < 9; i++) k.bigSlot(g, box.x() + 11 + i % 3 * 24, box.y() + 14 + i / 3 * 24, false);
				k.arrow(g, box.x() + 87, box.y() + 14 + 16);
				k.bigSlot(g, box.x() + 114, box.y() + 14 + 12, true);
				for (int i = 0; i < 3; i++) k.bigSlot(g, box.x() + 156, box.y() + 14 + i * 24, false);
				for (Slot s : row) k.slot(g, s.x - 1, s.y - 1);
			}
		}
		ribbon(g, box, layout == Layout.CRAFTING ? "Crafting" : name);
	}

	/** Icon, name and a progress bar with its percentage. */
	private void card(GuiGraphicsExtractor g, Card c, boolean hot) {
		Skin k = Skin.now();
		Box b = c.box();
		k.button(g, b.x(), b.y(), b.w(), b.h(), hot);
		ItemStack st = c.slot().getItem();
		float p = Items.part(st);
		int x = b.x() + 23, w = b.w() - 29;
		g.text(font, cut(Items.name(st), w), x, p >= 0 ? b.y() + 3 : b.y() + 7, k.text, k.dark);
		if (p < 0) return;
		String pct = p >= 1 ? "100%" : Math.round(p * 1000) / 10f + "%";
		int pw = font.width("99.9%") + 3;
		g.fill(x, b.y() + 13, x + w - pw, b.y() + 18, 0xFF1C1622);
		int f = Math.round((w - pw - 2) * p);
		if (f > 0) { g.fill(x + 1, b.y() + 14, x + 1 + f, b.y() + 17, p >= 1 ? 0xFFFFD15C : 0xFF7CCB4A); g.fill(x + 1, b.y() + 14, x + 1 + f, b.y() + 15, p >= 1 ? 0xFFFFECB0 : 0xFFB4EB85); }
		g.text(font, pct, x + w - font.width(pct), b.y() + 12, k.soft, k.dark);
	}

	@Override
	protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
		super.extractTooltip(g, mx, my);
		
	}
}
