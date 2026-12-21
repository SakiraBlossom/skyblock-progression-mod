package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Our item description box. The crest on top shows what kind of item it is, the corners belong to its family (dragon, ender, sea ...),
 * and every rarity adds something: corners, a crest, a second crest, side pieces, a moving frame, sparkles.
 * Inside, stats get icons, and abilities and enchantments get their own sections. The box, ornaments included, never leaves the screen.
 */
final class ItemTip {
	private static final Identifier TEX = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/tips.png");
	private static final int LINE = 10, HEAD = 29, PAD = 10;
	/** Room for the art outside the box, from "no rarity" to divine. */
	private static final int[] TOPS = {4, 5, 6, 13, 20, 26, 31, 31}, SIDES = {4, 5, 5, 11, 15, 20, 20, 20}, BOTTOMS = {4, 5, 6, 11, 14, 19, 20, 20};
	/** Art style of every family, see deco_*.png. */
	private static final String[] STYLE = {"gold", "gold", "wing", "dragon", "wither", "ender", "spider", "undead", "flame", "ice", "sea", "farm", "leaf", "gem", "gold", "rift", "flower"};
	private static final Pattern STAT = Pattern.compile("^([A-Z][A-Za-z' ]{2,24}): ([+-]?[\\d,.]+[%kKmM]?s?)(?: .*)?$");
	private static final Pattern ENCHANTS = Pattern.compile("^[A-Z][A-Za-z' -]{2,28} (?:[IVX]{1,5}|\\d{1,2})(?:,.*)?$");

	/** Order of the crests in tips.png. */
	private enum Kind {
		PLAIN(""), SWORD("SWORD|LONGSWORD|DAGGER|DEPLOYABLE"), BOW("BOW|ARROW"), STAFF("WAND|STAFF"), ARMOR("HELMET|CHESTPLATE|LEGGINGS|BOOTS"), CHARM("ACCESSORY|HATCESSORY|NECKLACE|CLOAK|BELT|GLOVES|BRACELET"),
		TOOL("PICKAXE|DRILL|AXE|SHOVEL|HOE|GAUNTLET|SHEARS|CHISEL|VACUUM"), PET("PET ITEM"), POTION("POTION|CONSUMABLE"), BOOK("ENCHANTED BOOK|BOOK"), ROD("FISHING ROD|FISHING WEAPON"), CUBE("MINION|BLOCK|FURNITURE");
		final Pattern words;
		Kind(String w) { words = w.isEmpty() ? null : Pattern.compile("\\b(?:" + w + ")\\b"); }
	}

	/** Order of the corners in tips.png; the first three have no family and take the rarity's color. */
	private enum Family {
		TIP(0, ""), FILIGREE(0, ""), WING(0, ""),
		DRAGON(0xC98A3A, "Dragon|Aurora|Superior|Drake|Wise Blood"), WITHER(0x7D8696, "Wither|Hyperion|Valkyrie|Scylla|Astraea|Necron|Storm|Goldor|Maxor|Necromancer|Skeleton Master"), ENDER(0xA05CF0, "End|Ender|Void|Enderman|Judgement|Juju|Terminator|Atomsplit|Gyrokinetic"),
		SPIDER(0xC9C4D2, "Spider|Tarantula|Arachne|Silk|Scorpion|Recluse|Mosquito|Fang"), UNDEAD(0xA8C080, "Zombie|Revenant|Undead|Reaper|Bone|Skeleton|Ghoul|Rotten|Axe of the Shredded"), FLAME(0xFF7A2E, "Fire|Flame|Blaze|Inferno|Lava|Magma|Crimson|Ember|Kuudra|Fervor|Hollow|Volcan|Pyro|Ragnarock"),
		ICE(0x8FD6FF, "Ice|Frost|Frozen|Glacite|Snow|Yeti|Glacial|Cold|Winter|Jerry"), SEA(0x4FC4D6, "Sea|Fish|Sponge|Shark|Water|Prismarine|Angler|Diver|Squid|Guardian|Sinker|Trophy|Aqua|Bait|Coral"),
		FARM(0xF0C64A, "Farm|Wheat|Carrot|Potato|Melon|Pumpkin|Cactus|Cocoa|Mushroom|Sugar|Nether Wart|Harvest|Crop|Garden|Rancher|Squash|Fermento|Cropie|Hoe"), LEAF(0x7FC865, "Oak|Birch|Spruce|Jungle|Acacia|Wood|Forest|Treecapitator|Leaf|Park|Galatea|Fig|Mangrove|Sapling|Log"),
		GEM(0x4AD0B0, "Mithril|Titanium|Gemstone|Ruby|Jade|Amber|Topaz|Jasper|Opal|Sapphire|Amethyst|Diamond|Emerald|Lapis|Divan|Drill|Miner|Goblin|Dwarven|Sorrow|Crystal"), COIN(0xF2B92E, "Midas|Gold|Coin|Treasure|Golden|Money|Scarf|Talisman of Coins"),
		RIFT(0xC04CF0, "Rift|Vampire|Mote|Timecharm|Blood|Wizard|Berberis|Anti|Living Metal"), FLOWER(0xFF9EC4, "Flower|Rose|Petal|Blossom|Spring|Heart|Love|Bunny|Rabbit|Chocolate|Fairy");
		final int color;
		final Pattern words;
		Family(int color, String w) { this.color = color; words = w.isEmpty() ? null : Pattern.compile("\\b(?:" + w + ")\\w{0,2}\\b"); }
	}

