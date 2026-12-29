package com.sakirablossom.sbpchart;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The quest book: your next steps or the NPC quests on the left, the whole tree on the right. */
public final class ChartScreen extends Screen {
	private static final int ROW = 23;
	private static final String[] TIERS = {"Meadow", "Ocean", "Frost", "Amethyst", "Honey", "Ember", "Blossom Night", "Dragon", "Starlight"};
	/** A fitting item for every stage. */
	private static final Map<String, String> ICONS = new HashMap<>();
	static {
		for (String p : ("start grass_block,hub compass,f1 wheat,f2 emerald,f3 diamond_hoe,f4 leather_chestplate,f5 clock,f6 golden_carrot,m1 iron_pickaxe,m2 furnace,m3 amethyst_shard,m4 blue_ice,m5 diamond_pickaxe,"
			+ "s1 rotten_flesh,s2 spider_eye,s3 bone,s4 ender_pearl,s5 magma_block,s6 blaze_powder,s7 netherite_sword,d1 skeleton_skull,d2 wither_skeleton_skull,d3 nether_star,d4 dragon_head,d5 golden_helmet,"
			+ "w1 fishing_rod,w2 oak_sapling,w3 lead,w4 tropical_fish,r1 redstone,e1 firework_rocket,p1 gold_ingot,p2 egg,p3 book,z1 experience_bottle,z2 golden_apple,z3 beacon,"
			+ "a1 chest,a2 paper,a3 iron_sword,a4 bow,a5 pumpkin,a6 iron_ingot,a7 lava_bucket,a8 slime_ball,pt1 rabbit_foot,pt2 iron_nugget,pt3 stone_sword,pt4 diamond_sword,pt5 oak_log,pt6 cod,pt7 enchanted_book").split(",")) ICONS.put(p.split(" ")[0], p.split(" ")[1]);
	}

