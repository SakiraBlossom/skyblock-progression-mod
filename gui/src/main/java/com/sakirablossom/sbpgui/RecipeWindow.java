package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * The recipe window beside the crafting grid (SakiraBlossom's pick): every item, with a search box and sections. Click one and its recipe shows pale
 * in your own grid, with what is still missing; click it again, or with the right button, and the recipe book opens at its page. It only shows: you put the items in.
 */
final class RecipeWindow {
	static final int CELL = 18, SIDE = 13, LEAST = 8 * CELL + 2 * SIDE;
	/** The item whose recipe lies in your grid; it stays when you close the menu. */
	static Recipes.Item chosen;
	private static int scroll = 0;
	private static String shownFor = "";

	private final MenuScreen screen;
	final SbScreen.Box box;
	private final int cols, rows, gx, gy;
	EditBox find;

	/** x0 to x1 and y0 to y1 is the room there is; null when that is too little for a window. */
	static RecipeWindow in(MenuScreen screen, int x0, int y0, int x1, int y1) {
		int cols = Math.min(13, (x1 - x0 - 2 * SIDE - 6) / CELL), rows = Math.min(9, (y1 - y0 - 58 - 46) / CELL);
		return cols < 8 || rows < 3 ? null : new RecipeWindow(screen, x0, y0, cols, rows);
	}
	private RecipeWindow(MenuScreen screen, int x, int y, int cols, int rows) {
		this.screen = screen; this.cols = cols; this.rows = rows;
		box = new SbScreen.Box(x, y, cols * CELL + 2 * SIDE + 6, 58 + rows * CELL + 46);
		gx = x + SIDE; gy = y + 56;
	}

	/** The search box. */
	EditBox build(Font f) {
		find = new EditBox(f, gx + 4, box.y() + 38, 86, 10, Component.literal("Search recipes"));
		find.setBordered(false);
		find.setTextColor(0xFFFFFFFF);
		find.setHint(Component.literal("Search...").withColor(0xA79FB0));
		find.setValue(Recipes.query);
		find.setResponder(s -> { Recipes.query = s; scroll = 0; });
		return find;
	}

	private int lines(List<Recipes.Item> l) { return (l.size() + cols - 1) / cols; }

	// ---------- drawing ----------

	/** One place with an item: bright with a green dot when you can make it now, darker when not. */
	static void cell(GuiGraphicsExtractor g, Recipes.Item i, int x, int y, boolean can, boolean picked) {
		Skin k = Skin.now();
		k.slot(g, x, y);
		ItemStack st = i.stack();
		// so many side by side: only a little light of the rarity and a line at the foot, not the full frames
		Rarity r = Items.rarity(st);
		if (r != null) { g.fillGradient(x + 1, y + 5, x + 17, y + 17, r.color, 0x58000000 | r.color); g.fill(x + 1, y + 16, x + 17, y + 17, 0xE0000000 | r.color); }
		g.item(st, x + 1, y + 1);
		if (!can) g.fill(x + 1, y + 1, x + 17, y + 17, k.dark ? 0x60140E1A : 0x50F4E6C8);
		else { g.fill(x + 13, y + 1, x + 17, y + 5, 0xFF16301A); g.fill(x + 14, y + 2, x + 16, y + 4, 0xFF7CF07C); }
		if (picked) g.outline(x - 1, y - 1, CELL + 2, CELL + 2, 0xFF000000 | k.accent);
	}

	void draw(GuiGraphicsExtractor g, Font f, int mx, int my) {
		Skin k = Skin.now();
		k.panel(g, box.x(), box.y(), box.w(), box.h());
		// the sections
		Recipes.Group[] all = Recipes.Group.values();
		for (int i = 0; i < all.length; i++) {
			int x = tab(i), y = box.y() + 13;
			k.slot(g, x, y);
			Recipes.Item pic = Recipes.get(all[i].icon);
			if (pic != null) g.item(pic.stack(), x + 1, y + 1);
			if (all[i] == Recipes.group) g.outline(x - 1, y - 1, CELL + 2, CELL + 2, 0xFF000000 | k.accent);
		}
		// search box, and the switch for what you can make
		g.fill(gx, box.y() + 34, gx + 94, box.y() + 50, find.isFocused() ? k.accent : 0xFF000000 | Bars.mix(k.soft, 0, .45f));
		g.fill(gx + 1, box.y() + 35, gx + 93, box.y() + 49, 0xFF1C1622);
		int sx = gx + 102, sy = box.y() + 37;
		g.fill(sx, sy, sx + 10, sy + 10, 0xFF000000 | Bars.mix(k.soft, 0, .45f)); g.fill(sx + 1, sy + 1, sx + 9, sy + 9, 0xFF1C1622);
		if (Recipes.onlyCan) g.fill(sx + 2, sy + 2, sx + 8, sy + 8, 0xFF7CF07C);
		g.text(f, screen.cut("Can craft", box.x() + box.w() - SIDE - sx - 14), sx + 14, sy + 1, k.text, k.dark);
		if (!Recipes.ready()) { g.text(f, "Opening the book...", gx, gy + 6, k.soft, k.dark); return; }
		// the items
		List<Recipes.Item> list = Recipes.list();
		String now = Recipes.query + Recipes.group + Recipes.onlyCan;
		if (!now.equals(shownFor)) { shownFor = now; scroll = 0; }
		int most = Math.max(0, lines(list) - rows);
		scroll = Math.clamp(scroll, 0, most);
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
			int n = (r + scroll) * cols + c;
			if (n >= list.size()) { k.slot(g, gx + c * CELL, gy + r * CELL); continue; }
			cell(g, list.get(n), gx + c * CELL, gy + r * CELL, Recipes.can(list.get(n)), false);
		}
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) { int n = (r + scroll) * cols + c; if (n < list.size() && list.get(n) == chosen) g.outline(gx + c * CELL - 1, gy + r * CELL - 1, CELL + 2, CELL + 2, 0xFF000000 | k.accent); }
		if (most > 0) {
			int x = gx + cols * CELL + 3, h = rows * CELL, b = Math.max(10, h * rows / lines(list));
			g.fill(x, gy, x + 2, gy + h, 0x60000000);
			g.fill(x, gy + (h - b) * scroll / most, x + 2, gy + (h - b) * scroll / most + b, 0xFF000000 | k.accent);
		}
		if (list.isEmpty()) g.text(f, Recipes.onlyCan ? "Nothing you can make right now" : "Nothing found", gx + 6, gy + 6, k.text, true);
		foot(g, f, k, mx, my);
	}
	private int tab(int i) { return gx + i * Math.min(24, (cols * CELL + 4 - CELL) / (Recipes.Group.values().length - 1)); }

	/** Under the items: the one you picked, and how much of what it takes you have. */
	private void foot(GuiGraphicsExtractor g, Font f, Skin k, int mx, int my) {
		int y = gy + rows * CELL + 6, w = cols * CELL;
		if (chosen == null) { g.text(f, screen.cut("Click an item to see how to make it", w), gx, y + 2, k.soft, k.dark); return; }
		Rarity r = Items.rarity(chosen.stack());
		g.text(f, screen.cut(chosen.plain, w - 14), gx, y, r == null ? k.text : k.dark ? 0xFF000000 | r.color : Skin.onPaper(r.color), k.dark);
		boolean off = off(mx, my);
		for (int i = 0; i < 6; i++) { int c = off ? 0xFFE04A4A : 0xFF000000 | k.soft; g.fill(gx + w - 9 + i, y + 1 + i, gx + w - 7 + i, y + 2 + i, c); g.fill(gx + w - 9 + i, y + 6 - i, gx + w - 7 + i, y + 7 - i, c); }
		Recipes.Way way = chosen.craft();
		if (way == null) { g.text(f, screen.cut(chosen.ways.isEmpty() ? "Click again for its page" : "Not made in a crafting grid. Click again: how to get it", w), gx, y + 14, k.soft, k.dark); return; }
		int x = gx;
		for (var e : way.needs().entrySet()) {
			long have = Recipes.have().getOrDefault(e.getKey(), 0L);
			String t = Recipes.brief(Math.min(have, 1_000_000_000)) + "/" + Recipes.brief(e.getValue());
			if (x + 20 + f.width(t) > gx + w) { g.text(f, "...", x, y + 15, k.soft, k.dark); break; }
			Recipes.Item i = Recipes.get(e.getKey());
			if (i != null) g.item(i.stack(), x, y + 11);
			g.text(f, t, x + 18, y + 15, have >= e.getValue() ? k.dark ? 0xFF7CF07C : 0xFF2E7D32 : k.dark ? 0xFFFF8A8A : 0xFFB03A2A, k.dark);
			x += 26 + f.width(t);
		}
	}

	/** Is the mouse on the little cross that takes the recipe off your grid? */
	private boolean off(double mx, double my) { int y = gy + rows * CELL + 6, x = gx + cols * CELL; return chosen != null && mx >= x - 12 && mx < x + 2 && my >= y - 2 && my < y + 10; }

	// ---------- the recipe in your own grid ----------

	/** What belongs into place n (0 to 8) of the grid, or null. */
	private static Recipes.Part part(int n) { Recipes.Way w = chosen == null ? null : chosen.craft(); return w == null ? null : w.in[n]; }

	/** Pale pictures where something is missing, a red frame round what does not belong there, a gold one where there are too few. */
	static void ghost(GuiGraphicsExtractor g, Font f, Slot[] grid, Slot result) {
		if (chosen == null || chosen.craft() == null) return;
		if (other(grid)) return;
		boolean any = false;
		for (int n = 0; n < 9; n++) {
			Recipes.Part p = part(n);
			ItemStack in = grid[n].getItem();
			int x = grid[n].x, y = grid[n].y;
			if (in.isEmpty()) { if (p != null) pale(g, f, Recipes.get(p.id()), (int) p.n(), x, y); continue; }
			any = true;
			if (p == null || !Recipes.id(in).equals(p.id())) g.outline(x - 2, y - 2, 20, 20, 0xFFFF6A6A);
			else if (in.getCount() < p.n()) g.outline(x - 2, y - 2, 20, 20, 0xFFFFC94A);
			else g.outline(x - 2, y - 2, 20, 20, 0xFF7CF07C);
		}
		if (result.getItem().isEmpty() || !any) pale(g, f, chosen, chosen.craft().count, result.x, result.y);
	}
	/** You are making something else: there are items in the grid, and not one of them belongs to the recipe. */
	private static boolean other(Slot[] grid) {
		boolean any = false;
		for (Slot s : grid) { if (!s.hasItem()) continue; any = true; if (chosen.craft().needs().containsKey(Recipes.id(s.getItem()))) return false; }
		return any;
	}
	private static void pale(GuiGraphicsExtractor g, Font f, Recipes.Item i, int n, int x, int y) {
		if (i == null) return;
		g.item(i.stack(), x, y);
		g.fill(x, y, x + 16, y + 16, Skin.now().dark ? 0x90281C28 : 0x80EAD6AE);
		if (n > 1) { String t = String.valueOf(n); g.text(f, t, x + 17 - f.width(t), y + 9, 0xFFE8DCE4, true); }
	}
	/** The pale item in this place of the grid, for its description. */
	static ItemStack ghostAt(Slot[] grid, int n) { Recipes.Part p = n < 0 || chosen == null || chosen.craft() == null || other(grid) ? null : part(n); Recipes.Item i = p == null ? null : Recipes.get(p.id()); return i == null ? ItemStack.EMPTY : i.stack(); }

	// ---------- mouse ----------

	private Recipes.Item at(double mx, double my) {
		int c = (int) Math.floor((mx - gx) / CELL), r = (int) Math.floor((my - gy) / CELL);
		if (c < 0 || c >= cols || r < 0 || r >= rows) return null;
		List<Recipes.Item> l = Recipes.list();
		int n = (r + scroll) * cols + c;
		return n < l.size() ? l.get(n) : null;
	}
	ItemStack under(double mx, double my) { Recipes.Item i = at(mx, my); return i == null ? ItemStack.EMPTY : i.stack(); }
	/** What a section is called, when the mouse is over its picture. */
	String word(double mx, double my) {
		for (int i = 0; i < Recipes.Group.values().length; i++) if (mx >= tab(i) && mx < tab(i) + CELL && my >= box.y() + 13 && my < box.y() + 13 + CELL) return Recipes.Group.values()[i].label;
		if (mx >= gx + 102 && mx < box.x() + box.w() - SIDE && my >= box.y() + 35 && my < box.y() + 49) return "Show only what you can craft right now, with what is in your inventory, storage and sacks (as far as you opened them once)";
		if (off(mx, my)) return "Take this recipe off my grid";
		return null;
	}

	/** True when the click was ours. */
	boolean click(double mx, double my, int button) {
		for (int i = 0; i < Recipes.Group.values().length; i++) if (mx >= tab(i) && mx < tab(i) + CELL && my >= box.y() + 13 && my < box.y() + 13 + CELL) { Recipes.group = Recipes.Group.values()[i]; RecipeBook.tap(); return true; }
		if (mx >= gx + 100 && mx < box.x() + box.w() - SIDE && my >= box.y() + 34 && my < box.y() + 50) { Recipes.onlyCan = !Recipes.onlyCan; RecipeBook.tap(); return true; }
		if (off(mx, my)) { chosen = null; RecipeBook.tap(); return true; }
		Recipes.Item i = at(mx, my);
		if (i == null && chosen != null && mx >= gx && mx < gx + cols * CELL && my >= gy + rows * CELL + 4 && my < gy + rows * CELL + 32) { RecipeBook.open(chosen); return true; }
		if (i == null) return false;
		if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT || i == chosen) { chosen = i; RecipeBook.open(i); } else { chosen = i; RecipeBook.tap(); }
		return true;
	}
	boolean wheel(double mx, double my, double notches) {
		if (!box.has(mx, my)) return false;
		scroll = Math.clamp(scroll - (int) Math.signum(notches), 0, Math.max(0, lines(Recipes.list()) - rows));
		return true;
	}

	/** For the tests: where an item stands in the window right now, or null. */
	int[] center(String id) { List<Recipes.Item> l = Recipes.list(); for (int n = scroll * cols; n < Math.min(l.size(), (scroll + rows) * cols); n++) if (l.get(n).id.equals(id)) return new int[]{gx + n % cols * CELL + 9, gy + (n / cols - scroll) * CELL + 9}; return null; }
	int[] cross() { return new int[]{gx + cols * CELL - 6, gy + rows * CELL + 10}; }
	String state() { return cols + " x " + rows + ", " + Recipes.list().size() + " items, chosen " + (chosen == null ? "none" : chosen.id); }
	static Map<String, Long> have() { return Recipes.have(); }
}