	/** Stat name -> icon in tips.png. */
	private static final String[][] ICONS = {{"Damage", "Gear Score", "Breaking Power"}, {"Strength", "Ferocity"}, {"Crit Chance"}, {"Crit Damage"}, {"Health", "Vitality", "Health Regen", "Mending"}, {"Defense", "True Defense"}, {"Speed", "Bonus Attack Speed", "Attack Speed"},
		{"Intelligence", "Ability Damage", "Mana Cost", "Mana Regen", "Overflow"}, {"Sea Creature Chance", "Fishing Speed", "Trophy Fish Chance"}, {"Magic Find", "Pet Luck"}, {"Mining Speed", "Pristine", "Sweep"}, {"Mining Fortune", "Farming Fortune", "Foraging Fortune", "Mining Spread"}, {"Heat Resistance", "Cold Resistance", "Soulflow Cost"},
		{"Coins", "Cost", "Price", "Sell Price"}, {"Mining Wisdom", "Combat Wisdom", "Farming Wisdom", "Fishing Wisdom", "Foraging Wisdom", "Cooldown", "Rift Time"}};

	private static final int NONE = 0, CARD = 1, MAGIC = 2;
	/** One line inside the box. part: 1 = first line of a section, 2 = last, 3 = both. */
	private record Row(FormattedCharSequence left, FormattedCharSequence right, int icon, int icon2, int section, int part, int height) {}

	private ItemStack stack = ItemStack.EMPTY, scrolled = ItemStack.EMPTY;
	private List<Component> text = List.of();
	private int mx, my, scroll = 0, hidden = 0;

	void show(ItemStack st, List<Component> lines, int mouseX, int mouseY) { stack = st; text = lines; mx = mouseX; my = mouseY; }
	void clear() { stack = ItemStack.EMPTY; }
	boolean canScroll() { return !stack.isEmpty() && hidden > 0; }
	void scroll(double by) { scroll = Math.clamp(scroll - (int) Math.signum(by) * 2, 0, hidden); }

	private static String plain(Component c) { return c.getString().replaceAll("\u00A7.", ""); }
	private static int icon(String stat) { for (int i = 0; i < ICONS.length; i++) for (String s : ICONS[i]) if (s.equals(stat)) return i; return 15; }

	// ---------- text into sections ----------

	private static List<Row> rows(Font font, List<Component> body, int inner) {
		List<Row> out = new ArrayList<>();
		List<Component> group = new ArrayList<>();
		for (int i = 0; i <= body.size(); i++) {
			boolean end = i == body.size(), blank = !end && plain(body.get(i)).isBlank();
			// an ability starts its own section even without an empty line before it
			boolean ability = !end && !blank && !group.isEmpty() && plain(body.get(i)).matches("(?:Ability|Item Ability|Full Set Bonus|Tiered Bonus|Piece Bonus): .*");
			if ((end || blank || ability) && !group.isEmpty()) {
				if (!out.isEmpty()) out.add(new Row(null, null, -1, -1, NONE, 0, 4));
				section(font, group, inner, out);
				group.clear();
			}
			if (!end && !blank) group.add(body.get(i));
		}
		return out;
	}

