package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The fairy souls: a checklist for each soul quest, and the way from one soul to the next. The places are a list the community keeps (the
 * NotEnoughUpdates repository, MIT licence; see tools/souls), so nothing is searched for in the world. When Hypixel's chat says that you found a soul,
 * or that you had already found it, the one next to you is ticked and the way leads on.
 */
final class Souls {
	/** One island: its places, or (without places) souls that are told in words. */
	static final class Isle { String id = "", name = "", quest = ""; List<String> areas = List.of(); List<List<Object>> souls = List.of(); List<String> extra = List.of(); transient List<Soul> all = new ArrayList<>(); }
	/** at is null for a soul without a fixed place. */
	record Soul(String key, String name, double[] at, Isle isle) {}

	private static Map<String, List<Isle>> quests;
	/** Souls you passed over for now; only until the game is closed. */
	private static final Set<String> skipped = new HashSet<>();
	private static Soul target;
	private static String planned = "";

	private Souls() {}

	private static Map<String, List<Isle>> load() {
		if (quests != null) return quests;
		quests = new HashMap<>();
		try (var in = new InputStreamReader(Souls.class.getResourceAsStream("/souls.json"), StandardCharsets.UTF_8)) {
			List<Isle> all = new Gson().fromJson(in, new TypeToken<List<Isle>>() {}.getType());
			for (Isle i : all) {
				i.all = new ArrayList<>();
				int n = 0;
				for (List<Object> s : i.souls) {
					double[] at = {num(s.get(0)), num(s.get(1)), num(s.get(2))};
					String near = String.valueOf(s.get(3));
					i.all.add(new Soul(i.id + ":" + (int) at[0] + "," + (int) at[1] + "," + (int) at[2], "#" + ++n + (near.isEmpty() ? "" : " " + near), at, i));
				}
				for (String t : i.extra) i.all.add(new Soul(i.id + ":" + ++n, t, null, i));
				quests.computeIfAbsent(i.quest, k -> new ArrayList<>()).add(i);
			}
		} catch (Exception e) { ChartMod.LOG.warn("Couldn't read the fairy souls", e); }
		return quests;
	}
	private static double num(Object o) { return ((Number) o).doubleValue(); }

	static boolean is(Data.Step s) { return s != null && load().containsKey(quest(s)); }
	/** The step in the tree and the quest of the Hub share one list. */
	private static String quest(Data.Step s) { return s.id.equals("hub:collect-the-hub-s-fairy-souls-and-trade-them-at-tia") ? "hub:fairy-souls-hub" : s.id; }
	static List<Isle> of(Data.Step s) { return load().getOrDefault(quest(s), List.of()); }

	static boolean has(Soul s) { return ChartMod.progress().souls().contains(s.key()); }
	static int found(List<Soul> l) { int n = 0; for (Soul s : l) if (has(s)) n++; return n; }
	/** "12/81" for a whole quest. */
	static String count(Data.Step s) { int a = 0, b = 0; for (Isle i : of(s)) { a += found(i.all); b += i.all.size(); } return a + "/" + b; }

	private static boolean on(Isle i, String area) { return !area.isEmpty() && i.areas.stream().anyMatch(area::equalsIgnoreCase); }

	// ---------- the next one ----------

	/** Two islands can share one name in the player list; then the one whose souls are nearer to you is where you are. */
	private static List<Soul> left(Data.Step s, String area, double[] me) {
		Isle best = null; double d = Double.MAX_VALUE;
		for (Isle i : of(s)) {
			if (!on(i, area)) continue;
			double n = i.all.stream().filter(o -> o.at() != null).mapToDouble(o -> far(o.at(), me)).min().orElse(1e9);
			boolean open = i.all.stream().anyMatch(o -> o.at() != null && !has(o));
			if (!open) n += 1e8;
			if (n < d) { d = n; best = i; }
		}
		List<Soul> out = new ArrayList<>();
		if (best != null) for (Soul o : best.all) if (o.at() != null && !has(o)) out.add(o);
		return out;
	}

	/** Up and down costs more than walking on. */
	private static double far(double[] a, double[] b) { double x = a[0] - b[0], y = (a[1] - b[1]) * 1.6, z = a[2] - b[2]; return Math.sqrt(x * x + y * y + z * z); }

	/** Where you were a tick ago; and whether you were moved far in one moment since the last look: through a portal, with a warp or a launch pad. */
	private static double[] was;
	private static boolean jumped;
	/** You chose this soul yourself in the list: then not even a portal changes it. */
	private static boolean picked;
	/** Called in every tick. True when you were just moved far. Your own sword or pearl that teleports doesn't count, only when it goes very far. */
	static boolean moved(Minecraft mc) {
		double[] at = {mc.player.getX(), mc.player.getY(), mc.player.getZ()}, old = was;
		was = at;
		if (old == null) return false;
		double far = Math.sqrt((at[0] - old[0]) * (at[0] - old[0]) + (at[1] - old[1]) * (at[1] - old[1]) + (at[2] - old[2]) * (at[2] - old[2]));
		if (far < 16 || far < 64 && teleports(mc.player.getMainHandItem())) return false;
		return jumped = true;
	}
	/** A sword that teleports you, or a pearl: by what its own text says. */
	static boolean teleports(net.minecraft.world.item.ItemStack st) {
		if (st.isEmpty()) return false;
		if (st.getHoverName().getString().contains("Pearl")) return true;
		var lore = st.get(net.minecraft.core.component.DataComponents.LORE);
		if (lore != null) for (var l : lore.lines()) { String t = l.getString().toLowerCase(java.util.Locale.ROOT); if (t.contains("teleport") || t.contains("transmission")) return true; }
		return false;
	}
	/**
	 * Where the way leads now. The next soul is the first one on a good round through all that are left, so that you don't run back and forth at the
	 * end; but never one that is much further than the nearest (measured over the 81 souls of the Hub from three places: about a tenth shorter than always
	 * going to the nearest). Then it is locked on: it stays the same until you have it, skip it, pick another one, or go through a portal or a warp.
	 */
	static Soul next(Data.Step s, String area, double[] me) {
		if (!is(s)) return null;
		List<Soul> left = left(s, area, me);
		if (left.isEmpty()) return target = null;
		boolean warped = jumped;
		jumped = false;
		List<Soul> round = left.stream().filter(o -> !skipped.contains(o.key())).toList();
		if (round.isEmpty()) { for (Soul o : left) skipped.remove(o.key()); round = left; }      // only skipped ones are left: then those
		Soul near = round.stream().min(Comparator.comparingDouble(o -> far(o.at(), me))).orElseThrow();
		double close = far(near.at(), me);
		if (target != null && round.contains(target) && planned.equals(s.id + area) && (picked || !warped)) return target;
		planned = s.id + area; picked = false;
		if (close < 14) return target = near;
		Soul first = round(round, me).getFirst();
		return target = far(first.at(), me) > close * 1.6 + 8 ? near : first;
	}