	private record Line(FormattedCharSequence text, int color, int indent) {}
	private record Hit(int x, int y, int w, int h, Runnable click) { boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; } }

	private final Data data = ChartMod.data();
	private final Progress pro = ChartMod.progress();
	private final Map<String, ItemStack> items = new HashMap<>();
	private final List<Hit> hits = new ArrayList<>();
	private EditBox search;
	private int mid, right, top, bottom;
	/** Left edge and width of the text on the left page. */
	private static final int L = 19;
	private int lw;
	private boolean quests = false;
	private int listScroll = 0, sideScroll = 0, listMax = 0, sideMax = 0;
	private boolean dragging = false;
	private Data.Stage stage, peek;
	private int peekReady = 0;
	private Data.Step step;

	public ChartScreen() { super(Component.literal("Quest book")); }

	@Override
	protected void init() {
		layout();
		String text = search == null ? "" : search.getValue();
		search = new EditBox(font, L + 5, top + 45, lw - 12, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setHint(Component.literal("Search all steps...").withColor(0xA79FB0));
		search.setValue(text);
		search.setResponder(s -> listScroll = 0);
		addRenderableWidget(search);
		placeSearch();
	}

	private void layout() {
		top = 25; bottom = height - 11;                                  // the pages, without the cover
		int all = width - 36;
		mid = 9 + (int) Math.round(all * .43);
		right = 9 + all;
		lw = mid - 14 - L;
	}

	/** For the automatic screenshots. */
	public void show(String stepId, String stageId) { step = stepId == null ? null : data.byId.get(stepId); stage = stageId == null ? null : data.stages.stream().filter(s -> s.id.equals(stageId)).findFirst().orElse(null); sideScroll = 0; lastStep = step; lastStage = step == null ? stage : null; if (step != null) aim(step); }

	private String query() { return search.getValue().toLowerCase(Locale.ROOT).trim(); }

	// ---------- drawing ----------

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fillGradient(0, 0, width, height, 0xB0100C16, 0xD0100C16);
		hits.clear();
		peek = null; spot = null;
		Skin k = Skin.now();
		if (wide) { wide(g, mx, my); if (peek != null) peek(g, mx, my); if (spot != null) spot(g, mx, my); return; }
		tabs(g, k, mx, my);
		k.openBook(g, 2, 20, width - 22, height - 24, mid);
		if (step != null || stage != null) side(g, mx, my); else tree(g, mx, my);
		left(g, mx, my);
		flags(g, k, mx, my);
		if (peek != null) peek(g, mx, my);
		if (spot != null) spot(g, mx, my);
	}

	/** A quick look at a stage: what it is and what you can do there next. */
	private void peek(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		List<Data.Step> next = new ArrayList<>();
		for (Data.Step s : peek.steps) if (next.size() < 5 && !pro.done.contains(s.id) && !s.optional && pro.open(s)) next.add(s);
		int w = 186, h = 40 + Math.max(1, next.size()) * 11 + (peekReady > 5 ? 11 : 0), x = Math.min(mx + 10, width - w - 5), y = Math.clamp(my + 10, 5, height - h - 5);
		g.nextStratum();
		g.fill(x + 3, y + 3, x + w - 3, y + h - 3, k.dark ? 0xFF1E1624 : 0xFFF2E0BD);
		k.soft(g, x, y, w, h);
		text(g, cut(peek.name, w - 20), x + 10, y + 8, k.accent);
		small(g, Math.round(pro.part(peek) * 100) + "% done, " + data.branch.get(peek.branch).name, x + 10, y + 19, k.soft);
		int yy = y + 30;
		if (next.isEmpty()) text(g, pro.part(peek) >= 1 ? "All done!" : "Still locked", x + 10, yy, k.text);
		for (Data.Step s : next) { text(g, cut("! " + s.title, w - 20), x + 10, yy, k.text); yy += 11; }
		if (peekReady > 5) text(g, "and " + (peekReady - 5) + " more", x + 10, yy, k.soft);
	}

	private void text(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(font, s, x, y, c, Skin.now().dark); }
	private String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "..."; }
	private void tabs(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		boolean open = step != null || stage != null;
		int w = Math.min(82, (mid - 28) / 2);
		tab(g, k, 20, w, "Next steps", Skin.Icon.MENU, !quests, mx, my, () -> { quests = false; listScroll = 0; });
		tab(g, k, 22 + w, w, "NPC quests", Skin.Icon.QUESTS, quests, mx, my, () -> { quests = true; listScroll = 0; });
		int room = right - mid - 22, t = Math.min(88, room / 2);
		tab(g, k, mid + 12, t, "Whole tree", Skin.Icon.RECIPES, !open, mx, my, () -> { if (step == null && stage == null) tree().home(); step = null; stage = null; sideScroll = 0; });
		if (open) tab(g, k, mid + 14 + t, Math.min(120, room - t), step == null ? stage.title : step.stage != null ? step.stage.title : step.npc, Skin.Icon.CHECK, true, mx, my, () -> { if (step != null) { step = null; sideScroll = 0; } });
	}
	private void tab(GuiGraphicsExtractor g, Skin k, int x, int w, String t, Skin.Icon i, boolean on, int mx, int my, Runnable click) {
		boolean hot = !on && mx >= x && mx < x + w && my >= 3 && my < 20;
		k.tab(g, x, hot ? 2 : 3, w, on);
		icon(g, i, x + 5, on ? 6 : hot ? 7 : 8, 11);
		String s = cut(t, w - 24);
		g.text(font, s, x + 18 + (w - 23 - font.width(s)) / 2, on ? 9 : hot ? 9 : 10, on ? 0xFFFFFFFF : 0xFFE6D2C4, true);
		hits.add(new Hit(x, 2, w, 18, () -> { Sounds.page(); click.run(); }));
	}

	/** Ribbon bookmarks on the right edge. */
	private void flags(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		int y = top + 14;
		y = flag(g, k, y, 1, Skin.Icon.TRAVEL, "Map of the islands", mx, my, () -> minecraft.gui.setScreen(new MapScreen(this, "")));
		Data.Step t = data.byId.get(pro.tracked());
		if (t != null) y = flag(g, k, y, 2, Skin.Icon.MENU, "Your goal: " + t.title, mx, my, () -> pick(t));
		if (pro.severalProfiles()) y = flag(g, k, y, 3, Skin.Icon.CHARACTER, "Profile: " + pro.profile() + " (click to switch)", mx, my, pro::nextProfile);
		flag(g, k, bottom - 34, 0, Skin.Icon.CLOSE, "Close the book", mx, my, this::onClose);
	}
	private int flag(GuiGraphicsExtractor g, Skin k, int y, int color, Skin.Icon i, String name, int mx, int my, Runnable click) {
		int x = right - 1;
		boolean hot = mx >= x && my >= y && my < y + 17;
		k.flag(g, x + (hot ? 1 : 0), y, color);
		icon(g, i, x + (hot ? 7 : 6), y + 3, 11);
		hits.add(new Hit(x, y, 27, 17, () -> { Sounds.page(); click.run(); }));
		if (hot) { String s = cut(name, 200); int w = font.width(s) + 14; g.nextStratum(); g.fill(x - w - 1, y + 1, x - 5, y + 16, k.dark ? 0xFF1E1624 : 0xFFF2E0BD); k.soft(g, x - w - 4, y, w, 17); text(g, s, x - w + 3, y + 5, k.text); }
		return y + 24;
	}
	private void ink(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(font, s, x, y, c, false); }

	private static void bar(GuiGraphicsExtractor g, int x, int y, int w, float p, int rgb) {
		g.fill(x, y, x + w, y + 5, 0xFF1C1622);
		int f = Math.round((w - 2) * p);
		if (f > 0) { g.fill(x + 1, y + 1, x + 1 + f, y + 4, 0xFF000000 | rgb); g.fill(x + 1, y + 1, x + 1 + f, y + 2, 0xFF000000 | Skin.mix(rgb, 0xFFFFFF, .4f)); }
	}

	private void left(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		// your rank, the way to the next one and what it unlocks
		int r = pro.rank();
		String pct = pro.percent() + "%";
		k.banner(g, L - 3, top + 9, lw + 6);
		g.text(font, data.rankName(r), L + 5, top + 12, 0xFF000000 | Skin.mix(data.rankColor(r), 0xFFFFFF, .45f), true);
		g.text(font, pct, L + lw - 5 - font.width(pct), top + 12, 0xFFFFFFFF, true);
		double from = data.rankFrom(r), to = r < 9 ? data.rankFrom(r + 1) : 100;
		bar(g, L, top + 25, lw, r >= 9 ? 1 : (float) Math.clamp((pro.percent() - from) / (to - from), 0, 1), data.rankColor(r));
		String goal = r < 9 ? pro.toNextRank() + " steps to " + data.rankName(r + 1) + ": " + TIERS[r] + " theme" : "You finished the whole chart!";
		small(g, cut2(goal, lw), L, top + 33, Skin.INK_SOFT);
		// search box
		g.fill(L, top + 41, L + lw, top + 56, search.isFocused() ? k.inkAccent() : 0xFF8A6248);
		g.fill(L + 1, top + 42, L + lw - 1, top + 55, 0xFF2A1C22);

		int y0 = top + 60, y1 = bottom - 12, rw = lw - 5;
		List<Object> rows = rows();
		listMax = Math.max(0, rows.stream().mapToInt(o -> o instanceof String ? 14 : ROW).sum() - (y1 - y0));
		listScroll = Math.clamp(listScroll, 0, listMax);
		g.enableScissor(L - 2, y0, L + lw, y1);
		int y = y0 - listScroll;
		boolean in = my >= y0 && my < y1;
		for (Object o : rows) {
			if (o instanceof String head) { if (y > y0 - 14 && y < y1) { String t = cut(head, rw - 16); ink(g, t, L, y + 3, k.inkAccent()); int e = L + font.width(t) + 4; g.fill(e, y + 7, L + rw, y + 8, 0xFFCFAE7C); g.fill(L + rw - 3, y + 6, L + rw, y + 9, 0xFFB98D5E); } y += 14; continue; }
			Data.Step s = (Data.Step) o;
			if (y > y0 - ROW && y < y1) {
				boolean hot = in && mx >= L && mx < L + rw && my >= y && my < y + ROW - 2, ok = pro.done.contains(s.id), can = pro.open(s);
				k.strip(g, L, y, rw, ROW - 1, s == step ? 2 : hot ? 1 : 0);
				int c = color(s);
				g.fill(L + 4, y + 4, L + 8, y + ROW - 5, Skin.onPaper(c)); g.fill(L + 5, y + 5, L + 7, y + ROW - 6, 0xFF000000 | c); g.fill(L + 5, y + 5, L + 6, y + 9, 0xFF000000 | Skin.mix(c, 0xFFFFFF, .5f));
				if (ok) icon(g, Skin.Icon.CHECK, L + rw - 15, y + 5, 11);
				else if (!can) icon(g, Skin.Icon.LOCK, L + rw - 15, y + 5, 11);
				else if (s.id.equals(pro.tracked())) icon(g, Skin.Icon.MENU, L + rw - 15, y + 5, 11);
				int tw = rw - 28;
				ink(g, cut(s.title, tw), L + 11, y + 3, s == step ? 0xFFB03A2A : ok || !can ? Skin.INK_SOFT : Skin.INK);
				small(g, cut2(under(s), tw), L + 11, y + 13, Skin.INK_SOFT);
				if (y + ROW > y0) hits.add(new Hit(L, Math.max(y, y0), rw, Math.min(y + ROW - 2, y1) - Math.max(y, y0), () -> pick(s)));
			}
			y += ROW;
		}
		if (rows.isEmpty()) ink(g, quests || !query().isEmpty() ? "Nothing found." : "Everything done!", L, y0 + 6, Skin.INK_SOFT);
		g.disableScissor();
		scrollbar(g, L + lw - 2, y0, y1, listScroll, listMax);
	}

	private void scrollbar(GuiGraphicsExtractor g, int x, int y0, int y1, int at, int max) {
		if (max <= 0) return;
		int h = y1 - y0, b = Math.max(12, h * h / (h + max));
		g.fill(x, y0, x + 2, y1, 0x40000000);
		g.fill(x, y0 + (h - b) * at / max, x + 2, y0 + (h - b) * at / max + b, 0xFFB03A2A);
	}

	private void small(GuiGraphicsExtractor g, String s, int x, int y, int c) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(Skin.fine(), Skin.fine());
		g.text(font, s, 0, 0, c, false);
		g.pose().popMatrix();
	}
	private String cut2(String s, int w) { return cut(s, w * 4 / 3); }
	static void icon(GuiGraphicsExtractor g, Skin.Icon i, int x, int y, int size) {
		if (size < 14 && Skin.mini(g, i, x + (size - 9) / 2, y + (size - 9) / 2)) return;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 16f, size / 16f);
		Skin.icon(g, i, 0, 0);
		g.pose().popMatrix();
	}

	private int color(Data.Step s) { return s.stage == null ? 0xFF6B74 : data.branch.get(s.stage.branch).rgb(); }
	private String under(Data.Step s) { return s.stage != null ? data.branch.get(s.stage.branch).name + ": " + s.stage.title : s.npc + ", " + s.place; }

	/** For the tests: search for something with one of the tabs open; the headings and how many steps follow each. */
	public String testSearch(String text, boolean npc) {
		quests = npc; search.setValue(text); if (wide) { setFocused(search); search.setFocused(true); }
		StringBuilder b = new StringBuilder();
		int n = 0;
		for (Object o : rows()) if (o instanceof String h) { if (!b.isEmpty()) b.append(' ').append(n).append(" | "); b.append(h); n = 0; } else n++;
		return b.append(' ').append(n).toString();
	}
	/** Headings (text) and steps for the list on the left. */
	private List<Object> rows() {
		String q = query();
		List<Object> out = new ArrayList<>();
		if (!q.isEmpty()) {
			// everything that fits, from both tabs: the open tab first. In each: names that fit, then place or person, then the words of the step itself; what is done comes last.
			for (boolean npc : new boolean[]{quests, !quests}) {
				List<Data.Step> hits = new ArrayList<>();
				Map<Data.Step, Integer> rank = new java.util.HashMap<>();
				for (Data.Step s : data.byId.values()) {
					if (npc != (s.npc != null)) continue;
					int r = s.title.toLowerCase(Locale.ROOT).contains(q) ? 0 : under(s).toLowerCase(Locale.ROOT).contains(q) ? 2 : q.length() > 2 && ((s.where == null ? "" : s.where + " ") + s.note).toLowerCase(Locale.ROOT).contains(q) ? 4 : -1;
					if (r >= 0) { hits.add(s); rank.put(s, r + (pro.done.contains(s.id) ? 1 : 0)); }
				}
				if (hits.isEmpty()) continue;
				hits.sort(java.util.Comparator.comparingInt(rank::get));
				out.add((npc ? "NPC quests (" : "Next steps (") + hits.size() + ")");
				out.addAll(hits.size() > 80 ? hits.subList(0, 80) : hits);
			}
			return out;
		}
		if (!quests) {
			Data.Step t = data.byId.get(pro.tracked());
			if (t != null) { out.add("Tracked"); out.add(t); }
			if (!pro.next().isEmpty()) out.add("You can do these now");
			for (Data.Step s : pro.next()) if (s != t) out.add(s);
			return out;
		}
		Map<String, List<Data.Step>> by = new LinkedHashMap<>();
		for (Data.Step s : data.quests) by.computeIfAbsent(s.place, k -> new ArrayList<>()).add(s);
		by.forEach((p, l) -> { out.add(p + " (" + l.stream().filter(s -> pro.done.contains(s.id)).count() + "/" + l.size() + ")"); out.addAll(l); });
		return out;
	}

	// ---------- the tree ----------

	/** One tree for the whole game, so it opens where you left it. */
	private static Tree tree;
	/** The tree fills the whole screen. It always opens in the book. */
	private boolean wide = false;
	/** What you looked at last keeps a soft light in the tree. */
	private Data.Stage lastStage;
	private Data.Step lastStep;
	public void testTree(boolean full) { wide = full; layout(); placeSearch(); }
	public String testView() { return Math.round(tree().cx) + "," + Math.round(tree.cy) + " zoom " + Math.round(tree.zoom * 1000) + (wide ? " full" : " book") + (step != null ? " step " + step.id : stage != null ? " stage " + stage.id : ""); }
	/** Where a coin is on the screen. */
	public int[] testCoin(String id) { for (Tree.Spot s : tree().spots) if (s.kind == Tree.Kind.STEP && s.step().id.equals(id) || s.kind == Tree.Kind.STAGE && s.stage != null && s.stage.id.equals(id)) return tree.testAt(s); return null; }
	public static long testDraw = 0, testDraws = 0;
	public void testAll() { tree().all(); }
	public void testLook(float x, float y, float z) { tree().jump(x, y, z); }
	public String testCoins() { return tree().spots.size() + " coins, " + tree().branches.size() + " branches"; }
	private Tree tree() { if (tree == null) { tree = new Tree(data, pro); tree.jump(0, 250, .03f); } return tree; }

	private void tree(GuiGraphicsExtractor g, int mx, int my) {
		int x0 = mid + 9, y0 = top + 6, x1 = right - 6, y1 = bottom - 11;
		g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF4A2B22);
		tree().cover = 18;
		long t0 = System.nanoTime();
		tree.draw(g, x0, y0, x1, y1, this::item, lastStage, lastStep, data.byId.get(pro.tracked()), mx, my);
		testDraw += System.nanoTime() - t0; testDraws++;
		// everything at once, then the branches as small diamonds
		int n = tree.branches.size(), x = (x0 + x1) / 2 - (n * 13 + 17) / 2, y = y0 + 6;
		Tree.Branch over = null;
		g.fill(x - 4, y - 3, x + n * 13 + 20, y + 12, 0xC00D0C16);
		boolean all = mx >= x - 4 && mx < x + 15 && my >= y - 3 && my < y + 12;
		small(g, "All", x + 1, y + 2, all ? 0xFFFFE9A8 : 0xFFE9DFF0);
		hits.add(new Hit(x - 4, y - 3, 19, 15, () -> { Sounds.page(); tree.all(); }));
		x += 17;
		for (Tree.Branch b : tree.branches) {
			boolean hot = mx >= x && mx < x + 13 && my >= y - 3 && my < y + 12;
			if (hot) over = b;
			diamond(g, x + 6, y + 4, hot ? 6 : 5, b.rgb());
			hits.add(new Hit(x, y - 3, 13, 15, () -> { Sounds.page(); tree.branch(b); }));
			x += 13;
		}
		int bw = 58;
		button(g, Skin.now(), x1 - bw - 4, y1 - 20, bw, 16, "Full screen", mx, my, () -> { wide = true; Sounds.page(); placeSearch(); });
		String help = "Drag to move, scroll to zoom";
		int hw = Math.round(font.width(help) * Skin.fine()) + 8;
		if (hw + bw + 16 < x1 - x0) { g.fill(x0 + 4, y1 - 15, x0 + 4 + hw, y1 - 4, 0xB00D0C16); small(g, help, x0 + 8, y1 - 12, 0xFFE9DFF0); }
		hits(g, mx, my, x0, y0, x1, y1);
		if (over != null) label(g, over.name(), mx, my); else if (all) label(g, "The whole tree", mx, my);
	}
	private static void diamond(GuiGraphicsExtractor g, int x, int y, int r, int rgb) {
		for (int i = -r; i <= r; i++) { int w = r - Math.abs(i); g.fill(x - w - 1, y + i, x + w + 2, y + i + 1, 0xFF0D0C16); }
		for (int i = 1 - r; i < r; i++) { int w = r - 1 - Math.abs(i); g.fill(x - w, y + i, x + w + 1, y + i + 1, 0xFF000000 | (i < 0 ? Skin.mix(rgb, 0xFFFFFF, .3f) : rgb)); }
	}
	private void label(GuiGraphicsExtractor g, String s, int mx, int my) {
		int w = font.width(s) + 12, x = Math.clamp(mx + 8, 4, width - w - 4), y = Math.min(my + 10, height - 22);
		g.nextStratum(); g.fill(x + 3, y + 1, x + w - 3, y + 16, Skin.now().dark ? 0xFF1E1624 : 0xFFF2E0BD); Skin.now().soft(g, x, y, w, 17); text(g, s, x + 6, y + 5, Skin.now().text);
	}
	/** What a click on a coin does, and the quick look at it. */
	private void hits(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1, int y1) {
		Tree.Spot h = tree.hot;
		if (h == null || covered(mx)) return;
		for (Hit q : hits) if (q.has(mx, my)) return;                     // a button lies on top
		hits.add(new Hit(mx - 6, my - 6, 13, 13, () -> press(h)));
		if (h.kind == Tree.Kind.STAGE && h.stage != null) { peek = h.stage; peekReady = tree.ready(h); return; }
		spot = h;
	}
	private Tree.Spot spot;
	private void press(Tree.Spot h) {
		Sounds.page();
		if (h.kind == Tree.Kind.STEP) { pick(h.step()); return; }
		boolean near = tree.toZoom > .1f;
		if (h.stage != null && (wide || near)) { stage = lastStage = h.stage; step = lastStep = null; sideScroll = 0; }       // in the book the details cover the tree: from far away you first go closer
		float z = h.kind == Tree.Kind.GROUP ? Math.max(tree.toZoom, .26f) : Math.max(tree.toZoom, .16f);
		tree.go(h.x + (wide && h.stage != null ? 123 / z : 0), h.y, z);
	}
	/** A quick look at a group or a step. */
	private void spot(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		Tree.Spot h = spot;
		int st = tree.state(h);
		String head = h.kind == Tree.Kind.STEP ? h.step().title : h.name, sub = h.kind == Tree.Kind.STEP ? st == 2 ? "Done" : st == 1 ? "You can do this now" : "Locked: something else comes first"
				: Math.round(tree.part(h) * 100) + "% done, " + h.steps.size() + (h.steps.size() == 1 ? " step" : " steps");
		int w = Math.max(Math.min(190, font.width(head)), Math.round(font.width(sub) * Skin.fine())) + 20, x = Math.min(mx + 10, width - w - 5), y = Math.clamp(my + 10, 5, height - 38);
		g.nextStratum();
		g.fill(x + 3, y + 3, x + w - 3, y + 30, k.dark ? 0xFF1E1624 : 0xFFF2E0BD);
		k.soft(g, x, y, w, 33);
		text(g, cut(head, 190), x + 10, y + 8, k.accent);
		small(g, sub, x + 10, y + 19, st == 1 ? k.text : k.soft);
	}

	private static final Map<String, String> SHORT = Map.of("core", "Start", "farm", "Farming", "slay", "Slayers", "wild", "Fishing", "rift", "Rift", "events", "Events", "power", "Power", "done", "Finish", "quests", "Quests");
	private void placeSearch() {
		if (search == null) return;
		if (wide) { search.setX(104); search.setY(11); search.setWidth(148); } else { search.setX(L + 5); search.setY(top + 45); search.setWidth(lw - 12); }
	}
	/** The tree over the whole screen, like on the website: buttons on top, the details as a page on the right. */
	private void wide(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		boolean open = step != null || stage != null;
		tree().cover = 44;
		mid = open ? width - 246 : width; right = width - 12;
		boolean list = search.isFocused() && !query().isEmpty();
		int rowsH = list ? DROP * 12 + 6 : 0;
		boolean off = open && mx >= mid - 8 || list && mx >= 98 && mx < 98 + DROP_W && my < 25 + rowsH;                      // the mouse is on something that lies on top of the tree
		tree().draw(g, 0, 0, width, height, this::item, open ? stage : lastStage, open ? step : lastStep, data.byId.get(pro.tracked()), off ? -99 : mx, my);
		g.fillGradient(0, 0, width, 60, 0xB0120D1C, 0x00120D1C);
		// first row: back to the book, search, rank, close
		button(g, k, 6, 5, 86, 18, "Quest book", mx, my, () -> { wide = false; Sounds.page(); layout(); placeSearch(); });
		g.fill(98, 5, 256, 23, search.isFocused() ? k.accent : 0xFF8A6248); g.fill(99, 6, 255, 22, 0xF02A1C22);
		if (!open && width > 440) {
			int r = pro.rank(), w = 150, x = width - w - 32;
			String pct = pro.percent() + "%";
			k.banner(g, x, 5, w);
			g.text(font, data.rankName(r), x + 8, 8, 0xFF000000 | Skin.mix(data.rankColor(r), 0xFFFFFF, .45f), true);
			g.text(font, pct, x + w - 8 - font.width(pct), 8, 0xFFFFFFFF, true);
			double from = data.rankFrom(r), to = r < 9 ? data.rankFrom(r + 1) : 100;
			bar(g, x + 3, 20, w - 6, r >= 9 ? 1 : (float) Math.clamp((pro.percent() - from) / (to - from), 0, 1), data.rankColor(r));
		}
		if (!open) {
			k.button(g, width - 26, 5, 20, 18, mx >= width - 26 && my >= 5 && my < 23); icon(g, Skin.Icon.CLOSE, width - 22, 8, 12);
			hits.add(new Hit(width - 26, 5, 20, 18, this::onClose));
		}
		// second row: the branches
		int all = 25, room = open ? mid - 10 : width;
		boolean names = true;
		String over = null;
		for (Tree.Branch b : tree.branches) all += chip(b) + 2;
		if (all > room - 8) { names = false; all = 25 + tree.branches.size() * 18; }
		int x = Math.max(4, (room - all) / 2);
		k.button(g, x, 28, 23, 15, mx >= x && mx < x + 23 && my >= 28 && my < 43); small(g, "All", x + 6, 33, k.text);
		hits.add(new Hit(x, 28, 23, 15, () -> { Sounds.page(); tree.all(); }));
		x += 25;
		for (Tree.Branch b : tree.branches) {
			int w = names ? chip(b) : 16; boolean hot = mx >= x && mx < x + w && my >= 28 && my < 43;
			k.button(g, x, 28, w, 15, hot);
			diamond(g, x + 8, 35, 4, b.rgb());
			if (names) small(g, short_(b), x + 15, 33, k.text);
			if (hot) over = b.name();
			hits.add(new Hit(x, 28, w, 15, () -> { Sounds.page(); tree.branch(b); }));
			x += w + 2;
		}
		if (open) {
			k.openBook(g, mid - 8, 2, right - mid + 16, height - 6, mid);
			int t = top, bo = bottom; top = 8; bottom = height - 9;
			side(g, mx, my);
			k.button(g, right - 25, 12, 20, 18, mx >= right - 25 && mx < right - 5 && my >= 12 && my < 30); icon(g, Skin.Icon.CLOSE, right - 21, 15, 12);
			hits.add(new Hit(right - 25, 12, 20, 18, () -> { step = null; stage = null; Sounds.page(); }));
			top = t; bottom = bo;
		} else {
			String help = "Drag to move, scroll to zoom";
			int w = Math.round(font.width(help) * Skin.fine()) + 8;
			g.fill(width / 2 - w / 2, height - 16, width / 2 + w / 2, height - 5, 0xB00D0C16); small(g, help, width / 2 - w / 2 + 4, height - 13, 0xFFE9DFF0);
		}
		if (list) drop(g, k, mx, my);
		if (!off) hits(g, mx, my, 0, 0, width, height);
		if (over != null && !list) label(g, over, mx, my);
	}
	private static final int DROP = 10, DROP_W = 232;
	/** What the search found, below the search box. */
	private void drop(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		List<Object> rows = rows();
		int y0 = 25, h = Math.max(1, Math.min(DROP, rows.size())) * 12 + 6;
		listMax = Math.max(0, rows.size() * 12 - DROP * 12);
		listScroll = Math.clamp(listScroll / 12 * 12, 0, listMax);
		g.nextStratum();
		g.fill(98, y0, 98 + DROP_W, y0 + h, 0xFF8A6248); g.fill(99, y0 + 1, 97 + DROP_W, y0 + h - 1, 0xFF2A1C22);
		if (rows.isEmpty()) small(g, "Nothing found.", 104, y0 + 7, 0xFFA79FB0);
		for (int i = 0; i < DROP && i + listScroll / 12 < rows.size(); i++) {
			Object o = rows.get(i + listScroll / 12);
			int y = y0 + 3 + i * 12;
			if (o instanceof String head) { small(g, head, 104, y + 4, k.dark ? k.accent : 0xFFFFC766); continue; }
			Data.Step s = (Data.Step) o;
			if (mx >= 99 && mx < 97 + DROP_W && my >= y && my < y + 12) g.fill(99, y, 97 + DROP_W, y + 12, 0x50FFFFFF);
			boolean ok = pro.done.contains(s.id);
			diamond(g, 107, y + 5, 3, color(s));
			g.text(font, cut(s.title, DROP_W - 36), 115, y + 2, ok ? 0xFFA79FB0 : 0xFFF4F1FF, false);
			if (ok) Skin.mini(g, Skin.Icon.CHECK, 98 + DROP_W - 16, y + 1); else if (!pro.open(s)) Skin.mini(g, Skin.Icon.LOCK, 98 + DROP_W - 16, y + 1);
			hits.add(new Hit(99, y, DROP_W - 2, 12, () -> pick(s)));
			testNames.put("found " + s.id, new int[]{140, y + 6});
		}
		scrollbar(g, 98 + DROP_W - 4, y0 + 2, y0 + h - 2, listScroll, listMax);
	}
	private String short_(Tree.Branch b) { return SHORT.getOrDefault(b.id(), b.name()); }
	private int chip(Tree.Branch b) { return Math.round(font.width(short_(b)) * Skin.fine()) + 21; }

	private ItemStack item(Data.Stage s) { return items.computeIfAbsent(s.id, i -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(ICONS.getOrDefault(i, "paper"))))); }

	private static void wire(GuiGraphicsExtractor g, int x, int y, int x2, int y2, int c) {
		g.fill(x - 1, y - 1, Math.max(x, x2) + 2, Math.max(y, y2) + 2, 0x38593A22);
		g.fill(x, y, Math.max(x, x2) + 1, Math.max(y, y2) + 1, c);
	}

	// ---------- details on the right ----------

	private boolean covered(double mx) { return (step != null || stage != null) && mx >= mid; }

	/** The details take the whole right page: the picture of the stage in a round setting, then the text. */
	private void side(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		int x = mid + 17, w = right - 16 - x, c = mid + 4 + (right - mid - 6) / 2;
		Data.Stage s = step != null ? step.stage : stage;
		k.seal(g, c - 32, top + 8);
		g.item(s != null ? item(s) : items.computeIfAbsent("npc", i -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("writable_book")))), c - 8, top + 12);
		int y0 = top + 36;
		if (step != null) stepSide(g, k, x, y0, w, mx, my); else stageSide(g, k, x, y0, w, mx, my);
	}

	private void stageSide(GuiGraphicsExtractor g, Skin k, int x, int y0, int w, int mx, int my) {
		Data.Branch b = data.branch.get(stage.branch);
		float p = pro.part(stage);
		String head0 = cut(stage.name, w); ink(g, head0, x + (w - font.width(head0)) / 2, y0, Skin.onPaper(b.rgb()));
		bar(g, x, y0 + 11, w - 40, p, b.rgb());
		String n = Math.round(p * stage.steps.size()) + "/" + stage.steps.size();
		ink(g, n, x + w - font.width(n), y0 + 10, Skin.INK);
		int y = y0 + 21;
		if (!stage.about.isEmpty()) for (FormattedCharSequence l : font.split(Component.literal(stage.about), w * 4 / 3)) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(Skin.fine(), Skin.fine()); g.text(font, l, 0, 0, Skin.INK_SOFT, false); g.pose().popMatrix(); y += 8; }
		y += 3;
		int start = y, end = bottom - 13;
		List<Object> rows = new ArrayList<>();
		String group = "";
		for (Data.Step s : stage.steps) { if (!s.group.equals(group) && !s.group.isEmpty()) rows.add(group = s.group); rows.add(s); }
		sideMax = Math.max(0, rows.stream().mapToInt(o -> o instanceof String ? 13 : 15).sum() - (end - start));
		sideScroll = Math.clamp(sideScroll, 0, sideMax);
		y -= sideScroll;
		g.enableScissor(x - 4, start, x + w + 6, end);
		for (Object o : rows) {
			if (o instanceof String head) { if (y > start - 13 && y < end) ink(g, cut(head, w), x, y + 3, k.inkAccent()); y += 13; continue; }
			Data.Step s = (Data.Step) o;
			if (y > start - 15 && y < end) {
				boolean hot = mx >= x && mx < x + w && my >= Math.max(y, start) && my < Math.min(y + 14, end), ok = pro.done.contains(s.id), can = pro.open(s);
				if (hot) g.fill(x - 2, y, x + w, y + 14, 0x38A97F55);
				box(g, x, y + 2, ok);
				if (!ok && !can) icon(g, Skin.Icon.LOCK, x + 1, y + 3, 8);
				ink(g, cut(s.title, w - 16), x + 14, y + 3, ok || !can ? Skin.INK_SOFT : Skin.INK);
				hits.add(new Hit(x, Math.max(y, start), w, Math.max(0, Math.min(y + 14, end) - Math.max(y, start)), () -> { step = s; sideScroll = 0; }));
			}
			y += 15;
		}
		g.disableScissor();
		scrollbar(g, x + w + 5, start, end, sideScroll, sideMax);
	}

	private static void box(GuiGraphicsExtractor g, int x, int y, boolean on) {
		g.fill(x, y, x + 10, y + 10, 0xFF8A6248);
		g.fill(x + 1, y + 1, x + 9, y + 9, 0xFF1C1622);
		if (on) Skin.mini(g, Skin.Icon.CHECK, x, y);
	}

	/** "1. Do this. 2. Do that. You get: ..." becomes one line per point. */
	private List<Line> lines(String note, int w, Skin k) {
		List<Line> out = new ArrayList<>();
		for (String part : note.split("(?<=[.!?)]) (?=\\d+\\. )|(?<=[.!?)]) (?=You get:)")) {
			boolean get = part.startsWith("You get:"), point = part.matches("(?s)\\d+\\. .*");
			if (get && !out.isEmpty()) out.add(new Line(FormattedCharSequence.EMPTY, 0, 0));
			boolean first = true;
			for (FormattedCharSequence l : font.split(Component.literal(part), w - 10)) { out.add(new Line(l, get ? k.inkAccent() : Skin.INK, first || !point ? 0 : 10)); first = false; }
		}
		return out;
	}

	private void stepSide(GuiGraphicsExtractor g, Skin k, int x, int y0, int w, int mx, int my) {
		boolean ok = pro.done.contains(step.id), can = pro.open(step), tracker = ok && pro.byTracker(step.id);
		int y = y0;
		for (FormattedCharSequence l : font.split(Component.literal(step.title), w)) { g.text(font, l, x + (w - font.width(l)) / 2, y, k.inkAccent(), false); y += 10; }
		String state = ok ? tracker ? "Done, found by the tracker" : "Done, ticked by you" : can ? "You can do this now" : "Locked: finish the steps below first";
		small(g, state, x + (w - Math.round(font.width(state) * Skin.fine())) / 2, y + 1, Skin.INK_SOFT);
		y += 12;
		int buttons = bottom - 34, start = y, end = buttons - (!Guide.spots(step).isEmpty() && !ok ? 12 : 4);
		g.enableScissor(x - 4, start, x + w + 6, end);
		int yy = y - sideScroll, begin = yy;
		if (step.npc != null) { ink(g, cut("Where: " + step.place, w), x, yy + 2, Skin.INK_SOFT); yy += 13; for (FormattedCharSequence l : font.split(Component.literal(step.where), w)) { g.text(font, l, x, yy, Skin.INK, false); yy += 10; } yy += 4; }
		for (Line l : lines(step.note.isEmpty() ? "No extra tips for this one." : step.note, w, k)) { if (l.color() != 0) g.text(font, l.text(), x + l.indent(), yy + 2, l.color(), false); yy += l.color() == 0 ? 5 : 11; }
		if (Souls.is(step)) yy = souls(g, k, x, yy, w, start, end, mx, my);
		yy = links(g, k, "Needs first", step.needs, x, yy, w, start, end, mx, my);
		List<String> after = new ArrayList<>();
		for (Data.Step s : data.byId.values()) if (s.needs.contains(step.id)) after.add(s.id);
		yy = links(g, k, "Opens up", after, x, yy, w, start, end, mx, my);
		g.disableScissor();
		sideMax = Math.max(0, yy - begin - (end - start));
		sideScroll = Math.clamp(sideScroll, 0, sideMax);
		scrollbar(g, x + w + 5, start, end, sideScroll, sideMax);
		if (!Guide.spots(step).isEmpty() && !ok) small(g, Souls.is(step) ? on(step) ? soulLine() : "Lead me: from soul to soul on a short way round." : !on(step) ? "Track this to see a trail to it." : Guide.here(step, Guide.area(minecraft)) != null ? "Follow the trail!" : "Go to: " + Guide.spots(step).getFirst().island() + ". The petals show you the way there.", x, buttons - 9, Skin.INK_SOFT);
		int half = w / 2 - 2;
		boolean on = step.id.equals(pro.tracked());
		if (Souls.is(step) && !ok && !tracker) {                                  // a soul quest: led from one to the next, and one can be passed over
			int third = (w - 8) / 3;
			button(g, k, x, buttons, on ? third : half, on ? "Stop" : "Lead me", mx, my, () -> { pro.track(step.id); Souls.forget(); Sounds.track(); });
			if (on) button(g, k, x + third + 4, buttons, third, "Skip this", mx, my, () -> { Souls.skip(); Guide.again(); Sounds.page(); });
			button(g, k, on ? x + 2 * third + 8 : x + half + 4, buttons, on ? third : half, on ? "All done" : "I did this", mx, my, () -> { pro.toggle(step.id); Sounds.done(); });
			return;
		}
		if (!ok) button(g, k, x, buttons, half, on ? "Stop tracking" : "Track this", mx, my, () -> { pro.track(step.id); Sounds.track(); });
		if (tracker) return;
		button(g, k, ok ? x : x + half + 4, buttons, ok ? w : half, ok ? "Not done yet" : "I did this", mx, my, () -> { boolean was = pro.done.contains(step.id); int before = pro.rank(); pro.toggle(step.id); if (was) Sounds.undo(); else if (pro.rank() > before) Sounds.rankUp(); else Sounds.done(); });
	}

	private boolean on(Data.Step s) { return s.id.equals(pro.tracked()); }

	private String soulLine() {
		String area = Guide.area(minecraft), to = Souls.where(step, area);
		return !to.isEmpty() ? "Go to: " + to + ". There the trail leads you on." : Souls.target() == null ? "All souls with a place are found. Bring them to Tia!" : "Follow the trail! " + Souls.words(step, minecraft).replaceFirst("^Souls [^:]*: ", "Next: ") + ".";
	}

	/** The checklist: every island of the quest, the souls you still need first and the nearest on top. A click on a row ticks it; the small arrow leads you there. */
	private int souls(GuiGraphicsExtractor g, Skin k, int x, int y, int w, int start, int end, int mx, int my) {
		String area = Guide.area(minecraft);
		double[] me = minecraft.player == null ? new double[3] : new double[]{minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ()};
		for (FormattedCharSequence l : font.split(Component.literal("Easier with: God Potion (faster, jumps higher), Aspect of the End (teleports you), Grappling Hook."), w)) { g.text(font, l, x, y + 4, Skin.INK_SOFT, false); y += 10; }
		y += 4;
		for (Souls.Isle isle : Souls.of(step)) {
			boolean here = Souls.where(step, area).isEmpty() && isle.areas.stream().anyMatch(area::equalsIgnoreCase);
			String n = Souls.found(isle.all) + "/" + isle.all.size();
			ink(g, isle.name, x, y + 7, k.inkAccent()); ink(g, n, x + w - font.width(n), y + 7, k.inkAccent());
			y += 18;
			List<Souls.Soul> rows = new ArrayList<>(isle.all);
			rows.sort(java.util.Comparator.comparing(Souls::has).thenComparingDouble(s -> !here || s.at() == null ? 0 : Math.hypot(Math.hypot(s.at()[0] - me[0], s.at()[2] - me[2]), s.at()[1] - me[1])));
			for (Souls.Soul s : rows) {
				if (s.at() == null) {                                                 // told in words: as many lines as it needs
					List<FormattedCharSequence> text = font.split(Component.literal(s.name()), w - 16);
					int h = text.size() * 10 + 4;
					if (y + h > start && y < end) {
						row(g, x, y, w, h, start, end, mx, my, s);
						for (int i = 0; i < text.size(); i++) g.text(font, text.get(i), x + 14, y + 3 + i * 10, Souls.has(s) ? Skin.INK_SOFT : Skin.INK, false);
					}
					y += h;
					continue;
				}
				if (y + 14 > start && y < end) {
					String at = (int) s.at()[0] + ", " + (int) s.at()[1] + ", " + (int) s.at()[2];
					int wide = Math.round(font.width(at) * Skin.fine()), ax = x + w - 13;
					row(g, x, y, w, 14, start, end, mx, my, s);
					ink(g, cut(s.name(), w - 16 - wide - 20), x + 14, y + 3, Souls.has(s) ? Skin.INK_SOFT : Skin.INK);
					small(g, at, ax - 5 - wide, y + 4, Skin.INK_SOFT);
					if (!Souls.has(s)) {
						boolean aim = s == Souls.target() && on(step);
						ink(g, "\u00BB", ax + 3, y + 3, aim ? k.inkAccent() : Skin.INK_SOFT);
						int top0 = Math.max(y, start);
						hits.add(new Hit(ax - 2, top0, 15, Math.max(0, Math.min(y + 14, end) - top0), () -> { if (!on(step)) pro.track(step.id); Souls.pick(step, s, Guide.area(minecraft)); Guide.again(); Sounds.track(); }));
					}
				}
				y += 14;
			}
		}
		return y;
	}
	private void row(GuiGraphicsExtractor g, int x, int y, int w, int h, int start, int end, int mx, int my, Souls.Soul s) {
		int top0 = Math.max(y, start), low = Math.min(y + h, end);
		if (mx >= x && mx < x + w && my >= top0 && my < low) g.fill(x - 2, y, x + w, y + h, 0x38A97F55);
		box(g, x, y + 2, Souls.has(s));
		hits.add(new Hit(x, top0, w, Math.max(0, low - top0), () -> { boolean had = Souls.has(s); pro.toggleSoul(s.key()); if (had) Sounds.undo(); else Sounds.done(); Guide.again(); }));
		if (s.at() != null) testNames.put("soul " + s.key(), new int[]{x + 40, y + 7});
	}

	private int links(GuiGraphicsExtractor g, Skin k, String head, List<String> ids, int x, int y, int w, int start, int end, int mx, int my) {
		if (ids.isEmpty()) return y;
		ink(g, head, x, y + 7, k.inkAccent());
		y += 18;
		for (String id : ids) {
			Data.Step s = data.byId.get(id);
			if (s == null) continue;
			boolean vis = y + 14 > start && y < end;
			if (vis) {
				if (mx >= x && mx < x + w && my >= Math.max(y, start) && my < Math.min(y + 14, end)) g.fill(x - 2, y, x + w, y + 14, 0x38A97F55);
				box(g, x, y + 2, pro.done.contains(id));
				ink(g, cut(s.title, w - 16), x + 14, y + 3, Skin.INK);
				hits.add(new Hit(x, Math.max(y, start), w, Math.max(0, Math.min(y + 14, end) - Math.max(y, start)), () -> pick(s)));
			}
			y += 15;
		}
		return y;
	}

	private void button(GuiGraphicsExtractor g, Skin k, int x, int y, int w, String t, int mx, int my, Runnable click) { button(g, k, x, y, w, 20, t, mx, my, click); }
	private void button(GuiGraphicsExtractor g, Skin k, int x, int y, int w, int h, String t, int mx, int my, Runnable click) {
		k.button(g, x, y, w, h, mx >= x && my >= y && mx < x + w && my < y + h);
		if (h < 20 && font.width(t) > w - 14) small(g, t, x + (w - Math.round(font.width(t) * Skin.fine())) / 2, y + (h - 5) / 2, k.text);
		else text(g, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2, k.text);
		hits.add(new Hit(x, y, w, h, click));
		testNames.put(t, new int[]{x + w / 2, y + h / 2});
	}
	/** For the automatic tests: where a button is. */
	private final java.util.Map<String, int[]> testNames = new java.util.HashMap<>();
	public String testStep() { return step == null ? "" : step.id; }
	public String testFound() { for (Object o : rows()) if (o instanceof Data.Step s) return s.id; return ""; }
	public int[] testButton(String name) { return testNames.get(name); }

	/** Shows a step and moves the tree so that its stage can be seen left of the details. */
	private void pick(Data.Step s) {
		Sounds.page();
		step = lastStep = s; stage = s.stage; lastStage = null; sideScroll = 0;
		aim(s);
	}
	private void aim(Data.Step s) {
		Tree.Spot at = tree().find(s);
		if (at != null) tree.go(at.x + (wide ? 123 / .28f : 0), at.y, .28f);
	}

	// ---------- mouse and keys ----------

	/** What you pressed on. It only counts when you let go without dragging. */
	private Hit pressed;
	private double moved;

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (search.isFocused() && !search.isMouseOver(e.x(), e.y())) { search.setFocused(false); setFocused(null); }
		if (super.mouseClicked(e, doubled)) return true;
		boolean tree = (wide || e.x() > mid && e.x() < right) && !covered(e.x());
		pressed = null; moved = 0;
		for (Hit h : hits.reversed()) if (h.has(e.x(), e.y())) { if (tree) { pressed = h; break; } net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(minecraft.getSoundManager()); h.click().run(); return true; }
		return dragging = tree;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		Hit h = pressed;
		pressed = null; dragging = false;
		if (h != null && moved < 4 && h.has(e.x(), e.y())) { net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(minecraft.getSoundManager()); h.click().run(); return true; }
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging) return super.mouseDragged(e, dx, dy);
		moved += Math.abs(dx) + Math.abs(dy);
		if (pressed != null && moved < 4) return true;                   // a tiny wobble is still a click
		tree().drag(dx, dy);
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (wide && search.isFocused() && !query().isEmpty() && mx >= 98 && mx < 98 + DROP_W && my < 25 + DROP * 12 + 6) { listScroll = Math.clamp(listScroll - (int) (dy * 24), 0, listMax); return true; }
		if (!wide && mx < mid) { listScroll = Math.clamp(listScroll - (int) (dy * 24), 0, listMax); return true; }
		if (covered(mx)) { sideScroll = Math.clamp(sideScroll - (int) (dy * 24), 0, sideMax); return true; }
		tree().scroll(mx, my, dy);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (search.isFocused() && e.key() != InputConstants.KEY_ESCAPE) { search.keyPressed(e); return true; }
		if (e.key() == InputConstants.KEY_J || minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
		return super.keyPressed(e);
	}

	@Override public boolean isPauseScreen() { return false; }
}