	private static void section(Font font, List<Component> g, int inner, List<Row> out) {
		String first = plain(g.getFirst()).trim();
		boolean stats = g.stream().allMatch(c -> STAT.matcher(plain(c).trim()).matches());
		if (stats) {
			boolean two = g.size() >= 4 && g.stream().allMatch(c -> font.width(c) <= inner / 2 - 14);
			int half = two ? (g.size() + 1) / 2 : g.size();
			for (int i = 0; i < half; i++) {
				Component r = two && i + half < g.size() ? g.get(i + half) : null;
				List<FormattedCharSequence> l = font.split(g.get(i), inner - 12);
				out.add(new Row(l.getFirst(), r == null ? null : r.getVisualOrderText(), iconOf(g.get(i)), r == null ? -1 : iconOf(r), NONE, 0, LINE + 1));
				for (int n = 1; n < l.size(); n++) out.add(new Row(l.get(n), null, -2, -1, NONE, 0, LINE));
			}
			return;
		}
		int kind = first.matches("(?:Ability|Item Ability|Full Set Bonus|Tiered Bonus|Piece Bonus): .*") ? CARD : ENCHANTS.matcher(first).matches() ? MAGIC : NONE;
		List<Row> mine = new ArrayList<>();
		int w = kind == NONE ? inner : inner - 10;
		for (Component c : g) {
			Matcher m = STAT.matcher(plain(c).trim());
			int ic = kind == CARD && m.matches() && icon(m.group(1)) != 15 ? icon(m.group(1)) : -1;
			for (FormattedCharSequence l : font.split(c, ic >= 0 ? w - 12 : w)) { mine.add(new Row(l, null, ic, -1, kind, 0, LINE)); if (ic >= 0) ic = -2; }
		}
		for (int i = 0; i < mine.size(); i++) {
			Row r = mine.get(i);
			int part = kind == NONE ? 0 : (i == 0 ? 1 : 0) | (i == mine.size() - 1 ? 2 : 0);
			out.add(new Row(r.left(), null, r.icon(), -1, kind, part, r.height() + (part == 0 ? 0 : part == 3 ? 6 : 3)));
		}
	}

	private static int iconOf(Component c) { Matcher m = STAT.matcher(plain(c).trim()); return m.matches() ? icon(m.group(1)) : 15; }

	// ---------- what the item is ----------

	private Kind kind(String type, String name) {
		if (name.startsWith("[Lvl ")) return Kind.PET;
		if (name.contains("Minion")) return Kind.CUBE;
		for (Kind k : Kind.values()) if (k.words != null && (k.words.matcher(type).find() || (k == Kind.BOOK || k == Kind.POTION) && name.toUpperCase(Locale.ROOT).contains(k.name()))) return k;
		return Kind.PLAIN;
	}

	private Family family(String name, Rarity r) {
		for (Family f : Family.values()) if (f.words != null && f.words.matcher(name).find()) return f;
		return r == null || r.ordinal() < Rarity.RARE.ordinal() ? Family.TIP : r.ordinal() < Rarity.LEGENDARY.ordinal() ? Family.FILIGREE : Family.WING;
	}

	/** "LEGENDARY DUNGEON SWORD" -> "DUNGEON SWORD". */
	private String type() {
		for (Component c : text.reversed()) {
			String s = plain(c).trim();
			Rarity r = Rarity.of(List.of(s));
			if (r != null) return s.replaceAll("^\\S (?=[A-Z]{4})|(?<=[A-Z]) \\S$", "").replace(r.name().replace('_', ' '), "").trim();
		}
		return "";
	}

	// ---------- drawing ----------

