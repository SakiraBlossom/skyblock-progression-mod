package com.sakirablossom.sbpgui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Base of all our item screens. The slots stay the game's own slots, only their place and look change,
 * so clicking, dragging, shift-clicking and number keys keep working exactly like before.
 */
abstract class SbScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	record Box(int x, int y, int w, int h) { boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; } }
	static final int AWAY = -5000;

	/** Bag panel measurements, shared by the inventory and the crafting menu. */
	static final int BAG_W = 276, BAG_Y = 30, BAG_H = 72;

	/** Everything that belongs to us; a click outside of it throws the held item, like in the normal game. */
	protected final List<Box> boxes = new ArrayList<>();
	private final Map<Slot, int[]> original = new HashMap<>();
	protected EditBox search;
	private String query = "";

	SbScreen(T menu, Inventory inv, Component title) { super(menu, inv, title); }

	@Override
	protected void init() {
		super.init();
		leftPos = 0; topPos = 0;                       // our slots use screen positions
		boxes.clear();
		build();
	}

	abstract void build();

	protected void put(Slot s, int x, int y) {
		original.computeIfAbsent(s, k -> new int[]{k.x, k.y});
		if (s.x != x || s.y != y) Screens.place(s, x, y);
	}
	protected void away(Slot s) { put(s, AWAY, AWAY); }

	@Override
	public void removed() {
		original.forEach((s, p) -> Screens.place(s, p[0], p[1]));
		original.clear();
		super.removed();
	}

	protected void searchBox(int x, int y, int w) {
		search = new EditBox(font, x + 4, y + 3, w - 8, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setTextColor(0xFFFFFFFF);
		search.setHint(Component.literal("Search...").withColor(0xA79FB0));
		search.setValue(query);
		search.setResponder(s -> query = s.toLowerCase(Locale.ROOT).trim());
		addRenderableWidget(search);
	}

	protected void searchBack(GuiGraphicsExtractor g) {
		if (search == null) return;
		int x = search.getX() - 4, y = search.getY() - 3, w = search.getWidth() + 8;
		g.fill(x, y, x + w, y + 14, search.isFocused() ? Skin.now().accent : 0xFF000000 | Bars.mix(Skin.now().soft, 0, .45f));
		g.fill(x + 1, y + 1, x + w - 1, y + 13, 0xFF1C1622);
	}

	/** Typing in the search box must not close the menu when the text has an "e" in it. */
	@Override
	public boolean keyPressed(KeyEvent e) {
		if (search != null && search.isFocused() && e.key() != InputConstants.KEY_ESCAPE) { search.keyPressed(e); return true; }
		return super.keyPressed(e);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (search != null && search.isFocused() && !search.isMouseOver(e.x(), e.y())) { search.setFocused(false); setFocused(null); }
		return super.mouseClicked(e, doubled);
	}

	@Override
	protected boolean hasClickedOutside(double mx, double my, int left, int top) {
		for (Box b : boxes) if (b.has(mx, my)) return false;
		for (var c : children()) if (c.isMouseOver(mx, my)) return false;
		return true;
	}

	/** Letting go of the mouse over one of our buttons must not send anything to the server. */
	@Override
	protected void slotClicked(Slot s, int id, int button, ContainerInput input) {
		if (s == null && id == -1) return;
		super.slotClicked(s, id, button, input);
	}

	@Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) { }

	@Override
	protected void extractSlot(GuiGraphicsExtractor g, Slot s, int mouseX, int mouseY) {
		if (s.x == AWAY) return;
		ItemStack st = s.getItem();
		Items.glow(g, st, s.x, s.y);
		super.extractSlot(g, s, mouseX, mouseY);
		if (smallBars()) Items.progress(g, st, s.x, s.y);
		if (!query.isEmpty()) {
			if (matches(st)) g.outline(s.x - 1, s.y - 1, 18, 18, 0xFFFFE96B);
			else g.fill(s.x, s.y, s.x + 16, s.y + 16, 0xB0141018);
		}
	}

	private final ItemTip tip = new ItemTip();

	/** Our own description box instead of the normal one. Drawn later, above everything else. */
	@Override
	protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
		tip.clear();
		if (hoveredSlot != null && hoveredSlot.hasItem() && menu.getCarried().isEmpty()) itemTip(hoveredSlot.getItem(), mx, my);
	}

	protected void itemTip(ItemStack st, int mx, int my) { tip.show(st, getTooltipFromContainerItem(st), mx, my); }
	void drawTip(GuiGraphicsExtractor g) { tip.draw(g, font); }

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (tip.canScroll()) { tip.scroll(dy); return true; }
		return super.mouseScrolled(mx, my, dx, dy);
	}

	protected boolean smallBars() { return true; }

	protected boolean matches(ItemStack st) {
		if (st.isEmpty()) return false;
		if (Items.name(st).toLowerCase(Locale.ROOT).contains(query)) return true;
		for (String l : Items.lore(st)) if (l.toLowerCase(Locale.ROOT).contains(query)) return true;
		return false;
	}

	protected boolean over(int x, int y, int w, int h, double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }

	protected void panel(GuiGraphicsExtractor g, Box b) { Skin.now().soft(g, b.x(), b.y(), b.w(), b.h()); }

	/** Title on a ribbon that sits on the top edge of a panel. */
	protected void ribbon(GuiGraphicsExtractor g, Box b, String t) {
		int w = Math.min(b.w() - 24, Math.max(70, font.width(t) + 30));
		String s = font.width(t) > w - 24 ? font.plainSubstrByWidth(t, w - 30) + "..." : t;
		int x = b.x() + (b.w() - w) / 2, y = b.y() - 6;
		Skin.now().plate(g, x, y, w);
		int tx = b.x() + (b.w() - font.width(s)) / 2;
		int c = Skin.now().ribbonText();
		if (c == 0xFFFFFFFF) g.text(font, s, tx + 1, y + 5, 0x90000000, false);
		g.text(font, s, tx, y + 4, c, false);
	}

	// ---------- the bag at the top left: hotbar, 27 slots, bag buttons and coins ----------

	private static final Object[][] BAGS = {{Skin.Icon.STORAGE, "Storage", "storage"}, {Skin.Icon.ACCESSORY, "Accessory Bag", "accessories"}, {Skin.Icon.SACKS, "Sacks", "sacks"},
		{Skin.Icon.QUIVER, "Quiver", "quiver"}, {Skin.Icon.POTION, "Potion Bag", "potionbag"}, {Skin.Icon.FISHING, "Fishing Bag", "fishingbag"}};
	protected final Box bag = new Box(4, BAG_Y, BAG_W, BAG_H + 2);

	protected void buildBag() {
		boxes.add(new Box(0, 0, HudView.HOTBAR_END, BAG_Y));
		boxes.add(bag);
		for (int i = 0; i < BAGS.length; i++) {
			Object[] b = BAGS[i];
			addRenderableWidget(new SkinButton(230 + i % 2 * 24, HudView.SLOTS_Y + i / 2 * 24, 22, (Skin.Icon) b[0], (String) b[1], () -> Screens.open((String) b[2])).asSlot());
		}
		searchBox(230, BAG_Y + 48, 46);
	}

	/** Slots 0-8 of the player's inventory are the hotbar, 9-35 the bag. */
	protected void placeBag() {
		for (Slot s : menu.slots) {
			if (!(s.container instanceof Inventory)) continue;
			int i = s.getContainerSlot();
			if (i < 9) put(s, HudView.LEFT + i * 24 + 3, HudView.SLOTS_Y + 3);
			else if (i < 36) put(s, HudView.LEFT + (i - 9) % 9 * 24 + 3, BAG_Y + (i - 9) / 9 * 24 + 3);
		}
	}

	protected void drawBag(GuiGraphicsExtractor g) {
		Skin k = Skin.now();
		int sel = minecraft.player.getInventory().getSelectedSlot();
		for (int i = 0; i < 9; i++) { k.bigSlot(g, HudView.LEFT + i * 24, HudView.SLOTS_Y, i == sel); HudView.number(g, i, HudView.LEFT + i * 24, HudView.SLOTS_Y); }
		for (int i = 0; i < 27; i++) k.bigSlot(g, HudView.LEFT + i % 9 * 24, BAG_Y + i / 9 * 24, false);
		searchBack(g);
	}

	/** Purse and bank, in the row of the crafting button. */
	protected void drawMoney(GuiGraphicsExtractor g, int y) {
		String purse = Side.purse.isEmpty() ? "-" : Side.purse, bank = Side.bank.isEmpty() ? "-" : Side.bank;
		int x = 38;
		Skin.icon(g, Skin.Icon.COIN, x, y);
		outlined(g, purse, x + 19, y + 4);
		bankX = Math.max(x + 74, x + 19 + font.width(purse) + 10);
		Skin.icon(g, Skin.Icon.BANK, bankX, y);
		outlined(g, bank, bankX + 19, y + 4);
	}
	private int bankX = 112;

	protected void outlined(GuiGraphicsExtractor g, String t, int x, int y) {
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(font, t, x + dx, y + dy, 0xFF1C1622, false);
		g.text(font, t, x, y, 0xFFFFFFFF, false);
	}

	protected void moneyTips(GuiGraphicsExtractor g, int y, int mx, int my) {
		if (over(36, y, bankX - 40, 16, mx, my)) g.setTooltipForNextFrame(font, Component.literal("Purse"), mx, my);
		else if (over(bankX, y, 60, 16, mx, my)) g.setTooltipForNextFrame(font, Component.literal(Side.bank.isEmpty() ? "Bank: open your bank once to see it here" : "Bank (when you last opened it)"), mx, my);
	}

	// ---------- quick buttons at the bottom right ----------

	private static final Object[][] QUICK = {{Skin.Icon.QUESTS, "Quest book", ""}, {Skin.Icon.COLLECTIONS, "Collections", "collection"}, {Skin.Icon.SKILLS, "Skills", "skills"},
		{Skin.Icon.RECIPES, "Recipe book", "recipebook"}, {Skin.Icon.PETS, "Pets", "pets"}, {Skin.Icon.WARDROBE, "Wardrobe", "wardrobe"}, {Skin.Icon.TRAVEL, "Fast travel", "warp"},
		{Skin.Icon.CALENDAR, "Calendar and events", "calendar"}, {Skin.Icon.TRADES, "Trades", "trades"}, {Skin.Icon.MENU, "SkyBlock menu", "sbmenu"}};
	protected Box quick = new Box(0, 0, 0, 0);

	/** Your place, and below it the step you follow in the quest book. Without the quest book: Hypixel's own objective. */
	private static String goal() { return QuestBook.here() || Side.goal.isEmpty() ? QuestBook.next() : Side.goal; }
	/** One line, or two when it is long and there is room. */
	private java.util.List<String> goalLines() {
		int w = 122 - 26;
		String t = goal();
		if (font.width(t) <= w || height < 300) return java.util.List.of(cut(t, w));
		String first = font.plainSubstrByWidth(t, w);
		int space = first.lastIndexOf(' ');
		if (space > 0 && t.charAt(Math.min(first.length(), t.length() - 1)) != ' ') first = first.substring(0, space);
		return java.util.List.of(first, cut(t.substring(first.length()).trim(), w));
	}
	private int infoHeight = 31;

	protected void buildQuick() {
		infoHeight = 21 + goalLines().size() * 10;
		int h = 49 + infoHeight;
		quick = new Box(width - 128, height - 6 - h, 122, h);
		boxes.add(quick);
		for (int i = 0; i < QUICK.length; i++) {
			Object[] q = QUICK[i];
			String cmd = (String) q[2];
			addRenderableWidget(new SkinButton(quick.x() + 2 + i % 5 * 24, quick.y() + i / 5 * 24, 22, (Skin.Icon) q[0], (String) q[1],
				() -> { if (cmd.isEmpty()) QuestBook.open(); else Screens.open(cmd); }).asSlot());
		}
	}

	protected void drawQuick(GuiGraphicsExtractor g) {
		Skin k = Skin.now();
		int x = quick.x(), y = quick.y() + 49;
		k.soft(g, x, y, quick.w(), infoHeight);
		g.text(font, cut(Side.area.isEmpty() ? "SkyBlock" : Side.area, quick.w() - 14), x + 7, y + 6, k.text, k.dark);
		Skin.flower(g, x + 7, y + 17);
		var lines = goalLines();
		for (int i = 0; i < lines.size(); i++) if (22 + i * 10 < infoHeight) g.text(font, lines.get(i), x + 20, y + 17 + i * 10, k.accent, k.dark);
	}

	protected String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "..."; }
}
