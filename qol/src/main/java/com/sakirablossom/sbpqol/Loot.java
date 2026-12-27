package com.sakirablossom.sbpqol;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The reward chests after a dungeon boss (SakiraBlossom's wish): what is in one, minus what it costs. Your game only learns what is inside when you open a
 * chest (looking costs nothing), so the menu shows the profit, and from then on it also stands over that chest, with a crown on the best one so far.
 * The prices are the ones of the item tips. Nothing is opened or bought by the mod.
 */
public final class Loot {
	private Loot() {}

	private static final Pattern TITLE = Pattern.compile("^(Wood|Gold|Diamond|Emerald|Obsidian|Bedrock)(?: Chest)?$"), COST = Pattern.compile("^([\\d,]+) Coins$"),
		ESSENCE = Pattern.compile("^([A-Za-z]+) Essence(?: x([\\d,]+))?$"), SHARD = Pattern.compile("^([A-Za-z' -]+) Shard(?: x([\\d,]+))?$");
	private static final Map<String, Integer> COLORS = Map.of("Wood", 0xFFD0A06A, "Gold", 0xFFFFC83A, "Diamond", 0xFF6FE8F2, "Emerald", 0xFF4FE07A, "Obsidian", 0xFFB48AF0, "Bedrock", 0xFFB8B8C0);

	/** What a chest holds is worth, what it costs, and how many things in it have no price. */
	record Value(double worth, double cost, int unknown) { double profit() { return worth - cost; } }
	private record Seen(Vec3 at, Value value) {}
	private static final Map<String, Seen> SEEN = new LinkedHashMap<>();
	private static ClientLevel level;
	/** What you last clicked on in the world: that is the chest whose menu opens next. */
	private static Vec3 clicked;
	private static Value open;
	private static String openName = "";
	/** For the tests: where the chest stands. */
	public static Vec3 testAt;

	private static String plain(String s) { return s.replaceAll("\u00A7.", "").trim(); }

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyblock-progression-qol", "loot"), (g, t) -> world(g));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> s && TITLE.matcher(plain(screen.getTitle().getString())).matches()) {
				// before everything else that is drawn over a menu, so the text of the item under the mouse covers it
				var event = ScreenEvents.afterForeground(screen);
				Identifier early = Identifier.fromNamespaceAndPath("skyblock-progression-qol", "under-the-tooltip");
				event.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
				event.register(early, (sc, g, mouseX, mouseY, t) -> menu(g, s));
			}
		});
	}

	static void tick(Minecraft mc) {
		if (mc.level != level) { level = mc.level; SEEN.clear(); clicked = null; }
		open = null;
		if (mc.player == null || !QolMod.config().chestProfit || !QolMod.onSkyblock()) return;
		Screen s = mc.gui.screen();
		if (s == null) {
			if (!mc.options.keyUse.isDown() && !mc.options.keyAttack.isDown()) return;
			HitResult hit = mc.hitResult;
			Vec3 at = hit instanceof EntityHitResult e ? e.getEntity().position() : hit instanceof BlockHitResult b && hit.getType() != HitResult.Type.MISS ? Vec3.atCenterOf(b.getBlockPos()) : null;
			if (at != null) clicked = new Vec3(at.x, mc.player.getY() + 3.1, at.z);
			return;
		}
		if (!(s instanceof AbstractContainerScreen<?> c)) return;
		Matcher m = TITLE.matcher(plain(s.getTitle().getString()));
		if (!m.matches()) return;
		Value v = look(c.getMenu().slots);
		if (v == null) return;
		Tips.want();
		open = v; openName = m.group(1);
		Vec3 at = testAt != null ? testAt : clicked;
		if (at != null && Locks.inDungeon(mc)) SEEN.put(openName, new Seen(at, v));                 // not at Croesus: there it is no chest you stand at
	}

	/** Adds up what is in the menu. Null while Hypixel is still filling it, or when it is some other menu with that name. */
	private static Value look(java.util.List<Slot> slots) {
		double worth = 0, cost = 0; int unknown = 0; boolean chest = false;
		for (Slot slot : slots) {
			ItemStack st = slot.getItem();
			if (st.isEmpty() || slot.container instanceof Inventory) continue;
			String name = plain(st.getHoverName().getString());
			if (name.equals("Open Reward Chest")) {
				chest = true;
				var lore = st.get(DataComponents.LORE);
				if (lore != null) for (var line : lore.lines()) { Matcher c = COST.matcher(plain(line.getString())); if (c.matches()) cost = number(c.group(1)); }
				continue;
			}
			if (name.startsWith("Reroll")) continue;
			String key; double amount = st.getCount();
			Matcher m = ESSENCE.matcher(name);
			if (m.matches()) { key = "ESSENCE_" + m.group(1).toUpperCase(Locale.ROOT); if (m.group(2) != null) amount = number(m.group(2)); }
			else if ((m = SHARD.matcher(name)).matches()) { key = "SHARD_" + m.group(1).trim().toUpperCase(Locale.ROOT).replace("'", "").replace(' ', '_'); if (m.group(2) != null) amount = number(m.group(2)); }
			else key = Tips.key(st);
			if (key.isEmpty()) continue;                                      // a glass pane or a button
			double w = Tips.worth(key, amount);
			if (w < 0) unknown++; else worth += w;
		}
		return chest ? new Value(worth, cost, unknown) : null;
	}
	private static double number(String s) { return Double.parseDouble(s.replace(",", "")); }

	/** 1234567 becomes 1.23M. */
	static String brief(double v) {
		double a = Math.abs(v);
		return a >= 999_500 ? String.format(Locale.ROOT, "%.2fM", a / 1e6) : a >= 1000 ? String.format(Locale.ROOT, "%.0fk", a / 1000) : String.format(Locale.ROOT, "%.0f", a);
	}
	private static String signed(double v) { return (v < 0 ? "-" : "+") + brief(v); }
	private static int color(double v) { return v < 0 ? 0xFFFF7A70 : 0xFF7CF07C; }

	private static void plate(GuiGraphicsExtractor g, int x, int y, int w, int h, int edge) {
		g.fill(x + 1, y, x + w - 1, y + h, 0xE8140E1A); g.fill(x, y + 1, x + w, y + h - 1, 0xE8140E1A);
		g.fill(x + 1, y, x + w - 1, y + 1, edge); g.fill(x + 1, y + h - 1, x + w - 1, y + h, edge); g.fill(x, y + 1, x + 1, y + h - 1, edge); g.fill(x + w - 1, y + 1, x + w, y + h - 1, edge);
	}

	/** In the chest's menu: on both sides of the button that opens it, where Hypixel has nothing but glass panes. */
	private static void menu(GuiGraphicsExtractor g, AbstractContainerScreen<?> s) {
		if (open == null || !(s instanceof Bags.Hovered h)) return;
		var f = Minecraft.getInstance().font;
		int[] corner = h.sbpqol$corner();
		for (Slot slot : s.getMenu().slots) {
			if (slot.container instanceof Inventory || !plain(slot.getItem().getHoverName().getString()).equals("Open Reward Chest")) continue;
			boolean ready = Tips.ready();
			String a = !ready ? "Prices" : open.profit() < 0 ? "Loss" : "Profit", b = !ready ? "..." : signed(open.profit()) + (open.unknown > 0 ? " ?" : "");
			int x = corner[0] + slot.x, y = corner[1] + slot.y + 1, wa = f.width(a) + 11, wb = f.width(b) + 11, edge = ready ? open.profit() < 0 ? 0xFFB8483E : 0xFF4FA84F : 0xFF5A4A62;
			plate(g, x - 4 - wa, y, wa, 14, edge); g.text(f, a, x - 4 - wa + 6, y + 3, 0xFFFFFFFF, true);
			plate(g, x + 20, y, wb, 14, edge); g.text(f, b, x + 26, y + 3, ready ? color(open.profit()) : 0xFFFFFFFF, true);
			return;
		}
	}
	/** More about it in the text of the button that opens the chest. */
	static void tip(ItemStack stack, java.util.List<net.minecraft.network.chat.Component> lines) {
		if (open == null || !Tips.ready() || !plain(stack.getHoverName().getString()).equals("Open Reward Chest")) return;
		lines.add(net.minecraft.network.chat.Component.literal("\u00A77Worth: \u00A76" + Tips.coins(open.worth) + (open.unknown > 0 ? " \u00A78(" + open.unknown + (open.unknown == 1 ? " thing has" : " things have") + " no price)" : "")));
		lines.add(net.minecraft.network.chat.Component.literal((open.profit() < 0 ? "\u00A77Loss: \u00A7c" : "\u00A77Profit: \u00A7a") + Tips.coins(Math.abs(open.profit()))));
	}

	/** Over the chests you have looked into. */
	private static void world(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() != null && !(mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen)) return;      // not over an open menu
		if (SEEN.isEmpty() || mc.player == null || mc.level == null || !QolMod.config().chestProfit || !Tips.ready()) return;
		var cam = mc.gameRenderer.mainCamera();
		Vec3 eye = cam.position(); Vector3fc ahead = cam.forwardVector();
		String best = "";
		for (var e : SEEN.entrySet()) if (e.getValue().value.profit() > 0 && (best.isEmpty() || e.getValue().value.profit() > SEEN.get(best).value.profit())) best = e.getKey();
		for (var e : SEEN.entrySet()) {
			Vec3 at = e.getValue().at, to = at.subtract(eye);
			if (to.x * ahead.x() + to.y * ahead.y() + to.z * ahead.z() < .1 || to.lengthSqr() > 48 * 48) continue;
			Vec3 p = mc.gameRenderer.projectPointToScreen(at);
			int x = (int) ((p.x + 1) / 2 * g.guiWidth()), y = (int) ((1 - p.y) / 2 * g.guiHeight());
			if (x < 0 || y < 0 || x > g.guiWidth() || y > g.guiHeight()) continue;
			Value v = e.getValue().value;
			String a = signed(v.profit()) + (v.unknown > 0 ? " ?" : "");
			int w = Math.max(mc.font.width(a), mc.font.width(e.getKey())) + 12;
			boolean top = e.getKey().equals(best) && SEEN.size() > 1;
			plate(g, x - w / 2, y - 26, w, 25, top ? 0xFFF2C14E : 0xFF5A4A62);
			g.text(mc.font, e.getKey(), x - mc.font.width(e.getKey()) / 2, y - 22, COLORS.get(e.getKey()), true);
			g.text(mc.font, a, x - mc.font.width(a) / 2, y - 12, color(v.profit()), true);
			if (top) crown(g, x, y - 34);
		}
	}
	private static void crown(GuiGraphicsExtractor g, int x, int y) {
		String[] rows = {"o...o...o", "oo.ogo.oo", "ogooooogo", "ogggggggo", "oyyyyyyyo", "ooooooooo"};
		for (int j = 0; j < rows.length; j++) for (int i = 0; i < 9; i++) { char c = rows[j].charAt(i); if (c != '.') g.fill(x - 4 + i, y + j, x - 3 + i, y + j + 1, c == 'o' ? 0xFF4A2A08 : c == 'g' ? 0xFFFFD24A : 0xFFD8901E); }
	}

	public static String testTip() {
		if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> s)) return "no menu";
		java.util.List<net.minecraft.network.chat.Component> l = new java.util.ArrayList<>();
		for (Slot slot : s.getMenu().slots) tip(slot.getItem(), l);
		return String.join(" | ", l.stream().map(c -> plain(c.getString())).toList());
	}
	public static void testClear() { SEEN.clear(); }
	/** For the tests: what stands over the chests, and what the open menu says. */
	public static String testLoot() {
		StringBuilder b = new StringBuilder(open == null ? "" : "open " + openName + " " + signed(open.profit()) + " (" + brief(open.worth) + "/" + brief(open.cost) + "/" + open.unknown + ") ");
		for (var e : SEEN.entrySet()) b.append(e.getKey()).append(' ').append(signed(e.getValue().value.profit())).append(' ');
		return b.toString().trim();
	}
}