	void draw(GuiGraphicsExtractor g, Font font) {
		if (stack.isEmpty() || text.isEmpty()) return;
		if (!ItemStack.isSameItemSameComponents(stack, scrolled)) { scrolled = stack.copy(); scroll = 0; }
		Rarity r = Items.rarity(stack);
		int tier = r == null ? -1 : Math.min(r.ordinal(), 6);
		String name = Items.name(stack), type = type();
		Kind kind = kind(type, name);
		Family fam = family(name, r);
		int color = r == null ? Skin.now().accent & 0xFFFFFF : r.color, deco = fam.color == 0 ? color : fam.color;

		List<Component> body = new ArrayList<>(text.subList(1, text.size()));
		if (r != null) for (int i = body.size() - 1; i >= 0; i--) if (Rarity.of(List.of(plain(body.get(i)))) != null) { body.remove(i); break; }
		while (!body.isEmpty() && plain(body.getLast()).isBlank()) body.removeLast();
		String under = r == null ? "" : r.label + (type.isEmpty() ? "" : " " + type.toLowerCase(Locale.ROOT));

		final int TOP = TOPS[tier + 1], SIDE = SIDES[tier + 1], BOTTOM = BOTTOMS[tier + 1];
		String style = STYLE[fam.ordinal()];
		int sw = g.guiWidth() - 8 - 2 * SIDE, inset = tier >= Rarity.EPIC.ordinal() ? 4 : 0, sh = g.guiHeight() - 8 - TOP - BOTTOM - inset;
		int want = Math.max(tier >= Rarity.EPIC.ordinal() ? 150 : 110, Math.max(font.width(text.getFirst()), font.width(under)) + 26);
		for (Component c : body) want = Math.max(want, font.width(c) + 12);
		// The letters always keep their size. A long text first makes the box taller, then wider, then it gets columns side by side.
		int most = sw - 2 * PAD, inner = 0, h = 0;
		int[] cut = null;
		List<Row> rows = List.of();
		for (int wide : new int[]{230, 320}) {
			inner = Math.max(90, Math.min(Math.min(want, wide), most));
			rows = rows(font, body, inner);
			h = HEAD + (rows.isEmpty() ? 6 : 14 + height(rows, 0, rows.size()));
			if (h <= sh) { cut = new int[]{0, rows.size()}; break; }
		}
		for (int n = 2; cut == null && n <= 4; n++) {
			inner = Math.min(Math.min(want, 230), (most - (n - 1) * GAP) / n);
			if (inner < 118) break;
			rows = rows(font, body, inner);
			cut = columns(rows, n, sh - HEAD - 14);
		}
		// Still too long, even with columns? Show what fits and scroll with the mouse wheel.
		hidden = 0;
		if (cut == null) {
			inner = Math.max(90, Math.min(Math.min(want, 320), most));
			rows = rows(font, body, inner);
			int room = sh - HEAD - 26, to = rows.size(), sum = 0;
			hidden = rows.size();
			for (int i = rows.size() - 1; i >= 0 && sum + rows.get(i).height() <= room; i--) { sum += rows.get(i).height(); hidden = i; }
			scroll = Math.clamp(scroll, 0, hidden);
			sum = 0;
			to = scroll;
			while (to < rows.size() && sum + rows.get(to).height() <= room) sum += rows.get(to++).height();
			cut = new int[]{scroll, to};
			h = HEAD + 26 + room;
		} else {
			scroll = 0;
			int tall = 0;
			for (int c = 0; c + 1 < cut.length; c++) tall = Math.max(tall, height(rows, cut[c], cut[c + 1]));
			h = HEAD + (rows.isEmpty() ? 6 : 14 + tall);
		}
		int cols = cut.length - 1, w = cols * inner + (cols - 1) * GAP + 2 * PAD, rw = w, rh = h + inset;
		int x = mx + 14 + SIDE + rw <= g.guiWidth() - 4 - SIDE ? mx + 14 + SIDE : mx - 14 - SIDE - rw;
		x = Math.clamp(x, 4 + SIDE, Math.max(4 + SIDE, g.guiWidth() - 4 - SIDE - rw));
		int y = Math.clamp(my - 14, 4 + TOP, Math.max(4 + TOP, g.guiHeight() - 4 - BOTTOM - rh));

		g.nextStratum();
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		box(g, rw, rh, HEAD + inset, tier, color, deco, style);
		g.pose().pushMatrix();
		g.pose().translate(0, inset);                                    // room for the ornament in the middle

		// header: item in its rarity slot, name, kind
		g.fill(8, 7, 26, 25, 0x90000000);
		if (r != null) r.slot(g, 9, 8);
		g.item(stack, 9, 8);
		boolean two = !under.isEmpty();
		g.text(font, font.split(text.getFirst(), w - 2 * PAD - 22).getFirst(), 31, two ? 7 : 12, 0xFFFFFFFF, true);
		if (two) g.text(font, under, 31, 18, 0xFF000000 | Skin.mix(color, 0xFFFFFF, .3f), false);

		int ty = HEAD + 6;
		for (int c = 0; c < cols; c++) {
			g.pose().pushMatrix();
			g.pose().translate(c * (inner + GAP), 0);
			int yy = ty, i = cut[c];
			while (cols > 1 && i < cut[c + 1] && blank(rows.get(i))) i++;
			for (; i < cut[c + 1]; i++) { row(g, font, rows.get(i), yy, inner + 2 * PAD, inner, deco); yy += rows.get(i).height(); }
			if (c > 0) g.fill(PAD - GAP / 2 - 1, ty, PAD - GAP / 2, h - 10, 0x50000000 | Skin.mix(color, 0xFFFFFF, .2f));
			g.pose().popMatrix();
		}
		if (hidden > 0) {
			String t = scroll < hidden ? "Scroll for more" : "That's all";
			g.text(font, t, (w - font.width(t)) / 2, h - 14, 0xFFB9AFC4, false);
			int track = h - HEAD - 12, bar = Math.max(8, track * (cut[1] - scroll) / rows.size());
			g.fill(w - 6, HEAD + 5, w - 5, HEAD + 5 + track, 0x50FFFFFF);
			g.fill(w - 6, HEAD + 5 + (track - bar) * scroll / hidden, w - 5, HEAD + 5 + (track - bar) * scroll / hidden + bar, 0xFF000000 | color);
		}
		g.pose().popMatrix();
		ornaments(g, rw, rh, tier, color, kind, fam, style);
		g.pose().popMatrix();
	}

