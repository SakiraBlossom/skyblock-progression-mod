package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One window for all pages of the storage, and one for all sacks (SakiraBlossom's pick): every page with its picture and name above what is in
 * it. The page that is open has the game's own slots, so everything works there as always. The others show what they held when you last had them
 * open (Vault); one click on such a page opens it, exactly as if you had clicked it in Hypixel's own menu or typed its command.
 */
final class StoreView {
	private static final int CELL = 18, WIDE = 9 * CELL, HEAD = 19, GAP = 9, SIDE = 13;
	private static final Pattern HAS = Pattern.compile("has (\\d+) slots");
	/** How far each window is scrolled; kept, so a page you open stays where it was. */
	private static final Map<Vault.Kind, Integer> SCROLLED = new EnumMap<>(Vault.Kind.class);
	/** The sack you clicked: its menu may be titled a little differently than the sack itself. */
	private static String asked = "";
	private static long askedAt = 0;

	private static final class Card {
		final Vault.Page page; final String name;
		Slot icon; final List<Slot> more = new ArrayList<>(); List<Slot> live;
		boolean open;
		/** For a remembered page: what to show. */
		List<ItemStack> items = List.of(); List<Long> amounts = List.of();
		int x, y, rows = 1;
		Card(Vault.Page page, String name) { this.page = page; this.name = name; }
		int high() { return HEAD + rows * CELL; }
	}

	private final MenuScreen screen;
	private final ChestMenu menu;
	private final int size;
	final Vault.Kind kind;
	/** The page this menu is, or null: the overview. */
	private final String open;
	private final List<Card> cards = new ArrayList<>();
	private final List<Slot> tools = new ArrayList<>();
	private final Set<Slot> inside = new HashSet<>();
	private int top, high, total, cols = 1, x0;
	private boolean found = false, changed = false;
	SbScreen.Box box = new SbScreen.Box(0, 0, 0, 0);

	StoreView(MenuScreen screen, ChestMenu menu, Vault.Kind kind, String title) {
		this.screen = screen; this.menu = menu; this.kind = kind; size = menu.getRowCount() * 9;
		String key = Vault.key(title);
		if (kind == Vault.Kind.SACKS && key != null && System.currentTimeMillis() - askedAt < 5000 && Vault.pages(kind).stream().noneMatch(p -> p.key.equals(key))) open = asked;
		else open = key;
		askedAt = 0;
		if (open != null) { Vault.Page own = Vault.page(kind, open); if (kind == Vault.Kind.SACKS && own.name.equals(own.key)) own.name = title; }      // a sack you opened without ever seeing it in the Sack of Sacks
	}

	String title() { return kind == Vault.Kind.SACKS ? "Sack of Sacks" : "Storage"; }

	private static String id(ItemStack st) { return st.getItem().toString(); }
	private static boolean pane(ItemStack st) { return id(st).contains("stained_glass_pane"); }

	// ---------- what is in the menu; looked at once per tick, because Hypixel fills menus piece by piece ----------

	void look() {
		cards.clear(); tools.clear();
		if (open == null) { if (kind == Vault.Kind.STORAGE) storage(); else sacks(); } else page();
	}

	/** Hypixel's "Storage": the ender chest pages in the second row, the backpacks in the fourth and fifth. */
	private void storage() {
		Set<String> there = new HashSet<>();
		List<Slot> free = new ArrayList<>();
		boolean filled = false;
		for (int i = 0; i < size; i++) {
			Slot s = menu.getSlot(i);
			ItemStack st = s.getItem();
			boolean ender = i >= 9 && i < 18, pack = i >= 27 && i < 45;
			if (!ender && !pack) { if (!st.isEmpty() && !pane(st)) tools.add(s); continue; }
			if (st.isEmpty() || Items.filler(st)) continue;
			filled = true;
			if (pack && id(st).contains("brown_stained_glass_pane")) { free.add(s); continue; }
			if (pane(st) && (pack || id(st).contains("red_stained_glass_pane"))) continue;             // locked
			String key = ender ? "E" + (i - 8) : "B" + (i - 26);
			there.add(key);
			Vault.Page p = Vault.page(kind, key);
			if (!ItemStack.matches(p.icon, st)) { p.icon = st.copy(); Vault.save(p); }
			Card c = remembered(p);
			c.icon = s;
			if (!p.seen) c.rows = rows(st, ender ? 45 : 9);
			cards.add(c);
		}
		if (filled) Vault.only(kind, there);
		if (!free.isEmpty()) { Card c = new Card(null, "Room for more backpacks"); c.live = free; c.rows = lines(free.size()); cards.add(c); }
	}

	private static int rows(ItemStack st, int normal) {
		for (String l : Items.lore(st)) { Matcher m = HAS.matcher(l); if (m.find()) return lines(Integer.parseInt(m.group(1))); }
		return lines(normal);
	}
	private static int lines(int n) { return Math.max(1, (n + 8) / 9); }

	/** Hypixel's "Sack of Sacks": the sacks from the first slot on, then the free places; the last row has the buttons. */
	private void sacks() {
		Map<String, Card> byKey = new LinkedHashMap<>();
		List<Slot> free = new ArrayList<>();
		boolean filled = false;
		for (int i = 0; i < size; i++) {
			Slot s = menu.getSlot(i);
			ItemStack st = s.getItem();
			if (i >= size - 9) { if (!st.isEmpty() && !Items.filler(st)) { tools.add(s); filled = true; } continue; }
			if (st.isEmpty()) { free.add(s); continue; }
			if (pane(st)) continue;
			String name = Items.name(st);
			if (!name.matches("(?i).*\\bsacks?\\b.*")) { tools.add(s); continue; }
			String key = Vault.sack(name);
			Card c = byKey.get(key);
			if (c != null) { c.more.add(s); continue; }                                                 // a second sack of the same kind: more room, same things in it
			Vault.Page p = Vault.page(kind, key);
			if (!ItemStack.matches(p.icon, st) || p.order != i || !p.name.equals(name)) { p.icon = st.copy(); p.order = i; p.name = name; Vault.save(p); }
			c = remembered(p);
			c.icon = s;
			byKey.put(key, c);
		}
		cards.addAll(byKey.values());
		if (filled) Vault.only(kind, byKey.keySet());
		if (!free.isEmpty() && filled) { Card c = new Card(null, byKey.isEmpty() ? "Put your sacks here" : "Room for more sacks"); c.live = free; c.rows = lines(free.size()); cards.add(c); }
	}

	/** One page is open: its slots are real, the other pages are shown as you last saw them. */
	private void page() {
		Vault.Page own = Vault.page(kind, open);
		List<Slot> live = new ArrayList<>();
		List<ItemStack> items = new ArrayList<>();
		List<Long> amounts = new ArrayList<>();
		boolean sack = kind == Vault.Kind.SACKS, filled = false;
		for (int i = 0; i < size; i++) {
			Slot s = menu.getSlot(i);
			ItemStack st = s.getItem();
			if (!st.isEmpty()) filled = true;
			if (sack) {
				long n = Vault.amount(st);
				if (n < 0) { if (!st.isEmpty() && !Items.filler(st) && !pane(st)) tools.add(s); continue; }
				items.add(st); amounts.add(n);
				if (n > 0) live.add(s);
			} else if (i < 9) { if (!st.isEmpty() && !Items.filler(st)) tools.add(s); }
			else { items.add(st); live.add(s); }
		}
		if (filled && (!sack || !items.isEmpty()) && Vault.keep(own, items, amounts)) changed = true;
		for (Vault.Page p : Vault.pages(kind)) {
			Card c;
			if (p == own) { c = new Card(p, p.name); c.open = true; c.live = live; c.amounts = amounts; c.rows = sack ? lines(live.size()) : Math.max(1, size / 9 - 1); } else c = remembered(p);
			cards.add(c);
		}
	}

	private Card remembered(Vault.Page p) {
		Card c = new Card(p, p.name);
		if (kind == Vault.Kind.STORAGE) { c.items = p.items; c.rows = p.seen ? lines(p.items.size()) : p.icon.isEmpty() ? 1 : rows(p.icon, p.key.startsWith("E") ? 45 : 9); return c; }
		c.items = new ArrayList<>(); c.amounts = new ArrayList<>();
		for (int i = 0; i < p.items.size() && i < p.amounts.size(); i++) if (p.amounts.get(i) > 0) { c.items.add(p.items.get(i)); c.amounts.add(p.amounts.get(i)); }
		c.rows = lines(c.items.size());
		return c;
	}

	/** The menu is closed: what changed goes to the disk. */
	void close() { if (changed && open != null) Vault.save(Vault.page(kind, open)); }

	// ---------- where everything goes ----------

	/** y: right under the bag. */
	void place(int y) {
		int reach = Skin.now().reach(), above = Skin.now().above(), foot = Skin.now().foot(), room = screen.width - 2 * Math.max(4, reach);
		cols = Math.clamp((room - 2 * SIDE + GAP) / (WIDE + GAP), 1, 4);
		cols = Math.min(cols, Math.max(kind == Vault.Kind.SACKS ? 2 : 3, cards.size()));
		int w = cols * WIDE + (cols - 1) * GAP + 2 * SIDE, line = 0, h = 0;
		x0 = (screen.width - w) / 2 + SIDE;
		total = 0;
		for (int i = 0; i < cards.size(); i++) {
			Card c = cards.get(i);
			if (i % cols == 0 && i > 0) { total += h + 6; h = 0; }
			c.x = x0 + i % cols * (WIDE + GAP); c.y = total;
			h = Math.max(h, c.high());
		}
		total += h;
		int extra = 14 + (tools.isEmpty() ? 6 : CELL + 10), most = screen.height - 2 - y - extra - foot, d = Math.clamp(most - total, 0, above);
		if (most - total < above) d = Math.min(above, 8);
		high = Math.max(CELL * 2, Math.min(total, most - d));
		top = y + d + 14;
		box = new SbScreen.Box(x0 - SIDE, y + d, w, high + extra);
		int scroll = SCROLLED.getOrDefault(kind, 0);
		if (open != null && !found) for (Card c : cards) if (c.open) {                                 // show the page that was just opened
			found = true;
			if (c.y < scroll || c.y + c.high() > scroll + high) scroll = c.high() > high ? c.y : c.y < scroll ? c.y : c.y + c.high() - high;
		}
		scroll = Math.clamp(scroll, 0, Math.max(0, total - high));
		SCROLLED.put(kind, scroll);
		inside.clear();
		Set<Slot> shown = new HashSet<>();
		for (Card c : cards) {
			c.y += top - scroll;
			if (c.icon != null && kind == Vault.Kind.SACKS || c.icon != null && c.page.key.startsWith("B")) at(c.icon, c.x + 1, c.y + 1, shown);
			for (int i = 0; i < c.more.size(); i++) at(c.more.get(i), c.x + WIDE - 40 - i * 17, c.y + 1, shown);
			if (c.live != null) for (int i = 0; i < c.live.size(); i++) at(c.live.get(i), c.x + i % 9 * CELL + 1, c.y + HEAD + i / 9 * CELL + 1, shown);
		}
		int tx = x0 - SIDE + (w - tools.size() * CELL) / 2;
		for (int i = 0; i < tools.size(); i++) { screen.put(tools.get(i), tx + i * CELL + 1, top + high + 6); shown.add(tools.get(i)); }
		for (int i = 0; i < size; i++) if (!shown.contains(menu.getSlot(i))) screen.away(menu.getSlot(i));
	}

	private void at(Slot s, int x, int y, Set<Slot> shown) {
		if (y + 16 <= top || y >= top + high) return;
		screen.put(s, x, y); shown.add(s); inside.add(s);
	}

	/** Slots in the part that scrolls are cut off at its edges. */
	boolean scrolls(Slot s) { return inside.contains(s); }
	void clip(GuiGraphicsExtractor g) { g.enableScissor(box.x() + 4, top, box.x() + box.w() - 4, top + high); }
	boolean view(double mx, double my) { return mx >= box.x() && mx < box.x() + box.w() && my >= top && my < top + high; }
	/** The glass panes that stand for free places are drawn as what they are: empty places. */
	boolean hides(Slot s) { return open == null && s.index < size && inside.contains(s) && pane(s.getItem()); }

	// ---------- drawing ----------

	void draw(GuiGraphicsExtractor g, Font f, int mx, int my) {
		Skin k = Skin.now();
		clip(g);
		for (Card c : cards) {
			if (c.y + c.high() <= top || c.y >= top + high) continue;
			boolean hot = c == at(mx, my) && opens(c);
			if (c.open) ring(g, c, 0xFF000000 | k.accent); else if (hot) ring(g, c, 0x90000000 | k.accent & 0xFFFFFF);
			// the picture and the name
			int tx = c.x + 21;
			if (c.icon == null || kind == Vault.Kind.STORAGE && !c.page.key.startsWith("B")) {
				if (c.page == null) tx = c.x + 1; else if (c.page.icon.isEmpty() || pane(c.page.icon)) Skin.icon(g, kind == Vault.Kind.SACKS ? Skin.Icon.SACKS : Skin.Icon.STORAGE, c.x + 1, c.y + 1); else g.item(c.page.icon, c.x + 1, c.y + 1);
			}
			String count = c.page == null || !c.page.seen ? "" : kind == Vault.Kind.STORAGE ? c.page.filled() + "/" + c.page.items.size() : Vault.brief(c.page.total());
			int end = c.x + WIDE - 1 - f.width(count);
			g.text(f, count, end, c.y + 6, c.open ? 0xFF000000 | k.accent : k.soft, k.dark);
			g.text(f, screen.cut(c.name, (c.more.isEmpty() ? end : Math.min(end, c.x + WIDE - 40 - (c.more.size() - 1) * 17)) - tx - 4), tx, c.y + 6, k.text, k.dark);
			// the places and what is in them
			int n = c.live != null ? c.live.size() : c.items.size();
			for (int i = 0; i < n; i++) k.slot(g, c.x + i % 9 * CELL, c.y + HEAD + i / 9 * CELL);
			if (c.live == null) {
				for (int i = 0; i < n; i++) {
					ItemStack st = c.items.get(i);
					int x = c.x + i % 9 * CELL + 1, y = c.y + HEAD + i / 9 * CELL + 1;
					if (st.isEmpty() || y + 16 <= top || y >= top + high) continue;
					Items.glow(g, st, x, y);
					g.item(st, x, y);
					if (kind == Vault.Kind.STORAGE) g.itemDecorations(f, st, x, y);
					screen.sought(g, st, x, y);
				}
				// a little darker than the open one: these are remembered. A page that was never open says so.
				if (n > 0) g.fill(c.x, c.y + HEAD, c.x + WIDE, c.y + HEAD + c.rows * CELL, k.dark ? 0x48140E1A : 0x30F4E6C8);
				for (int i = 0; i < c.amounts.size(); i++) amount(g, f, c.amounts.get(i), c.x + i % 9 * CELL + 1, c.y + HEAD + i / 9 * CELL + 1);
			}
			if (n == 0) {
				g.outline(c.x, c.y + HEAD, WIDE, c.rows * CELL, 0x60000000 | k.soft & 0xFFFFFF);
				String t = c.page != null && !c.page.seen ? "Open it once to see what's in it" : "Empty";
				g.text(f, t, c.x + (WIDE - f.width(t)) / 2, c.y + HEAD + (c.rows * CELL - 8) / 2, k.soft, k.dark);
			}
		}
		g.disableScissor();
		for (Slot s : tools) k.slot(g, s.x - 1, s.y - 1);
		if (total > high) {
			int bx = box.x() + box.w() - 9, len = Math.max(12, high * high / total), by = top + (high - len) * SCROLLED.getOrDefault(kind, 0) / Math.max(1, total - high);
			g.fill(bx, top, bx + 2, top + high, 0x60000000);
			g.fill(bx, by, bx + 2, by + len, 0xFF000000 | k.accent);
		}
	}

	private void ring(GuiGraphicsExtractor g, Card c, int color) { g.outline(c.x - 2, c.y + HEAD - 2, WIDE + 4, c.rows * CELL + 4, color); }

	/** The amounts lie over the items of the open sack, drawn after its slots. */
	void over(GuiGraphicsExtractor g, Font f, Slot s) {
		if (kind != Vault.Kind.SACKS || open == null || s.index >= size) return;
		for (Card c : cards) if (c.open && c.live.contains(s)) amount(g, f, Vault.amount(s.getItem()), s.x, s.y);
	}

	/** Small enough for five signs in a slot, in whole pixels of the screen. */
	private static void amount(GuiGraphicsExtractor g, Font f, long n, int x, int y) {
		int s = Math.max(1, net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
		float z = Math.max(1, Math.round(s * .6f)) / (float) s;
		String t = Vault.brief(n);
		g.pose().pushMatrix();
		g.pose().translate(x + 17 - f.width(t) * z, y + 17 - 8 * z);
		g.pose().scale(z, z);
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(f, t, dx, dy, 0xFF1C1622, false);
		g.text(f, t, 0, 0, 0xFFFFFFFF, false);
		g.pose().popMatrix();
	}

	// ---------- mouse ----------

	private Card at(double mx, double my) {
		if (!view(mx, my)) return null;
		for (Card c : cards) if (mx >= c.x - 2 && mx < c.x + WIDE + 2 && my >= c.y && my < c.y + c.high() + 2) return c;
		return null;
	}
	private boolean opens(Card c) { return c != null && c.page != null && !c.open; }

	/** The remembered item under the mouse, for its description. */
	ItemStack under(double mx, double my) {
		Card c = at(mx, my);
		if (c == null || c.live != null || my < c.y + HEAD || mx < c.x || mx >= c.x + WIDE) return ItemStack.EMPTY;
		int i = (int) (mx - c.x) / CELL + (int) (my - c.y - HEAD) / CELL * 9;
		return i < c.items.size() ? c.items.get(i) : ItemStack.EMPTY;
	}

	/** One click on a page that is not open opens it: one click, one click for the server. True when the click was ours. */
	boolean click(double mx, double my, int button) {
		Card c = at(mx, my);
		if (!opens(c) || !menu.getCarried().isEmpty()) return false;
		if (c.icon != null) {
			if (kind == Vault.Kind.SACKS) { asked = c.page.key; askedAt = System.currentTimeMillis(); }
			// in Hypixel's menus a left click opens a page of the storage, and a right click opens a sack (a left click would take the sack out)
			screen.slotClicked(c.icon, c.icon.index, kind == Vault.Kind.SACKS ? 1 : 0, ContainerInput.PICKUP);
		} else if (kind == Vault.Kind.STORAGE) Screens.open((c.page.key.startsWith("E") ? "echest " : "backpack ") + c.page.key.substring(1));
		else Screens.open("sacks");                                                                   // from one sack to another leads over the Sack of Sacks
		return true;
	}

	boolean scroll(double mx, double my, double notches) {
		if (total <= high || !box.has(mx, my)) return false;
		SCROLLED.put(kind, Math.clamp(SCROLLED.getOrDefault(kind, 0) - (int) Math.round(notches * 2 * CELL), 0, total - high));
		return true;
	}

	/** For the tests: the cards from the first to the last, the open one in brackets, and how many columns. */
	String state() {
		StringBuilder b = new StringBuilder(cols + " columns");
		for (Card c : cards) b.append(" | ").append(c.open ? "[" : "").append(c.name).append(c.open ? "]" : "").append(' ').append(c.live != null ? c.live.size() + " slots" : c.page.seen ? c.items.stream().filter(s -> !s.isEmpty()).count() + " items" : "unseen");
		return b.append(" | tools ").append(tools.size()).toString();
	}
	int[] center(String name) { for (Card c : cards) if (c.name.equals(name)) return new int[]{c.x + WIDE - 6, c.y + HEAD + 9}; return null; }
	static void testScroll() { SCROLLED.clear(); }
}