	/** A short way through all of them that starts where you stand: always the nearest next, then every crossing is untangled. */
	static List<Soul> round(List<Soul> in, double[] me) {
		List<Soul> open = new ArrayList<>(in), way = new ArrayList<>();
		double[] at = me;
		while (!open.isEmpty()) {
			double[] from = at;
			Soul n = open.stream().min(Comparator.comparingDouble(o -> far(o.at(), from))).orElseThrow();
			open.remove(n); way.add(n); at = n.at();
		}
		boolean better = true;
		for (int turn = 0; better && turn < 30; turn++) {
			better = false;
			for (int i = 0; i < way.size() - 1; i++) for (int k = i + 1; k < way.size(); k++) {
				double[] a = i == 0 ? me : way.get(i - 1).at(), b = way.get(i).at(), c = way.get(k).at(), d = k + 1 < way.size() ? way.get(k + 1).at() : null;
				double now = far(a, b) + (d == null ? 0 : far(c, d)), then = far(a, c) + (d == null ? 0 : far(b, d));
				if (then < now - 1e-6) { java.util.Collections.reverse(way.subList(i, k + 1)); better = true; }
			}
		}
		return way;
	}
	static double length(List<Soul> way, double[] me) { double n = 0; double[] at = me; for (Soul s : way) { n += far(at, s.at()); at = s.at(); } return n; }

	static Soul target() { return target; }
	static void pick(Data.Step s, Soul o, String area) { skipped.remove(o.key()); target = o; planned = s.id + area; picked = true; }
	static void skip() { if (target != null) skipped.add(target.key()); target = null; }
	static void forget() { target = null; planned = ""; jumped = false; picked = false; }

	/** For the tests: walk from soul to soul past all others without taking one; then go through a portal right beside another one. */
	static String testLock(Data.Step s, String area, double[] me) {
		forget();
		Soul first = next(s, area, me);
		int same = 0, all = 0;
		Soul other = null;
		for (Isle i : of(s)) if (on(i, area)) for (Soul o : i.all) if (o.at() != null && o != first) { all++; if (next(s, area, o.at()) == first) same++; if (far(o.at(), first.at()) > 60) other = o; }
		jumped = true;
		Soul then = next(s, area, other.at());
		return same + " of " + all + " kept, after a portal " + (then == other ? "the one beside you" : "another one");
	}

	/** The island to go to when none of this quest's souls are where you are. */
	static String where(Data.Step s, String area) {
		for (Isle i : of(s)) if (on(i, area) && i.all.stream().anyMatch(o -> o.at() != null && !has(o))) return "";
		for (Isle i : of(s)) if (!i.areas.isEmpty() && i.all.stream().anyMatch(o -> !has(o))) return i.name;
		return "";
	}

	/** "Souls 12/81: 23 blocks, up, near Kat" */
	static String words(Data.Step s, Minecraft mc) {
		String t = "Souls " + count(s);
		if (target == null || mc.player == null || !where(s, Guide.area(mc)).isEmpty()) return t;
		double up = target.at()[1] - mc.player.getY();
		return t + ": " + Math.round(Math.sqrt(mc.player.distanceToSqr(target.at()[0] + .5, target.at()[1], target.at()[2] + .5))) + " blocks" + (up > 4 ? ", up" : up < -4 ? ", down" : "") + (target.name().contains(" ") ? ", " + target.name().substring(target.name().indexOf(' ') + 1) : "");
	}

	// ---------- found ----------

	/** Hypixel says so in the chat: a new soul, or one you had before. Both mean that you have the one beside you. */
	static void chat(String text, Minecraft mc) {
		String t = text.replaceAll("\u00A7.", "");
		if (mc.player == null || !t.contains("You found a Fairy Soul") && !t.contains("already found that Fairy Soul")) return;
		double[] me = {mc.player.getX(), mc.player.getY() + 1, mc.player.getZ()};
		String area = Guide.area(mc);
		Soul best = null; double d = 9;
		for (List<Isle> l : load().values()) for (Isle i : l) for (Soul s : i.all) {
			if (s.at() == null || !area.isEmpty() && !on(i, area)) continue;
			double x = s.at()[0] + .5 - me[0], y = s.at()[1] + .5 - me[1], z = s.at()[2] + .5 - me[2], n = Math.sqrt(x * x + y * y + z * z);
			if (n < d) { d = n; best = s; }
		}
		if (best == null || has(best)) return;
		ChartMod.progress().toggleSoul(best.key());
		if (best == target) target = null;
		Sounds.done();
	}
}