	private static final int GAP = 18;
	private static boolean blank(Row r) { return r.left() == null && r.height() == 4; }
	private static int height(List<Row> rows, int from, int to) { int n = 0; for (int i = from; i < to; i++) n += rows.get(i).height(); return n; }

	/** Where every column starts: as even as possible, and sections stay together when they can. Null if it doesn't fit. */
	private static int[] columns(List<Row> rows, int n, int room) {
		for (int loose = 0; loose < 2; loose++)
			for (int tall = height(rows, 0, rows.size()) / n; tall <= room; tall += 5) {
				int[] cut = new int[n + 1];
				int i = 0;
				for (int c = 0; c < n; c++) {
					cut[c] = i;
					int used = 0;
					while (i < rows.size()) {
						int e = i;
						if (loose == 0) while (e < rows.size() && !blank(rows.get(e))) e++;
						e = Math.max(i + 1, e);
						int part = height(rows, i, e);
						if (used + part > tall) break;
						used += part;
						i = e;
					}
				}
				if (i >= rows.size()) { cut[n] = rows.size(); return cut; }
			}
		return null;
	}

	private static void row(GuiGraphicsExtractor g, Font font, Row r, int y, int w, int inner, int deco) {
		if (r.section() != NONE) {
			int c = r.section() == CARD ? Skin.mix(deco, 0xFFFFFF, .15f) : 0x8F6BF0;
			int a = y - ((r.part() & 1) != 0 ? 0 : 1), b = y + r.height();
			g.fill(PAD - 3, a, w - PAD + 3, b, 0xFF000000 | Skin.mix(c, 0x0E0A14, .86f));
			g.fill(PAD - 3, a, PAD - 1, b, 0xFF000000 | c);
			if ((r.part() & 1) != 0) { g.fill(PAD - 1, a, w - PAD + 3, a + 1, 0x60000000 | c); if (r.section() == CARD) g.fillGradient(PAD - 1, a + 1, w - PAD + 3, a + 12, 0x50000000 | c, 0x00000000 | c); }
			if ((r.part() & 2) != 0) g.fill(PAD - 1, b - 1, w - PAD + 3, b, 0x60000000 | c);
		}
		if (r.left() == null) return;
		int ty = y + ((r.part() & 1) != 0 ? 3 : 1), tx = PAD + (r.section() == NONE ? 0 : 4);
		if (r.icon() >= 0) stat(g, r.icon(), tx, ty);
		g.text(font, r.left(), r.icon() == -1 ? tx : tx + 12, ty, 0xFFFFFFFF, true);
		if (r.right() != null) { stat(g, r.icon2(), tx + inner / 2, ty); g.text(font, r.right(), tx + inner / 2 + 12, ty, 0xFFFFFFFF, true); }
	}

