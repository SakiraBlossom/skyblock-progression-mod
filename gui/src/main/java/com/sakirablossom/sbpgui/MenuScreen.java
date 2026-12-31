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

/** Every chest-like SkyBlock menu in our look. A neat grid, a list of cards, the crafting table, and your gear with live slots. */
public final class MenuScreen extends SbScreen<ChestMenu> {
	private enum Layout { GRID, CARDS, CRAFTING, GEAR, STORE }
	private static final Pattern CARDS = Pattern.compile("(?:Your )?Skills|(?:\\w+ )?Collections?|Slayer");
	private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30}, QUICK = {16, 25, 34};
	private static final int RESULT = 23, CARD_H = 23;

	/** Places in Hypixel's equipment menu: necklace to gloves, helmet to boots, and the pet. */
	private static final int PET = 47;
	private int[] equip = {10, 19, 28, 37};
	/** Opened from the slots in your inventory: everything stays where it is, only the slots become real. */
	private final boolean quiet;
	boolean quiet() { return quiet; }

	private record Card(Slot slot, Box box) {}

	private final String name;
	private final int size;
	private final Layout layout;
	private final List<Card> cards = new ArrayList<>();
	private final List<Slot> row = new ArrayList<>();
	private Box box = new Box(0, 0, 0, 0);
	private static final int MENU_Y = BAG_Y + BAG_H + 9;
	private int cardsShown = -1, step = 24, base = 3;
	/** The one window for all pages of the storage or all sacks, when this menu is one of them. */
	private final StoreView store;
	/** The recipe window beside the crafting grid; null when there is no room for it, or in any other menu. */
	private RecipeWindow recipes;
	/** Notes for the experiments, when this menu is one and you switched them on. */
	private final Experiments notes;
	/** Moves the menu down a little when the theme's art needs room above it. */
	private int drop(int menuHeight) { return Math.clamp(height - 6 - MENU_Y - menuHeight, 0, Skin.now().above()); }

	static MenuScreen of(ContainerScreen old, Inventory inv) { return new MenuScreen(old.getMenu(), inv, old.getTitle()); }

	private MenuScreen(ChestMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		name = title.getString().replaceAll("\u00A7.", "").trim();
		size = menu.getRowCount() * 9;
		layout = name.equals("Craft Item") && size == 54 ? Layout.CRAFTING : CARDS.matcher(name).matches() && size == 54 ? Layout.CARDS : Gear.page(name) && size >= 45 ? Layout.GEAR
			: GuiMod.config().storeWindow && Vault.kind(name, size) != null ? Layout.STORE : Layout.GRID;
		store = layout == Layout.STORE ? new StoreView(this, menu, Vault.kind(name, size), name) : null;
		quiet = layout == Layout.GEAR && Screens.asked();
		notes = layout == Layout.GRID ? Experiments.of(name, menu) : null;
	}

	@Override
	public void removed() { Experiments.close(notes); if (store != null) store.close(); super.removed(); }

	@Override
	protected void extractSlot(GuiGraphicsExtractor g, Slot s, int mouseX, int mouseY) {
		boolean cut = store != null && store.scrolls(s);
		if (cut) store.clip(g);
		super.extractSlot(g, s, mouseX, mouseY);
		if (cut) { store.over(g, font, s); g.disableScissor(); }
		if (notes != null && s.x != AWAY && s.index < size && !(s.container instanceof Inventory)) notes.mark(g, font, s);
	}

	/** The bars on the right may be covered by a wide menu; then they stay behind it. */
	boolean covers(int x, int y) { return (layout == Layout.CARDS || layout == Layout.STORE) && box.x() + box.w() > x && box.y() < y; }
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
				base = boxes.size();
			}
			case GEAR -> {
				buildGear(true);
				buildBag();
				buildQuick();
				if (quiet) addRenderableWidget(new SkinButton(8, BAG_Y + BAG_H + 4, 22, Skin.Icon.CRAFTING, "Crafting", () -> Screens.open("craft")).asSlot());
				step = height >= 330 ? 24 : 22;
				base = boxes.size();
			}
			case CARDS -> { cardsShown = -1; place(); }
			case STORE -> { buildBag(); base = boxes.size(); store.look(); }
			case CRAFTING -> {
				buildBag();
				buildQuick();
				int d = drop(94);
				box = new Box(34 + Math.min(d, Math.max(12, Skin.now().reach())), MENU_Y + 1 + d, 190, 94);
				boxes.add(box);
				addRenderableWidget(new SkinButton(8, MENU_Y - 3, 22, Skin.Icon.CRAFTING, "Close crafting", this::onClose).asSlot());
				addRenderableWidget(new SkinButton(8, MENU_Y + 21, 22, Skin.Icon.RECIPES, "Recipe book: every item and how to get it", () -> RecipeBook.open(RecipeWindow.chosen)).asSlot());
				// to the right of the grid, left of the buttons in the corner
				int reach = Math.max(6, Skin.now().reach()), from = box.x() + box.w() + 2 * reach + 2;
				recipes = GuiMod.config().recipes ? RecipeWindow.in(this, from, box.y(), quick.x() - reach - 6, height - 4 - Skin.now().foot()) : null;
				if (recipes != null) { boxes.add(recipes.box); addRenderableWidget(recipes.build(font)); }
			}
		}
		place();
	}

	/** Puts every slot where it belongs. Runs all the time, because Hypixel fills menus piece by piece. */
	private void place() {
		switch (layout) {
			case GRID -> placeGrid();
			case GEAR -> {
				equip = Gear.slots(menu);
				if (quiet) { placeBag(); for (int i = 0; i < size; i++) away(menu.getSlot(i)); } else placeGrid();
				for (int i = 0; i < 4; i++) {
					put(menu.getSlot(equip[i]), left + 3, gear.y() + i * 24 + 3);
					Slot w = menu.getSlot(equip[i] + 1);
					if (armor(w)) put(w, right + 3, gear.y() + i * 24 + 3);
				}
				if (size > PET) put(menu.getSlot(PET), cols + 3, gear.y() + 3);
			}
			case CARDS -> placeCards();
			case STORE -> {
				placeBag();
				store.place(MENU_Y);
				box = store.box;
				while (boxes.size() > base) boxes.removeLast();
				boxes.add(box);
			}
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

	/** Does the menu have your armor next to the equipment? A free place counts too. */
	private static boolean armor(Slot s) {
		ItemStack st = s.getItem();
		return !st.isEmpty() && !Items.filler(st) && (free(st) || st.has(net.minecraft.core.component.DataComponents.EQUIPPABLE));
	}
	/** Slots that sit in the gear columns instead of the grid. */
	private boolean atGear(Slot s) {
		if (layout != Layout.GEAR || s.index >= size) return false;
		return s.index == PET || find(equip, s.index) >= 0 || find(equip, s.index - 1) >= 0 && armor(s);
	}
	private boolean skip(Slot s) { return Items.filler(s.getItem()) || atGear(s); }
	@Override protected boolean hides(Slot s) { return store != null && store.hides(s) || atGear(s) && free(s.getItem()) || layout == Layout.GEAR && s.index == PET; }

	private static int find(int[] a, int v) { for (int i = 0; i < a.length; i++) if (a[i] == v) return i; return -1; }

	/** Room for the big frame with its corners? Then the menu moves in from the edge of the screen. The tallest menus on a small screen keep the thin frame. */
	private boolean roomy;
	/** Like a chest in Terraria: right under the bag. Rows with only background glass shrink to a small gap. */
	private void placeGrid() {
		placeBag();
		int foot = Skin.now().foot(), tall = used() * step + 33 + foot, from = 1;
		roomy = height - 2 - MENU_Y - tall >= 0;
		if (roomy) from = Skin.now().reach();
		int rows = size / 9, d = roomy ? Math.clamp(height - 2 - MENU_Y - tall, 0, Skin.now().above()) : 0, y = MENU_Y + 15 + d, top = y, first = roomy ? from + 15 : HudView.LEFT;
		boolean gap = false, any = false;
		for (int r = 0; r < rows; r++) {
			boolean empty = true;
			for (int c = 0; c < 9; c++) if (!skip(menu.getSlot(r * 9 + c))) empty = false;
			if (empty) { gap = any; for (int c = 0; c < 9; c++) away(menu.getSlot(r * 9 + c)); continue; }
			if (gap) y += 5;
			gap = false; any = true;
			for (int c = 0; c < 9; c++) {
				Slot s = menu.getSlot(r * 9 + c);
				if (skip(s)) away(s); else put(s, first + c * 24 + 3, y + 3);
			}
			y += step;
		}
		if (!any) y = top + 22;
		box = new Box(from, MENU_Y + d, roomy ? 244 : 228, y - MENU_Y - d + (step == 24 ? 5 : 7) + (roomy ? 8 : 0));
		while (boxes.size() > base) boxes.removeLast();
		boxes.add(box);
	}

	/** Rows that have more than background glass in them. */
	private int used() { int n = 0; for (int r = 0; r < size / 9; r++) for (int c = 0; c < 9; c++) if (!skip(menu.getSlot(r * 9 + c))) { n++; break; } return n; }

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
		if (store != null && !store.view(mx, my)) for (Slot s : menu.slots) if (s.x == x && s.y == y && store.scrolls(s)) return false;      // scrolled out of sight
		if (layout == Layout.CARDS && w == 16 && h == 16) for (Card c : cards) if (c.slot().x == x && c.slot().y == y) return c.box().has(mx, my);
		return super.isHovering(x, y, w, h, mx, my);
	}

	@Override
	protected void containerTick() { super.containerTick(); Side.readMenu(name, menu); if (store != null) store.look(); }

	boolean crafting() { return layout == Layout.CRAFTING; }
	private Slot[] grid() { Slot[] s = new Slot[9]; for (int i = 0; i < 9; i++) s[i] = menu.getSlot(GRID[i]); return s; }

	/** Typing in the recipe search must not close the menu when the text has an "e" in it. */
	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
		if (recipes != null && recipes.find.isFocused() && e.key() != com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) { recipes.find.keyPressed(e); return true; }
		return super.keyPressed(e);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubled) {
		if (recipes != null && recipes.find.isFocused() && !recipes.find.isMouseOver(e.x(), e.y())) { recipes.find.setFocused(false); setFocused(null); }
		if (recipes != null && menu.getCarried().isEmpty() && recipes.click(e.x(), e.y(), e.button())) return true;
		if (store != null && hoveredSlot == null && store.click(e.x(), e.y(), e.button())) return true;
		return super.mouseClicked(e, doubled);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) { return super.mouseScrolled(mx, my, dx, dy) || store != null && store.scroll(mx, my, dy) || recipes != null && recipes.wheel(mx, my, dy); }

	/** For the tests. */
	public static void testScroll() { StoreView.testScroll(); }
	public String testStore() { return store == null ? "no store" : store.state(); }
	/** For the tests: the recipe window. */
	public String testRecipes() { return recipes == null ? "no window" : recipes.state(); }
	public int[] testRecipe(String id) { return recipes == null ? null : id.isEmpty() ? recipes.cross() : recipes.center(id); }
	/** The middle of a page of the storage, or a place on the text of a card (never on its picture). */
	public int[] testCard(String card) {
		if (store != null) return store.center(card);
		for (Card c : cards) if (Items.name(c.slot().getItem()).equals(card)) return new int[]{c.box().x() + c.box().w() - 14, c.box().y() + c.box().h() - 4};
		return null;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		blurBehind(g);
		place();
		Skin k = Skin.now();
		if (showsBag()) { drawBag(g); if (store == null) drawQuick(g); }
		else g.fillGradient(0, 0, width, height, 0x60100C16, 0x90100C16);
		if (quiet) {
			drawMoney(g, BAG_Y + BAG_H + 6);
			gears(g, mx, my);
			String t = "Click a piece to wear it";
			outlined(g, t, width - 8 - font.width(t), gear.y() + 100);
			return;
		}
		if (showsBag()) g.enableScissor(0, MENU_Y - 5, width, height);         // never over the bag
		if ((layout == Layout.GRID || layout == Layout.GEAR) && !roomy) panel(g, box); else k.panel(g, box.x(), box.y(), box.w(), box.h());
		if (showsBag()) g.disableScissor();
		switch (layout) {
			case GEAR -> {
				for (int i = 0; i < size; i++) { Slot s = menu.getSlot(i); if (s.x != AWAY && !atGear(s)) k.bigSlot(g, s.x - 3, s.y - 3, false); }
				gears(g, mx, my);
			}
			case GRID -> {
				for (int i = 0; i < size; i++) { Slot s = menu.getSlot(i); if (s.x != AWAY) k.bigSlot(g, s.x - 3, s.y - 3, false); }
			}
			case STORE -> store.draw(g, font, mx, my);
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
				if (GuiMod.config().recipes) RecipeWindow.ghost(g, font, grid(), menu.getSlot(RESULT));
				if (recipes != null) { recipes.draw(g, font, mx, my); ribbon(g, recipes.box, "Recipes"); }
			}
		}
		ribbon(g, box, layout == Layout.CRAFTING ? "Crafting" : layout == Layout.GEAR ? "Click gear to wear it" : store != null ? store.title() : name);
		if (notes != null) notes.panel(g, font, box.x() + box.w() + 5, box.y() + 2, Math.min(132, width - box.w() - 12));
	}

	private void gears(GuiGraphicsExtractor g, int mx, int my) {
		drawGear(g, true, mx, my);
		for (int i = 0; i < 4; i++) {
			ItemStack st = menu.getSlot(equip[i]).getItem();
			if (st.isEmpty()) remembered(g, i); else if (free(st)) hollow(g, i);
			if (!armor(menu.getSlot(equip[i] + 1))) worn(g, i);
		}
	}

	/** On this page Hypixel takes a normal click on the piece you want to wear, so shift-click does the same. */
	@Override
	protected void slotClicked(Slot s, int id, int button, net.minecraft.world.inventory.ContainerInput input) {
		if (layout == Layout.GEAR && input == net.minecraft.world.inventory.ContainerInput.QUICK_MOVE) { input = net.minecraft.world.inventory.ContainerInput.PICKUP; button = 0; }
		if (notes != null && s != null && s.index < size && !(s.container instanceof Inventory)) notes.clicked(s.index);
		super.slotClicked(s, id, button, input);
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
		if (store != null && hoveredSlot == null && menu.getCarried().isEmpty()) { ItemStack st = store.under(mx, my); if (!st.isEmpty()) itemTip(st, mx, my); }
		if (quiet) moneyTips(g, BAG_Y + BAG_H + 6, mx, my);
		if (layout == Layout.CRAFTING && GuiMod.config().recipes && menu.getCarried().isEmpty()) {
			ItemStack st = hoveredSlot == null ? recipes == null ? ItemStack.EMPTY : recipes.under(mx, my) : hoveredSlot.hasItem() ? ItemStack.EMPTY : RecipeWindow.ghostAt(grid(), find(GRID, hoveredSlot.index));
			if (!st.isEmpty()) itemTip(st, mx, my);
			String word = recipes == null ? null : recipes.word(mx, my);
			if (word != null) g.setTooltipForNextFrame(font, font.split(Component.literal(word), 170), mx, my);
		}
	}
}