	private static void stat(GuiGraphicsExtractor g, int i, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, TEX, x, y, i * 16, 232, 8, 8, 16, 16, 256, 256); }

	private static void box(GuiGraphicsExtractor g, int w, int h, int head, int tier, int color, int deco, String style) {
		long now = System.currentTimeMillis();
		// soft glow around the best items
		if (tier >= Rarity.MYTHIC.ordinal()) { int al = 40 + (int) (22 * Math.sin(now / 380.0)); g.outline(-3, -3, w + 6, h + 6, al << 24 | color); g.outline(-2, -2, w + 4, h + 4, al * 2 << 24 | color); }
		g.fill(1, -1, w - 1, h + 1, 0xFF0B0810); g.fill(-1, 1, w + 1, h - 1, 0xFF0B0810); g.fill(0, 0, w, h, 0xFF0B0810);
		int in = 0xF8000000 | Skin.mix(color, 0x120D18, .93f);
		g.fill(1, 1, w - 1, h - 1, in);
		g.fillGradient(3, 3, w - 3, Math.min(h - 3, head + 34), 0x48000000 | deco, deco);
		g.fillGradient(3, Math.max(3, h - 26), w - 3, h - 3, color, 0x20000000 | color);
		// painted landscape: behind the header from epic on, along the bottom from legendary on
		if (tier >= Rarity.EPIC.ordinal()) { g.enableScissor(3, 3, w - 3, head + 4); Skin.land(g, style, 3, head - 26, w - 6, false, 0xFFFFFFFF); g.disableScissor(); g.fill(3, 3, w - 3, head + 4, 0x70100A16); }
		if (tier >= Rarity.LEGENDARY.ordinal()) Skin.land(g, style, 3, h - 23, w - 6, true, 0xFF8C8494);
		// frame: still for common items, with running light from legendary on
		metal(g, w, h, tier < Rarity.UNCOMMON.ordinal() ? 0 : tier < Rarity.EPIC.ordinal() ? 1 : tier < Rarity.MYTHIC.ordinal() ? 2 : 3, tier < 0 ? Skin.mix(color, 0x9A90A6, .5f) : color);
		if (tier >= Rarity.LEGENDARY.ordinal()) frame(g, w, h, color, tier >= Rarity.MYTHIC.ordinal() ? Skin.mix(deco, 0xFFFFFF, .5f) : 0xFFF6D0, now);
		// line under the header, fading out to both sides
		int mid = w / 2;
		for (int i = 0; i < mid - 6; i += 4) { int al = 255 - 215 * i / mid; g.fill(mid + i, head, mid + i + 4, head + 1, al << 24 | color); g.fill(mid - i - 4, head, mid - i, head + 1, al << 24 | color); }
		if (tier >= Rarity.MYTHIC.ordinal()) for (int i = 0; i < 12; i++) {         // slow rising sparkles
			double t = (now / 5200.0 + i * .618) % 1, k = Math.sin(t * Math.PI);
			int px = 6 + (int) ((i * 73 + 17) % Math.max(1, w - 12) + 3 * Math.sin(now / 600.0 + i)), py = (int) (h - 6 - t * (h - 12)), c = (int) (150 * k) << 24 | (i % 3 == 0 ? 0xFFFFFF : Skin.mix(color, 0xFFFFFF, .4f));
			g.fill(px, py, px + 1, py + 1, c);
			if (i % 4 == 0) { int s = (int) (70 * k) << 24 | 0xFFFFFF; g.fill(px - 1, py, px, py + 1, s); g.fill(px + 1, py, px + 2, py + 1, s); g.fill(px, py - 1, px + 1, py, s); g.fill(px, py + 1, px + 1, py + 2, s); }
		}
	}

	private static final Identifier FRAMES = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/tipframe.png");
	/** Metal frame in the color of the rarity: 0 plain, 1 double, 2 twisted, 3 with jewels. */
	private static void metal(GuiGraphicsExtractor g, int w, int h, int kind, int color) {
		int x0 = -2, y0 = -2, W = w + 4, H = h + 4, c = 10, u = kind * 64, rgb = 0xFF000000 | Skin.mix(color, 0xFFFFFF, .14f);
		for (int i = 0; i < 4; i++) edge(g, i % 2 == 0 ? x0 : x0 + W - c, i < 2 ? y0 : y0 + H - c, u + (i % 2 == 0 ? 0 : 44), i < 2 ? 0 : 44, c, c, rgb);
		for (int x = c; x < W - c; x += 12) { int n = Math.min(12, W - c - x); edge(g, x0 + x, y0, u + 20, 0, n, 5, rgb); edge(g, x0 + x, y0 + H - 5, u + 20, 54, n, 5, rgb); }
		for (int y = c; y < H - c; y += 12) { int n = Math.min(12, H - c - y); edge(g, x0, y0 + y, u, 20, 5, n, rgb); edge(g, x0 + W - 5, y0 + y, u + 54, 20, 5, n, rgb); }
	}
	private static void edge(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, int rgb) { g.blit(RenderPipelines.GUI_TEXTURED, FRAMES, x, y, u, v, w, h, w * 2, h * 2, 256, 64, rgb); }

	private static void frame(GuiGraphicsExtractor g, int w, int h, int color, int light, long now) {
		int fw = w - 2, fh = h - 2, all = 2 * (fw + fh);
		double at = now / 16.0;
		for (int p = 0; p < all; p += 4) {
			double wave = Math.pow(Math.max(0, Math.cos((p - at) * 2 * Math.PI * 2 / all)), 10);
			int c = (int) (190 * wave) << 24 | light & 0xFFFFFF;
			if (wave < .03) continue;
			if (p < fw) g.fill(1 + p, 1, 1 + Math.min(fw, p + 4), 2, c);
			else if (p < fw + fh) g.fill(w - 2, 1 + p - fw, w - 1, 1 + Math.min(fh, p - fw + 4), c);
			else if (p < 2 * fw + fh) { int q = p - fw - fh; g.fill(w - 1 - Math.min(fw, q + 4), h - 2, w - 1 - q, h - 1, c); }
			else { int q = p - 2 * fw - fh; g.fill(1, h - 1 - Math.min(fh, q + 4), 2, h - 1 - q, c); }
		}
	}

	private static void part(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, boolean fx, boolean fy, int rgb) {
		g.blit(RenderPipelines.GUI_TEXTURED, TEX, x, y, fx ? u + w : u, fy ? v + h : v, w / 2, h / 2, fx ? -w : w, fy ? -h : h, 256, 256, 0xFF000000 | rgb);
	}

	private static void ornaments(GuiGraphicsExtractor g, int w, int h, int tier, int color, Kind kind, Family f, String style) {
		int metal = Skin.mix(color, 0xFFFFFF, .18f), tint = f.color == 0 ? metal : 0xFFFFFF, u = f.ordinal() % 8 * 32, v = f.ordinal() / 8 * 32, o = f == Family.TIP ? 2 : 4;
		if (tier == 0 || tier == 1) {                                    // common and uncommon: small corners
			part(g, -o, -o, u, v, 32, 32, false, false, tint);
			part(g, w - 16 + o, h - 16 + o, u, v, 32, 32, true, true, tint);
			if (tier == 1) { part(g, w - 16 + o, -o, u, v, 32, 32, true, false, tint); part(g, -o, h - 16 + o, u, v, 32, 32, false, true, tint); }
		}
		if (tier >= 2) {                                                 // rare and better: the art of the family grows out of the box
			int e = tier - 2;
			Skin.lift = 4;
			Skin.garnish(g, style, 0, 0, w, h, new int[]{0, 1, 2, 2, 2}[e], new int[]{-1, 0, 1, 2, 2}[e], new int[]{-1, 0, 1, 2, 2}[e], e >= 2, e >= 3);
			Skin.lift = 0;
			if (e >= 3) Skin.glints(g, 0, 0, w, h, color);
		}
		if (tier >= Rarity.EPIC.ordinal()) part(g, w / 2 - 16, -14, kind.ordinal() % 4 * 64, 96 + kind.ordinal() / 4 * 32, 64, 32, false, false, metal);
	}
}
