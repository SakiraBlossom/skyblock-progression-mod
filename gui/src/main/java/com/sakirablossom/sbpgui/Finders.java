package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.joml.Vector3fc;

/**
 * Finders: a marker in the world over things that are easy to miss. Every kind of thing has its own marker: our own picture of it
 * with an arrow (or a beam of light) under it that points down at the thing. There are three looks to choose from.
 * <ul>
 * <li>The Blaze puzzle of the dungeons: the blaze to shoot next (a blaze's head in a green frame), the one after it (a grey one) and a line between them.</li>
 * <li>The Three Weirdos puzzle of the dungeons: the chest of the one who tells the truth.</li>
 * <li>The Tic Tac Toe puzzle: the square to take next, so you never lose.</li>
 * <li>The Creeper Beams puzzle: a line between every two lanterns that belong together.</li>
 * <li>The Teleport Maze: the pads you have used turn red, and the one pad that is left gets a marker.</li>
 * <li>Ice Fill: the walk that steps on every ice square once, with an arrow for your next step.</li>
 * <li>Boulder: the way through the boulders with the fewest pushes, and a marker on the button to press next.</li>
 * <li>Quiz, Ice Path and Water Board, when an add-on that knows the rooms' plans hands over hints for them: the right answer, the silverfish's way, and when to pull which lever.</li>
 * <li>Glowing mushrooms in the Glowing Mushroom Cave: the mushrooms Hypixel lets glitter.</li>
 * <li>The eggs of Hoppity's Hunt: the breakfast, lunch and dinner egg, each with a marker in its own color, until you have collected it.</li>
 * <li>Invisibugs on Galatea: the place where their sparks were seen last.</li>
 * <li>Lushlilacs and fully grown Sea Lumies on Galatea.</li>
 * <li>Ruby veilshrooms and full honey hives in the Torrhus Canyon.</li>
 * <li>The shy animals you hunt: hideonleaf, shellwise and coralot on Galatea, hideonsun and blue jay in the Torrhus Canyon, hideonfloor and sparkling critters in the Safari.</li>
 * <li>In a dungeon: a star over every mob that must be killed, a skull over the mini-bosses, a bat over every bat; and, from an add-on that knows the rooms, a marker for every secret of the room.</li>
 * <li>Mining: ender nodes in The End (blocks that let purple sparks rise) and the corpses of the Glacite Mineshafts, once you have seen them yourself.</li>
 * </ul>
 * It only uses what the server has already sent to your game: the blocks and mobs around you, their name tags and the glitter
 * you can see yourself. It never aims, clicks or sends anything, and every finder is off until you switch it on.
 * The markers are drawn on your screen, right over the thing; when the thing is not in view, its marker waits at the edge of the
 * screen with a small arrow that points the way. Where the thing is an item of the game (a lushlilac, sea lumies, a glowing mushroom),
 * the marker shows that item just as the game draws it, once the game has shown it to you; nothing of it is stored in the mod.
 */
public final class Finders {
	private Finders() {}

	/** One find: the place its marker points at (the top of the thing), what kind of thing it is, the item to show for it (or none), and whether nothing stands in the way. */
	/** Nearer than this many blocks a thing has no beam of light (the marker shows it); and how many beams the last look drew (for the tests). */
	private static final int BEAM_FROM = 10;
	public static int farBeams = 0;
	/** Places that stood still: how many looks in a row, and their color. And the places whose beam stays after the server stopped sending the thing. */
	private static final Map<Vec3, int[]> STILL = new HashMap<>();
	private static final Map<Vec3, Integer> REMEMBERED = new HashMap<>();
	private static Object beamWorld;
	private static void beam(Vec3 foot, int color) {
		Vec3 top = foot.add(0, 400, 0);
		Gizmos.line(foot, top, 0x66000000 | color, 9f);
		Gizmos.line(foot, top, 0xFFFFFFFF, 2f);
		farBeams++;
	}
	private record Mark(Vec3 at, int kind, ItemStack item, boolean seen, String words, int color, long due, boolean edge) {
		Mark(Vec3 at, int kind) { this(at, kind, picture(kind), true); }
		Mark(Vec3 at, int kind, ItemStack item, boolean seen) { this(at, kind, item, seen, "", 0, 0, true); }
		Mark(Vec3 at, int kind, ItemStack item, boolean seen, String words, int color, long due) { this(at, kind, item, seen, words, color, due, true); }
		Mark seen(boolean now) { return new Mark(at, kind, item, now, words, color, due, edge); }
	}
	private static List<Mark> marks = List.of();
	private static Vec3[] blazeLine;

	/** The creatures of the Mythological Ritual, which a dug-up burrow sets free (their names as the wiki lists them). Their name tag carries the name, after a word for how rare they are. */
	private static final String[] MYTHS = {"Minos Hunter", "Siamese Lynxes", "Stranded Nymph", "Cretan Bull", "Harpy", "Gaia Construct", "Minotaur", "Minos Champion", "Sphinx", "Minos Inquisitor", "Manticore", "King Minos"};
	public static int myths = 0;
	private static void myths(Minecraft mc, List<Mark> out) {
		myths = 0;
		List<Vec3> placed = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e.getCustomName() == null || e.distanceToSqr(mc.player) > 200 * 200) continue;
			String tag = e.getCustomName().getString().replaceAll("\u00A7.", ""), which = null;
			for (String m : MYTHS) if (tag.contains(m)) { which = m; break; }
			if (which == null) continue;
			Vec3 at = new Vec3(e.getX(), e.getY() + (e instanceof ArmorStand ? .3 : e.getBoundingBox().getYsize() + .6), e.getZ());
			boolean twice = false;                                          // the creature and its name tag can both carry the name: one marker is enough
			for (Vec3 p : placed) if (Math.abs(p.x - at.x) + Math.abs(p.z - at.z) < 2.5 && Math.abs(p.y - at.y) < 4) twice = true;
			if (twice) continue;
			placed.add(at);
			out.add(new Mark(at, MarkerArt.MYTH, picture(MarkerArt.MYTH), true, which, 0xFFF2C94E, 0));
			myths++;
		}
	}

	// ---------- the Bouncy Beach Ball of the Year of the Seal: where it flies and where it comes down ----------
	/**
	 * How the ball flies, measured on a recording of a real game (tools/ball/fit.py; twelve whole bounces): every tick it loses BALL_FALL of its
	 * speed upward, without any drag, and keeps BALL_SIDE of its speed sideways. The normal ball is an unseen small slime with an unseen stand right
	 * under it that wears the ball as a head. The giant ball flies by the same numbers (a second recording, seventeen bounces): an unseen big slime,
	 * with an unseen giant a few blocks beside it that holds the ball. BALL_HEAD: how high over your feet the ball is when it bounces off your head.
	 * BALL_REACH: how far beside the ball's middle you may stand and still bounce it (the giant one was bounced from two blocks away).
	 */
	private static final double BALL_FALL = .072, BALL_SIDE = .93, BALL_HEAD = 1.9, BALL_REACH = .75, BALL_REACH_GIANT = 2;
	private static final ArrayDeque<Vec3> BALL_TRACK = new ArrayDeque<>();
	private static int ballId = -1;
	/** For the tests and the status line: how many points the last path had (0: no ball in flight). */
	public static int ballPoints = 0;
	private static void ball(Minecraft mc, boolean onTop) {
		ballPoints = 0;
		Entity ball = null;
		double reach = BALL_REACH;
		for (Entity e : mc.level.entitiesForRendering()) {
			double wide = e.getBoundingBox().getXsize();
			boolean big = wide > 1.5 && wide < 2.7;
			if (!e.isInvisible() || e.distanceToSqr(mc.player) > 48 * 48 || !(wide <= .7 || big) || !BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("slime")) continue;
			boolean head = false;
			if (big) {
				for (Entity other : mc.level.entitiesForRendering())
					if (other.isInvisible() && Math.hypot(other.getX() - e.getX(), other.getZ() - e.getZ()) < 8 && BuiltInRegistries.ENTITY_TYPE.getKey(other.getType()).getPath().equals("giant")) head = true;
			} else for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, AABB.ofSize(e.position(), 1, 5, 1)))
				if (a.isInvisible() && a.getItemBySlot(EquipmentSlot.HEAD).is(Items.PLAYER_HEAD) && Math.abs(a.getX() - e.getX()) + Math.abs(a.getZ() - e.getZ()) < .4 && e.getY() - a.getY() > .9 && e.getY() - a.getY() < 2.1) head = true;
			if (head && (ball == null || e.distanceToSqr(mc.player) < ball.distanceToSqr(mc.player))) { ball = e; reach = big ? BALL_REACH_GIANT : BALL_REACH; }
		}
		if (ball == null) { BALL_TRACK.clear(); ballId = -1; return; }
		Vec3 here = ball.position();
		if (ball.getId() != ballId) { BALL_TRACK.clear(); ballId = ball.getId(); }
		Vec3 last = BALL_TRACK.peekLast();
		if (last != null && BALL_TRACK.size() >= 2) {                      // it was falling and now rises: it bounced, what came before says nothing about the new flight
			Vec3 before = null;
			for (Vec3 p : BALL_TRACK) { if (p == last) break; before = p; }
			if (before != null && last.y < before.y - .05 && here.y > last.y + .05) BALL_TRACK.clear();
		}
		BALL_TRACK.addLast(here);
		while (BALL_TRACK.size() > 5) BALL_TRACK.removeFirst();
		double floor = mc.player.getY(), catchAt = floor + BALL_HEAD;
		if (BALL_TRACK.size() < 4 || here.y < catchAt + .5) return;
		Vec3 first = BALL_TRACK.peekFirst();
		int span = BALL_TRACK.size() - 1;
		// the speed now, from the last few places: sideways it has already lost a little since the middle of that stretch, upward it has lost BALL_FALL per tick
		double vx = (here.x - first.x) / span * Math.pow(BALL_SIDE, span / 2.0), vz = (here.z - first.z) / span * Math.pow(BALL_SIDE, span / 2.0), vy = (here.y - first.y) / span - BALL_FALL * span / 2.0;
		Vec3 at = here, drawn = here;
		for (int i = 1; i <= 120; i++) {
			vy -= BALL_FALL;
			at = at.add(vx, vy, vz);
			vx *= BALL_SIDE; vz *= BALL_SIDE;
			boolean down = vy < 0 && at.y <= catchAt;
			if (i % 2 == 0 || down) {
				GizmoProperties g = Gizmos.line(drawn, at, 0xFFFFFFFF, 3f);
				if (onTop) g.setAlwaysOnTop();
				drawn = at; ballPoints++;
			}
			if (down) break;
		}
		// the ring on the ground where it comes down: green when you stand under it, orange when you still have to walk
		double away = Math.hypot(at.x - mc.player.getX(), at.z - mc.player.getZ());
		int color = away <= reach ? 0xFF57E05A : 0xFFFFB02E;
		Vec3 rim = null;
		for (int i = 0; i <= 16; i++) {
			double turn = Math.PI * 2 * i / 16;
			Vec3 p = new Vec3(at.x + Math.cos(turn) * reach, floor + .06, at.z + Math.sin(turn) * reach);
			if (rim != null) { GizmoProperties g = Gizmos.line(rim, p, color, 4f); if (onTop) g.setAlwaysOnTop(); }
			rim = p;
		}
		// from your feet to the ring: an arrow on the ground that shows which way to run, until you stand in the ring
		if (away > reach + .4) {
			double dx = (at.x - mc.player.getX()) / away, dz = (at.z - mc.player.getZ()) / away;
			GizmoProperties way = Gizmos.arrow(new Vec3(mc.player.getX() + dx * .35, floor + .08, mc.player.getZ() + dz * .35), new Vec3(at.x - dx * reach, floor + .08, at.z - dz * reach), color, 6f);
			if (onTop) way.setAlwaysOnTop();
		}
		GizmoProperties drop = Gizmos.line(new Vec3(at.x, catchAt, at.z), new Vec3(at.x, floor + .06, at.z), color, 2f);
		if (onTop) drop.setAlwaysOnTop();
	}

	// ---------- the game's own item as a marker's picture ----------

	/** The names Hypixel gives the items of three kinds; a stack with that name, seen in your inventory, a menu or on the ground, becomes the kind's picture. */
	private static final String[] ITEM_NAMES = new String[MarkerArt.KINDS];
	static { ITEM_NAMES[MarkerArt.MUSHROOM] = "Glowing Mushroom"; ITEM_NAMES[MarkerArt.LILAC] = "Lushlilac"; ITEM_NAMES[MarkerArt.LUMIE] = "Sea Lumies"; ITEM_NAMES[MarkerArt.VEILSHROOM] = "Ruby Veilshroom"; }
	private static final ItemStack[] PICTURES = new ItemStack[MarkerArt.KINDS];
	private static boolean remembered;

	/** The item to draw for a kind: the real one once the game has shown it; until then the plain item it is made of, or nothing (then our own picture is used). */
	private static ItemStack picture(int kind) {
		if (PICTURES[kind] != null) return PICTURES[kind];
		if (kind == MarkerArt.LUMIE) return PICTURES[kind] = new ItemStack(Items.SEA_PICKLE);
		return null;
	}

	/** A glowing mushroom before the game has shown its item: the mushroom it grows as, with a shimmer. */
	private static ItemStack mushroom(Minecraft mc, BlockPos p) {
		if (PICTURES[MarkerArt.MUSHROOM] != null) return PICTURES[MarkerArt.MUSHROOM];
		ItemStack s = new ItemStack(mc.level.getBlockState(p).is(Blocks.BROWN_MUSHROOM) ? Items.BROWN_MUSHROOM : Items.RED_MUSHROOM);
		s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return s;
	}

	/**
	 * Looks at the items the game shows you anyway (your inventory, an open menu, items lying near you) for the three kinds, and keeps
	 * what they look like. Only which item and which look is written to the settings file, so the picture is there again next time.
	 */
	private static void learn(Minecraft mc) {
		Config c = GuiMod.config();
		if (!remembered) {
			remembered = true;
			for (int k = 0; k < MarkerArt.KINDS; k++) {
				String saved = ITEM_NAMES[k] == null ? null : c.findItems.get(ITEM_NAMES[k]);
				if (saved == null) continue;
				try {
					String[] part = saved.split("\\|");
					ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(part[0])));
					if (s.isEmpty()) continue;
					if (part.length > 1 && !part[1].isEmpty()) s.set(DataComponents.ITEM_MODEL, Identifier.parse(part[1]));
					if (part.length > 2 && part[2].equals("glint")) s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
					PICTURES[k] = s;
				} catch (RuntimeException e) { c.findItems.remove(ITEM_NAMES[k]); }
			}
		}
		List<ItemStack> shown = new ArrayList<>();
		for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) shown.add(mc.player.getInventory().getItem(i));
		if (mc.player.containerMenu != null) for (var slot : mc.player.containerMenu.slots) shown.add(slot.getItem());
		for (ItemEntity e : mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(8))) shown.add(e.getItem());
		for (ItemStack s : shown) {
			if (s.isEmpty()) continue;
			String name = s.getHoverName().getString().replaceAll("\u00A7.", "").trim();
			for (int k = 0; k < MarkerArt.KINDS; k++) {
				if (!name.equals(ITEM_NAMES[k])) continue;
				Identifier model = s.get(DataComponents.ITEM_MODEL);
				String look = BuiltInRegistries.ITEM.getKey(s.getItem()) + "|" + (model == null ? "" : model) + "|" + (s.hasFoil() ? "glint" : "");
				if (look.equals(c.findItems.get(ITEM_NAMES[k])) && PICTURES[k] != null) continue;
				PICTURES[k] = s.copyWithCount(1);
				c.findItems.put(ITEM_NAMES[k], look);
			}
		}
	}

	/** For the tests: forget what the items look like. */
	public static void testForget() { java.util.Arrays.fill(PICTURES, null); remembered = true; }

	/** Not more markers than this at once; the nearest ones win. */
	private static final int MOST = 48;
	private static final int MOST_MOBS = 20;
	/** How long a glitter counts: a glowing mushroom glitters again and again; an invisibug moves on. */
	private static final long MUSHROOM_STAYS = 5000, BUG_STAYS = 3000;
	/** "[Lv15] Blaze 12,000/12,000": the number after the slash is what the puzzle goes by. */
	private static final Pattern BLAZE = Pattern.compile("Blaze\\b.*?/([\\d,]+)");

	/**
	 * Three Weirdos: three of them talk, one tells the truth, and the reward is in that one's chest. These are the six things the
	 * truthful one can say (the other lines are lies); the first word after [NPC] is the name.
	 */
	private static final Pattern WEIRDO = Pattern.compile("^\\[NPC] ([A-Z][a-z]+): (?:The reward is not in my chest!|The reward isn't in any of our chests\\.|My chest doesn't have the reward\\. We are all telling the truth\\."
		+ "|My chest has the reward and I'm telling the truth!|At least one of them is lying, and the reward is not in [A-Z][a-z]+'s chest!|Both of them are telling the truth\\. Also, [A-Z][a-z]+ has the reward in their chest!)$");
	private static final long WEIRDO_STAYS = 120000;
	private static String weirdo = "";
	private static long weirdoSince;
	private static BlockPos weirdoChest;

	private static final Map<BlockPos, Long> MUSHROOMS = new HashMap<>();
	private static final Map<Vec3, Long> BUGS = new HashMap<>();
	private static final Map<BlockPos, Integer> PLANTS = new HashMap<>();
	private static String island = "", puzzle = "";
	private static int tick, column, shown;

	/** The island you are on, as the player list says it ("Area: Galatea"). */
	private static String island(Minecraft mc) {
		if (mc.getConnection() == null) return "";
		for (PlayerInfo p : mc.getConnection().getListedOnlinePlayers()) {
			if (p.getTabListDisplayName() == null) continue;
			String t = p.getTabListDisplayName().getString().replaceAll("\u00A7.", "").trim();
			if (t.startsWith("Area: ") || t.startsWith("Dungeon: ")) return t.substring(t.indexOf(':') + 2).trim();
		}
		return "";
	}

	private static String islandForTest;
	/** Are you on this island? In the tests every island counts, unless the test names one. */
	private static boolean on(String name) { return islandForTest != null ? islandForTest.equals(name) : island.equals(name) || GuiMod.pretend; }
	/** Hypixel calls the island Galatea; its player list may also name it by its marsh. */
	private static boolean galatea() { return on("Galatea") || islandForTest == null && island.equals("Moonglade Marsh"); }
	private static boolean torrhus() { return on("Torrhus Canyon"); }
	/** For the tests: pretend to be on this island; null ends it. */
	public static void testIsland(String name) { islandForTest = name; }

	// ---------- mining: ender nodes and corpses ----------

	private static final Map<BlockPos, int[]> NODE_SPARKS = new HashMap<>();             // a block -> purple sparks, witch sparks, and the tick the count began
	private static final Map<BlockPos, Long> NODES = new HashMap<>();                    // an ender node -> when it was last sure
	private static final String[] CORPSE_HELMETS = {"LAPIS_ARMOR_HELMET", "ARMOR_OF_YOG_HELMET", "MINERAL_HELMET", "VANGUARD_HELMET"}, CORPSE_NAMES = {"LAPIS", "UMBER", "TUNGSTEN", "VANGUARD"};
	private static final Pattern CORPSE_LOOT = Pattern.compile("([A-Z]+) CORPSE LOOT!");
	private static final Map<Integer, Integer> CORPSE_KINDS = new HashMap<>(), CORPSE_OF = new HashMap<>();
	private static final Map<Integer, Vec3> CORPSES = new HashMap<>();
	private static final Set<Integer> CORPSES_SEEN = new java.util.HashSet<>(), CORPSES_DONE = new java.util.HashSet<>();

	/** A corpse of the Glacite Mineshafts is a stand without a name or base plate that wears the helmet of its kind. Returns the kind, -1 for anything else, -2 while it wears nothing yet. */
	private static int corpseKind(ArmorStand a) {
		if (a.hasCustomName() || a.isInvisible() || a.showBasePlate()) return -1;
		ItemStack helmet = a.getItemBySlot(EquipmentSlot.HEAD);
		if (helmet.isEmpty()) return -2;
		String data = String.valueOf(helmet.get(DataComponents.CUSTOM_DATA));
		for (int i = 0; i < CORPSE_HELMETS.length; i++) if (data.contains("\"" + CORPSE_HELMETS[i] + "\"")) return i;
		return -1;
	}

	/** Corpses get their marker only once you have really seen them: nothing is shown through walls here, whatever the setting says. */
	private static void corpses(Minecraft mc, List<Mark> out) {
		if (tick % 10 == 6) {
			CORPSES.clear(); CORPSE_OF.clear();
			if (CORPSE_KINDS.size() > 4000) CORPSE_KINDS.clear();
			Vec3 eye = mc.player.getEyePosition();
			for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(200))) {
				Integer kind = CORPSE_KINDS.get(a.getId());
				if (kind == null) { kind = corpseKind(a); if (kind != -2) CORPSE_KINDS.put(a.getId(), kind); }
				if (kind < 0 || CORPSES_DONE.contains(a.getId())) continue;
				Vec3 mid = a.getBoundingBox().getCenter();
				if (!CORPSES_SEEN.contains(a.getId())) {
					var hit = mc.level.clip(new ClipContext(eye, mid, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
					if (hit.getType() != HitResult.Type.MISS && hit.getLocation().distanceToSqr(mid) > 2.25) continue;
					if (CORPSES_SEEN.size() > 500) CORPSES_SEEN.clear();
					CORPSES_SEEN.add(a.getId());
				}
				CORPSES.put(a.getId(), new Vec3(a.getX(), a.getBoundingBox().maxY + .1, a.getZ()));
				CORPSE_OF.put(a.getId(), kind);
			}
		}
		for (Map.Entry<Integer, Vec3> e : CORPSES.entrySet()) out.add(new Mark(e.getValue(), MarkerArt.CORPSE_LAPIS + CORPSE_OF.get(e.getKey())));
	}

	/** "LAPIS CORPSE LOOT!": the nearest corpse of that kind is looted. */
	private static void corpseDone(Minecraft mc, String name) {
		int best = -1;
		double near = 12 * 12;
		for (Map.Entry<Integer, Vec3> e : CORPSES.entrySet()) {
			double d = mc.player == null ? 0 : e.getValue().distanceToSqr(mc.player.position());
			if (CORPSE_NAMES[CORPSE_OF.get(e.getKey())].equals(name) && d < near) { near = d; best = e.getKey(); }
		}
		if (best >= 0) { if (CORPSES_DONE.size() > 200) CORPSES_DONE.clear(); CORPSES_DONE.add(best); CORPSES.remove(best); CORPSE_OF.remove(best); }
	}

	private static int critters;

	/**
	 * The shy animals you hunt are ordinary animals of the game that Hypixel uses for them: on Galatea a green shulker is a hideonleaf,
	 * a turtle a shellwise and an axolotl a coralot; in the Torrhus Canyon a yellow, orange or brown shulker is a hideonsun and a blue parrot a blue jay.
	 * In the Safari a green shulker (or a green shulker box on show) is a hideonfloor, and a critter whose name tag says SPARKLING is a sparkling one.
	 * In the haunted part of the Safari every bat is a bloodbat, and an item on show that glides to its next place in three ticks is a duplico
	 * (the heads and purple boxes on show there are other things).
	 */
	private static String biomeForTest;
	public static void testBiome(String name) { biomeForTest = name; }
	/** The name of the kind of land at a place, as Hypixel calls it ("haunted", "forest", "cavern"...). */
	private static String land(Minecraft mc, Entity e) {
		if (biomeForTest != null) return biomeForTest;
		try { String name = mc.level.getBiome(e.blockPosition()).getRegisteredName(); return name.substring(name.indexOf(':') + 1); }
		catch (RuntimeException ex) { return ""; }
	}

	private static void critters(Minecraft mc, List<Mark> out) {
		critters = 0;
		boolean galatea = galatea(), torrhus = torrhus(), safari = islandForTest != null ? islandForTest.equals("Safari") : island.equals("Safari");
		if (!galatea && !torrhus && !safari) return;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e.distanceToSqr(mc.player) > 200 * 200) continue;
			if (safari && e instanceof ArmorStand a && a.getCustomName() != null && a.getCustomName().getString().contains("SPARKLING")) {       // the name tag of a sparkling critter
				out.add(new Mark(new Vec3(a.getX(), a.getY() + .3, a.getZ()), MarkerArt.SPARKLE));
				critters++;
				continue;
			}
			String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
			int kind = -1;
			if (type.equals("shulker")) {
				DyeColor color = e.get(DataComponents.SHULKER_COLOR);
				if (galatea && color == DyeColor.GREEN) kind = MarkerArt.HIDEONLEAF;
				else if (safari && color == DyeColor.GREEN) kind = MarkerArt.HIDEONFLOOR;
				else if (torrhus && (color == DyeColor.YELLOW || color == DyeColor.ORANGE || color == DyeColor.BROWN)) kind = MarkerArt.HIDEONSUN;
			} else if (safari && type.equals("bat")) { if (land(mc, e).equals("haunted")) kind = MarkerArt.BLOODBAT; }
			else if (safari && type.equals("item_display")) {
				ItemStack shown = e.getSlot(0).get();
				String item = shown.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
				if (item.equals("green_shulker_box")) kind = MarkerArt.HIDEONFLOOR;
				else if (!item.isEmpty() && !item.equals("player_head") && !item.equals("purple_shulker_box") && land(mc, e).equals("haunted")
					&& ((com.sakirablossom.sbpgui.mixin.DisplayAccessor) e).sbpgui$turnTime() == 3) kind = MarkerArt.DUPLICO;
			} else if (galatea && type.equals("turtle")) kind = MarkerArt.SHELLWISE;
			else if (galatea && type.equals("axolotl")) kind = MarkerArt.CORALOT;
			else if (torrhus && type.equals("parrot")) {
				Object variant = e.get(DataComponents.PARROT_VARIANT);
				if (variant instanceof Enum<?> v && v.name().equals("BLUE")) kind = MarkerArt.BLUEJAY;
			}
			if (kind < 0) continue;
			AABB b = e.getBoundingBox();
			out.add(new Mark(new Vec3((b.minX + b.maxX) / 2, b.maxY + .15, (b.minZ + b.maxZ) / 2), kind));
			critters++;
		}
	}

	private static boolean mushroom(BlockState s) { return s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.BROWN_MUSHROOM); }

	/** The server showed a glitter at this place. Called for every particle the server sends; looks at two kinds only. */
	public static void seen(ParticleType<?> type, double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		Config c = GuiMod.config();
		if (mc.level == null || mc.player == null || !mc.isSameThread() || !GuiMod.active()) return;
		if (type == ParticleTypes.ENTITY_EFFECT && c.findMushrooms && (Side.area.contains("Glowing Mushroom Cave") || GuiMod.pretend)) {
			BlockPos at = BlockPos.containing(x, y, z);
			if (mushroom(mc.level.getBlockState(at))) MUSHROOMS.put(at, System.currentTimeMillis());
		} else if ((type == ParticleTypes.PORTAL || type == ParticleTypes.WITCH) && c.findMining && on("The End")) {
			// An ender node lets sparks rise from its faces, always a quarter of a block away from the face. Five of each kind within three seconds: that block is one.
			double fx = x - Math.floor(x), fy = y - Math.floor(y), fz = z - Math.floor(z);
			BlockPos at = fy == .25 ? BlockPos.containing(x, y - 1, z) : fy == .75 ? BlockPos.containing(x, y + 1, z) : fx == .25 ? BlockPos.containing(x - 1, y, z) : fx == .75 ? BlockPos.containing(x + 1, y, z)
				: fz == .25 ? BlockPos.containing(x, y, z - 1) : fz == .75 ? BlockPos.containing(x, y, z + 1) : null;
			if (at == null || mc.level.getBlockState(at).isAir()) return;
			if (NODE_SPARKS.size() > 2000) NODE_SPARKS.clear();
			int[] n = NODE_SPARKS.computeIfAbsent(at, k -> new int[]{0, 0, tick});
			if (tick - n[2] > 60) { n[0] = n[1] = 0; n[2] = tick; }
			n[type == ParticleTypes.PORTAL ? 0 : 1]++;
			if (n[0] >= 5 && n[1] >= 5) { NODES.put(at, System.currentTimeMillis()); n[0] = n[1] = 0; n[2] = tick; }
		} else if (type == ParticleTypes.CRIT && c.findBugs && galatea()) {
			// An invisibug can't be seen, only its sparks. Sparks from hitting a mob or from somebody's pet are something else.
			Vec3 at = new Vec3(x, y, z);
			if (!mc.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 1, 1, 1)).isEmpty()) return;
			ArmorStand near = null;
			for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, AABB.ofSize(at, 10, 10, 10))) if (near == null || a.distanceToSqr(at) < near.distanceToSqr(at)) near = a;
			if (near != null && (near.hasItemInSlot(EquipmentSlot.MAINHAND) || near.getCustomName() != null)) return;
			BUGS.keySet().removeIf(v -> v.distanceToSqr(at) <= 1);          // it moved a little: the old place is gone
			BUGS.put(at, System.currentTimeMillis());
		}
	}

	/** A line of chat: the Three Weirdos puzzle is all talk. */
	static void chat(String text) {
		String t = text.replaceAll("\u00A7.", "").trim();
		Matcher egg = EGG_DONE.matcher(t);
		if (egg.find() && GuiMod.config().findEggs) {
			String name = egg.group(1);
			eggDone(Minecraft.getInstance(), name.equals("Breakfast") || name.equals("Brunch") ? 0 : name.equals("Lunch") || name.startsWith("D\u00E9") ? 1 : 2);
		}
		Matcher loot = CORPSE_LOOT.matcher(t);
		if (loot.find() && GuiMod.config().findMining) corpseDone(Minecraft.getInstance(), loot.group(1));
		if (!GuiMod.config().findPuzzles) return;
		Matcher m = WEIRDO.matcher(t);
		if (m.matches()) { weirdo = m.group(1); weirdoSince = System.currentTimeMillis(); weirdoChest = null; }
		else if (t.contains("PUZZLE SOLVED!") || t.contains("PUZZLE FAIL!")) { weirdo = ""; weirdoChest = null; }
	}

	/** The chest next to the weirdo who told the truth: first the one with that name over its head, then the chest closest to it. */
	private static void weirdo(Minecraft mc, List<Mark> out, long now) {
		if (weirdo.isEmpty()) return;
		if (now - weirdoSince > WEIRDO_STAYS) { weirdo = ""; weirdoChest = null; return; }
		if (weirdoChest == null && tick % 5 == 0) {
			for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(24), e -> e.getName().getString().replaceAll("\u00A7.", "").trim().equals(weirdo))) {
				BlockPos at = a.blockPosition(), best = null;
				for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -2, -2), at.offset(2, 1, 2))) {
					BlockState s = mc.level.getBlockState(p);
					if ((s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST)) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
				}
				if (best != null) { weirdoChest = best; break; }
			}
		}
		if (weirdoChest == null) return;
		BlockState s = mc.level.getBlockState(weirdoChest);
		if (!s.is(Blocks.CHEST) && !s.is(Blocks.TRAPPED_CHEST)) { weirdoChest = null; return; }
		out.add(new Mark(top(mc, weirdoChest), MarkerArt.CHEST));
	}

	// ---------- the eggs of Hoppity's Hunt ----------

	/** An egg is a small stand that wears a head with one of three skins. These are the names of those skins, as the game's skin server knows them. */
	private static final String[] EGG_SKINS = {"a49333d85b8a315d0336eb2df37d8a714ca24c51b8c6074f1b5b927deb516c24", "7ae6d2d31d8167bcaf95293b68a4acd872d66e751db5a34f2cbc6766a0356d0a", "e5e36165819fd2850f98552edcd763ff986313119283c126ace0c4cc495e76a8"};
	private static final String[] EGG_NAMES = {"Breakfast", "Lunch", "Dinner"};
	/** "You found a Chocolate Lunch Egg" and "You have already collected this Chocolate Lunch Egg": that egg needs no marker any more. Hypixel also uses three other names for the same three eggs. */
	private static final Pattern EGG_DONE = Pattern.compile("^(?:HOPPITY'S HUNT You found a Chocolate|You have already collected this Chocolate) (Breakfast|Lunch|Dinner|Brunch|D\u00E9jeuner|Supper) Egg");
	private static final Map<Integer, Integer> EGG_KINDS = new HashMap<>();       // a stand (by its number in the game) -> which egg it is, or -1
	private static final java.util.Set<Integer> EGGS_DONE = new java.util.HashSet<>();
	private static final Map<Integer, Vec3> EGGS = new HashMap<>();
	private static final Map<Integer, Integer> EGG_OF = new HashMap<>();

	/** Which egg a head's skin text says it is (0 breakfast, 1 lunch, 2 dinner), or -1. The text is the skin's address, packed the way the game sends it. */
	public static int eggKind(String packed) {
		try {
			String plain = new String(java.util.Base64.getDecoder().decode(packed.trim()), java.nio.charset.StandardCharsets.UTF_8);
			for (int i = 0; i < EGG_SKINS.length; i++) if (plain.contains(EGG_SKINS[i])) return i;
		} catch (IllegalArgumentException ignored) {}
		return -1;
	}

	private static int eggKind(ArmorStand a) {
		ItemStack head = a.getItemBySlot(EquipmentSlot.HEAD);
		if (!head.is(Items.PLAYER_HEAD)) return -1;
		var profile = head.get(DataComponents.PROFILE);
		if (profile == null) return -1;
		for (var skin : profile.partialProfile().properties().get("textures")) { int k = eggKind(skin.value()); if (k >= 0) return k; }
		return -1;
	}

	/** Looks for the eggs near you, once in a while, and marks the ones you have not collected yet. */
	private static void eggs(Minecraft mc, List<Mark> out) {
		if (tick % 10 == 4) {
			EGGS.clear(); EGG_OF.clear();
			if (EGG_KINDS.size() > 4000) EGG_KINDS.clear();
			for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(200))) {
				int kind = EGG_KINDS.computeIfAbsent(a.getId(), id -> eggKind(a));
				if (kind < 0 || EGGS_DONE.contains(a.getId())) continue;
				EGGS.put(a.getId(), new Vec3(a.getX(), a.getBoundingBox().maxY + .1, a.getZ()));
				EGG_OF.put(a.getId(), kind);
			}
		}
		for (Map.Entry<Integer, Vec3> e : EGGS.entrySet()) out.add(new Mark(e.getValue(), MarkerArt.EGG_BREAKFAST + EGG_OF.get(e.getKey())));
	}

	/** You collected an egg of this kind (or had it already): the nearest one of that kind is done. */
	private static void eggDone(Minecraft mc, int kind) {
		int best = -1;
		double near = Double.MAX_VALUE;
		for (Map.Entry<Integer, Vec3> e : EGGS.entrySet()) {
			double d = mc.player == null ? 0 : e.getValue().distanceToSqr(mc.player.position());
			if (EGG_OF.get(e.getKey()) == kind && d < near) { near = d; best = e.getKey(); }
		}
		if (best >= 0) { if (EGGS_DONE.size() > 200) EGGS_DONE.clear(); EGGS_DONE.add(best); EGGS.remove(best); EGG_OF.remove(best); }
	}

	// ---------- Tic Tac Toe ----------

	private static BlockPos tttMove;
	private static String ttt = "ttt none";
	private static Map<BlockPos, Character> testPieces;

	/** What stands in a frame of the board: X, O, or 0 when it is no piece. Hypixel shows a piece as a map in a frame; the color in the middle of the map tells which. */
	private static char piece(Minecraft mc, ItemFrame f) {
		if (testPieces != null) { Character c = testPieces.get(f.blockPosition()); return c == null ? 0 : c; }
		ItemStack s = f.getItem();
		if (!s.is(Items.FILLED_MAP)) return 0;
		var id = f.getFramedMapId(s);
		var data = id == null ? null : mc.level.getMapData(id);
		if (data == null) return 0;
		int mid = data.colors[8256] & 0xFF;
		return mid == 114 ? 'X' : mid == 33 ? 'O' : 0;
	}

	private static final int[][] ROWS_OF_THREE = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
	private static char winner(char[] b) {
		for (int[] l : ROWS_OF_THREE) if (b[l[0]] != ' ' && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]];
		return 0;
	}
	/** How a board ends when both play as well as they can: 1 you (O) win, 0 a draw, -1 you lose. mine: it is your turn. */
	private static int ending(char[] b, boolean mine) {
		char w = winner(b);
		if (w != 0) return w == 'O' ? 1 : -1;
		int best = mine ? -2 : 2;
		for (int i = 0; i < 9; i++) if (b[i] == ' ') {
			b[i] = mine ? 'O' : 'X';
			int e = ending(b, !mine);
			b[i] = ' ';
			best = mine ? Math.max(best, e) : Math.min(best, e);
		}
		return best == -2 || best == 2 ? 0 : best;
	}
	/** The square to take now (0 to 8, row by row from the top left), or -1 when the board is full. */
	static int bestMove(char[] b) {
		int at = -1, best = -2;
		for (int i = 0; i < 9; i++) if (b[i] == ' ') {
			b[i] = 'O';
			int e = ending(b, false);
			b[i] = ' ';
			if (e > best) { best = e; at = i; }
		}
		return at;
	}

	/**
	 * The board hangs on a wall, three by three: a square holds a piece (a frame) or is still free (a button to press).
	 * The puzzle moves first, so it is your turn whenever an odd number of pieces is on the board.
	 */
	private static void ticTacToe(Minecraft mc, List<Mark> out) {
		if (tick % 5 == 2) {
			tttMove = null; ttt = "ttt none";
			List<ItemFrame> frames = mc.level.getEntitiesOfClass(ItemFrame.class, mc.player.getBoundingBox().inflate(16), f -> piece(mc, f) != 0);
			if (!frames.isEmpty()) {
				Direction face = frames.getFirst().getDirection();
				BlockPos first = frames.getFirst().blockPosition();
				boolean alongX = face.getAxis() == Direction.Axis.Z;                 // frames that look along z hang on a wall that runs along x
				Map<BlockPos, Character> squares = new HashMap<>();
				if (face.getAxis() != Direction.Axis.Y) {
					for (ItemFrame f : frames) {
						BlockPos p = f.blockPosition();
						if (f.getDirection() == face && (alongX ? p.getZ() == first.getZ() : p.getX() == first.getX()) && p.distManhattan(first) <= 4) squares.put(p, piece(mc, f));
					}
					for (int dy = -2; dy <= 2; dy++) for (int da = -2; da <= 2; da++) {
						BlockPos p = alongX ? first.offset(da, dy, 0) : first.offset(0, dy, da);
						if (!squares.containsKey(p) && mc.level.getBlockState(p).is(BlockTags.BUTTONS)) squares.put(p, ' ');
					}
				}
				int lowY = Integer.MAX_VALUE, highY = Integer.MIN_VALUE, lowA = Integer.MAX_VALUE, highA = Integer.MIN_VALUE;
				for (BlockPos p : squares.keySet()) { int a = alongX ? p.getX() : p.getZ(); lowY = Math.min(lowY, p.getY()); highY = Math.max(highY, p.getY()); lowA = Math.min(lowA, a); highA = Math.max(highA, a); }
				if (squares.size() == 9 && highY - lowY == 2 && highA - lowA == 2) {
					char[] board = new char[9];
					BlockPos[] where = new BlockPos[9];
					int pieces = 0;
					for (Map.Entry<BlockPos, Character> e : squares.entrySet()) {
						int i = (highY - e.getKey().getY()) * 3 + (alongX ? e.getKey().getX() : e.getKey().getZ()) - lowA;
						board[i] = e.getValue(); where[i] = e.getKey();
						if (e.getValue() != ' ') pieces++;
					}
					ttt = "ttt " + pieces;
					if (pieces % 2 == 1 && winner(board) == 0) {
						int move = bestMove(board);
						if (move >= 0) { tttMove = where[move]; ttt += " move " + move / 3 + "," + move % 3; }
					}
				}
			}
		}
		if (tttMove != null) out.add(new Mark(new Vec3(tttMove.getX() + .5, tttMove.getY() + .8, tttMove.getZ() + .5), MarkerArt.MOVE));
	}

	/** For the tests: which piece the frame at a place holds. */
	public static void testPieces(Map<BlockPos, Character> pieces) { testPieces = pieces; }

	// ---------- Creeper Beams ----------

	private static final int[] BEAM_COLORS = {0xFFFF8A2A, 0xFF7CF0A0, 0xFFE08CFF, 0xFF5CE1E6};
	private static List<BlockPos[]> beams = List.of();
	private static String beamState = "beams none";

	private static Vec3 middle(BlockPos p) { return new Vec3(p.getX() + .5, p.getY() + .5, p.getZ() + .5); }

	/** How far a point is from the straight line between two others (only the piece between them counts). */
	private static double miss(Vec3 point, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double t = Math.clamp(point.subtract(a).dot(ab) / Math.max(1e-6, ab.lengthSqr()), 0, 1);
		return point.distanceTo(a.add(ab.scale(t)));
	}

	/**
	 * A creeper stands in the middle of the room and sea lanterns hang around it. Two lanterns belong together when the straight line
	 * between them goes through the creeper. A lantern that has been hit turns into prismarine; a pair of two prismarines is done.
	 * Each open pair gets a line and two frames in a color of its own.
	 */
	private static void creeperBeams(Minecraft mc, boolean everywhere) {
		if (tick % 20 == 7) {
			beams = List.of(); beamState = "beams none";
			Creeper creeper = null;
			for (Creeper c : mc.level.getEntitiesOfClass(Creeper.class, mc.player.getBoundingBox().inflate(40))) if (creeper == null || c.distanceToSqr(mc.player) < creeper.distanceToSqr(mc.player)) creeper = c;
			if (creeper != null) {
				Vec3 mid = creeper.getBoundingBox().getCenter();
				BlockPos o = creeper.blockPosition();
				List<BlockPos> lanterns = new ArrayList<>();
				for (BlockPos p : BlockPos.betweenClosed(o.offset(-15, -8, -15), o.offset(15, 12, 15))) {
					BlockState s = mc.level.getBlockState(p);
					if (s.is(Blocks.SEA_LANTERN) || s.is(Blocks.PRISMARINE)) lanterns.add(p.immutable());
				}
				if (lanterns.size() >= 2 && lanterns.size() <= 40) {
					record Line(BlockPos a, BlockPos b, double miss) {}
					List<Line> all = new ArrayList<>();
					for (int i = 0; i < lanterns.size(); i++) for (int j = i + 1; j < lanterns.size(); j++) {
						double m = miss(mid, middle(lanterns.get(i)), middle(lanterns.get(j)));
						if (m < 1.5) all.add(new Line(lanterns.get(i), lanterns.get(j), m));
					}
					all.sort(Comparator.comparingDouble(Line::miss));
					List<BlockPos[]> picked = new ArrayList<>();
					java.util.Set<BlockPos> used = new java.util.HashSet<>();
					for (Line l : all) {
						if (used.contains(l.a()) || used.contains(l.b())) continue;
						picked.add(new BlockPos[]{l.a(), l.b()}); used.add(l.a()); used.add(l.b());
						if (picked.size() == 4) break;
					}
					beams = picked;
				}
			}
		}
		int open = 0;
		for (int i = 0; i < beams.size(); i++) {
			BlockPos a = beams.get(i)[0], b = beams.get(i)[1];
			if (mc.level.getBlockState(a).is(Blocks.PRISMARINE) && mc.level.getBlockState(b).is(Blocks.PRISMARINE)) continue;
			open++;
			int color = BEAM_COLORS[i % BEAM_COLORS.length];
			GizmoProperties[] parts = {Gizmos.line(middle(a), middle(b), color, 3f), Gizmos.cuboid(new AABB(a).inflate(.03), GizmoStyle.stroke(color, 3f)), Gizmos.cuboid(new AABB(b).inflate(.03), GizmoStyle.stroke(color, 3f))};
			if (everywhere) for (GizmoProperties g : parts) g.setAlwaysOnTop();
		}
		if (!beams.isEmpty()) beamState = "beams " + open + "/" + beams.size();
	}

	// ---------- Teleport Maze ----------

	private static final Map<BlockPos, Boolean> PADS = new HashMap<>();          // a teleport pad of the room -> it is used up
	private static BlockPos padFirst, padLast;
	private static Vec3 lastPlace;
	private static String maze = "maze none";

	/** The teleport pad (an end portal frame) nearest to a place, about at the height of your feet and no further than this; null when there is none. */
	private static BlockPos pad(Minecraft mc, Vec3 at, double reach) {
		BlockPos best = null;
		for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at.x - reach, at.y - 1.2, at.z - reach), BlockPos.containing(at.x + reach, at.y + .5, at.z + reach)))
			if (mc.level.getBlockState(p).is(Blocks.END_PORTAL_FRAME) && (best == null || p.distToCenterSqr(at) < best.distToCenterSqr(at))) best = p.immutable();
		return best;
	}

	/**
	 * The maze is a set of small rooms with teleport pads, all on one level. A pad you step on throws you next to another pad; both are then
	 * known and of no more use. So every hop crosses two pads off, and when a single one is left, that is the way out.
	 * A hop shows as a sudden jump of your own place: nobody walks two blocks in one tick. The pad you leave is the one under your feet, the
	 * pad you land at is the one nearest to where you come out. The two pads in the middle of the room (the way in and the place you end up
	 * at) don't count; they are the only ones on the room's middle line.
	 */
	private static void teleportMaze(Minecraft mc, List<Mark> out, boolean everywhere) {
		Vec3 here = mc.player.position();
		if (lastPlace != null && here.distanceToSqr(lastPlace) > 4 && Math.abs(here.y - lastPlace.y) < 4) {
			BlockPos from = pad(mc, lastPlace, 1.3);
			if (from != null) {
				if (PADS.isEmpty()) padFirst = from;
				BlockPos o = BlockPos.containing(here);
				for (BlockPos p : BlockPos.betweenClosed(new BlockPos(o.getX() - 36, from.getY(), o.getZ() - 36), new BlockPos(o.getX() + 36, from.getY(), o.getZ() + 36)))
					if (mc.level.getBlockState(p).is(Blocks.END_PORTAL_FRAME)) PADS.putIfAbsent(p.immutable(), false);
				BlockPos to = null;
				for (BlockPos p : PADS.keySet()) if (!p.equals(from) && (to == null || p.distToCenterSqr(here) < to.distToCenterSqr(here))) to = p;
				PADS.put(from, true);
				if (to != null && to.distToCenterSqr(here) < 6 * 6) PADS.put(to, true);
			}
		}
		lastPlace = here;
		if (PADS.isEmpty()) { maze = "maze none"; return; }
		if (padFirst != null && padFirst.distToCenterSqr(here) > 70 * 70) { PADS.clear(); padFirst = padLast = null; maze = "maze none"; return; }
		int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
		for (BlockPos p : PADS.keySet()) { x0 = Math.min(x0, p.getX()); x1 = Math.max(x1, p.getX()); z0 = Math.min(z0, p.getZ()); z1 = Math.max(z1, p.getZ()); }
		int used = 0, left = 0;
		BlockPos open = null;
		for (Map.Entry<BlockPos, Boolean> e : PADS.entrySet()) {
			BlockPos p = e.getKey();
			boolean middle = (x0 + x1) % 2 == 0 && p.getX() == (x0 + x1) / 2 || (z0 + z1) % 2 == 0 && p.getZ() == (z0 + z1) / 2;
			if (e.getValue()) {
				used++;
				GizmoProperties g = Gizmos.cuboid(new AABB(p).inflate(.02), GizmoStyle.strokeAndFill(0xFFFF5A4F, 2.5f, 0x55FF5A4F));
				if (everywhere) g.setAlwaysOnTop();
			} else if (!middle) { left++; open = p; }
		}
		// the real room has 30 pads; with fewer in sight the last one can't be told yet
		padLast = left == 1 && (PADS.size() >= 30 || GuiMod.pretend) ? open : null;
		maze = "maze " + used + " used" + (padLast != null ? ", last one found" : "") + (GuiMod.pretend ? "" : " of " + PADS.size());
		if (padLast != null) {
			out.add(new Mark(top(mc, padLast), MarkerArt.PAD));
			GizmoProperties g = Gizmos.cuboid(new AABB(padLast).inflate(.02), GizmoStyle.strokeAndFill(0xFF57E05A, 3f, 0x5557E05A));
			if (everywhere) g.setAlwaysOnTop();
		}
	}

	// ---------- the mobs you must kill ----------

	private static int mobMarks;

	/**
	 * In a dungeon, the mobs that have to die before a room counts as cleared carry a star in front of their name. Each of them gets a
	 * gold star over its name tag. The three mini-bosses that walk around looking like players get a skull, and every bat (a bat is
	 * always a secret) gets the bat. Only the nearest one is also shown at the edge of the screen, so that the last mob of a room is easy to find.
	 */
	private static int hiddenBats, hiddenBatsNoted, ghosts, keyless;

	/** What is known of a name tag: when its mob was last seen under it, and since when nothing is under it although you are near enough to see. */
	private static final class Tag { long bodyAt, emptySince; }
	private static final Map<Integer, Tag> TAGS = new HashMap<>();
	private static double bodyRange;
	/** Name tags of mobs near you, as they were looked at last, and those of dead ones that are hidden now. */
	private static List<ArmorStand> stands = List.of();
	private static final Set<Integer> HIDDEN = new HashSet<>();
	private static final java.util.regex.Pattern HEALTH = java.util.regex.Pattern.compile("\\d[\\d.,]*[kKmMbB]?\\s*\u2764\\s*$");
	private static Object tagLevel;

	/**
	 * Hypixel sometimes leaves the name tag of a dead mob hanging in the air. So a tag alone is not enough: there must be a living body under it.
	 * Every body belongs to one tag only, the nearest, so a mob that walks by does not wake up a dead one's tag.
	 */
	private static void alive(Minecraft mc, List<ArmorStand> tags, List<LivingEntity> bodies) {
		if (tagLevel != mc.level) { tagLevel = mc.level; TAGS.clear(); HOMES.clear(); HIDDEN.clear(); bodyRange = 0; }
		record Pair(ArmorStand tag, LivingEntity body, double far) {}
		List<Pair> pairs = new ArrayList<>();
		for (LivingEntity b : bodies) {
			if (!(b instanceof Player)) bodyRange = Math.max(bodyRange, b.position().subtract(mc.player.position()).horizontalDistance());
			AABB box = b.getBoundingBox();
			for (ArmorStand t : tags) {
				double far = Math.hypot(t.getX() - b.getX(), t.getZ() - b.getZ());
				if (far < 1.6 && t.getY() > box.minY - 2 && t.getY() < box.maxY + 2.5) pairs.add(new Pair(t, b, far));
			}
		}
		pairs.sort(Comparator.comparingDouble(Pair::far));
		Set<Integer> usedTags = new HashSet<>(), usedBodies = new HashSet<>();
		long now = System.currentTimeMillis();
		for (Pair p : pairs) if (!usedBodies.contains(p.body().getId()) && !usedTags.contains(p.tag().getId())) {
			usedBodies.add(p.body().getId()); usedTags.add(p.tag().getId());
			Tag t = TAGS.computeIfAbsent(p.tag().getId(), k -> new Tag());
			t.bodyAt = now; t.emptySince = 0;
		}
		Set<Integer> here = new HashSet<>();
		for (ArmorStand a : tags) {
			here.add(a.getId());
			if (usedTags.contains(a.getId())) continue;
			Tag t = TAGS.computeIfAbsent(a.getId(), k -> new Tag());
			// far away the game shows you tags but no bodies yet: there an empty tag says nothing
			boolean near = a.position().subtract(mc.player.position()).horizontalDistance() < Math.clamp(bodyRange - 6, 20, 42);
			if (!near) t.emptySince = 0; else if (t.emptySince == 0) t.emptySince = now;
			if (t.emptySince != 0 && now - t.emptySince > 600) t.bodyAt = -1;
		}
		TAGS.keySet().retainAll(here);
	}

	private static String tagText(ArmorStand a) { return a.getCustomName() == null ? "" : words(a); }
	/** The words on a name tag without their colors. Hundreds of tags hang in a dungeon and are asked for many times: each one is only put together again when Hypixel changes it. */
	private static final Map<Integer, Object[]> WORDS = new HashMap<>();
	private static String words(Entity e) {
		net.minecraft.network.chat.Component name = e.getCustomName();
		if (name == null) return "";
		Object[] known = WORDS.get(e.getId());
		if (known != null && known[0] == name) return (String) known[1];
		if (WORDS.size() > 3000) WORDS.clear();
		String s = name.getString();
		if (s.indexOf('\u00A7') >= 0) s = s.replaceAll("\u00A7.", "");
		WORDS.put(e.getId(), new Object[]{name, s});
		return s;
	}
	/** The tag of a mob: with its star or its health. Keys, chests, signs and the numbers of your hits are none; they would only take a mob away from its tag. */
	private static boolean mobTag(ArmorStand a) { String s = tagText(a); return s.contains("\u272F") || HEALTH.matcher(s).find(); }

	/** What stands around you: the name tags of mobs, and everything alive that could belong to one. */
	private static void look(Minecraft mc) {
		List<ArmorStand> tags = new ArrayList<>();
		List<LivingEntity> bodies = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e.distanceToSqr(mc.player) > 64 * 64) continue;
			if (e instanceof ArmorStand a) { if (mobTag(a)) tags.add(a); continue; }
			// real people have an id of the fourth version; the mobs that look like players do not
			if (e instanceof LivingEntity l && l.isAlive() && l.deathTime == 0 && !(e instanceof net.minecraft.world.entity.ambient.Bat) && !(e instanceof Player && e.getUUID().version() == 4)) bodies.add(l);
		}
		stands = tags;
		alive(mc, tags, bodies);
	}

	/**
	 * The name tags dead mobs left behind are not drawn: only those with health in them, near you, with nothing alive under them for a second.
	 * This changes only your own picture; the tag comes back at once when something alive stands under it.
	 */
	private static void hideGhosts(boolean on) {
		long now = System.currentTimeMillis();
		for (ArmorStand a : stands) {
			Tag t = TAGS.get(a.getId());
			boolean ghost = on && t != null && t.bodyAt < 0 && (t.emptySince == 0 || now - t.emptySince > 1000) && HEALTH.matcher(tagText(a)).find();
			if (ghost && a.isCustomNameVisible()) { a.setCustomNameVisible(false); HIDDEN.add(a.getId()); }
			else if (!ghost && HIDDEN.remove(a.getId())) a.setCustomNameVisible(true);
		}
	}
	/** For the tests: the tags that are hidden now. */
	public static String testHidden() { return stands.stream().filter(a -> HIDDEN.contains(a.getId()) && !a.isCustomNameVisible()).map(Finders::tagText).sorted().collect(java.util.stream.Collectors.joining(", ")); }

	/** Where a mob was seen first: that room is its own, also when it runs after you into the next one. */
	private static final Map<Integer, Vec3> HOMES = new HashMap<>();
	private static Vec3 home(Entity e) { return HOMES.computeIfAbsent(e.getId(), k -> e.position()); }

	/** Mobs only matter for the key: those in rooms that can't drop the next one get no marker, unless you want them all. */
	private static boolean wanted(Entity e) {
		if (GuiMod.config().mobsEverywhere) return true;
		Vec3 h = home(e);
		if (Dungeon.keyRoomAt(h.x, h.z)) return true;
		keyless++;
		return false;
	}

	/** The mob of this tag still lives, as far as anyone can tell from here. */
	private static boolean living(Minecraft mc, ArmorStand a) {
		Tag t = TAGS.get(a.getId());
		boolean dead = t != null && (t.bodyAt < 0 || t.bodyAt == 0 && t.emptySince != 0) || Dungeon.clearedAt(home(a).x, home(a).z);
		if (dead) ghosts++;
		return !dead;
	}
	private static void mobs(Minecraft mc, List<Mark> out) {
		List<Mark> found = new ArrayList<>();
		hiddenBats = ghosts = keyless = 0;
		List<Vec3> bosses = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e.distanceToSqr(mc.player) > 64 * 64 || e instanceof ArmorStand) continue;
			String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
			AABB b = e.getBoundingBox();
			// a door that opens is drawn by Hypixel with bats nobody sees, one under each of its blocks: those are no secrets
			if (type.equals("bat")) { if (e.isInvisible() || e.isVehicle() || e.isPassenger()) hiddenBats++; else found.add(new Mark(new Vec3(e.getX(), b.maxY + .2, e.getZ()), MarkerArt.SECRET_BAT)); }
			else if (type.equals("player")) {
				String name = e.getName().getString();
				if (name.equals("Lost Adventurer") || name.equals("Shadow Assassin") || name.equals("Diamond Guy")) { bosses.add(e.position()); if (e.isAlive() && wanted(e)) found.add(new Mark(new Vec3(e.getX(), b.maxY + .6, e.getZ()), MarkerArt.MINIBOSS)); }
			}
		}
		for (ArmorStand a : stands) {
			if (!tagText(a).contains("\u272F") || !living(mc, a) || !wanted(a)) continue;
			boolean boss = false;
			for (Vec3 v : bosses) if ((v.x - a.getX()) * (v.x - a.getX()) + (v.z - a.getZ()) * (v.z - a.getZ()) < 4) boss = true;
			if (!boss) found.add(new Mark(new Vec3(a.getX(), a.getBoundingBox().maxY + .7, a.getZ()), MarkerArt.STARRED));
		}
		Vec3 eye = mc.player.getEyePosition();
		found.sort(Comparator.comparingDouble(m -> m.at().distanceToSqr(eye)));
		// a dungeon is full of mobs: only the nearest get a marker, so they never crowd out the doors, the keys and the secrets
		int shownMobs = Math.min(found.size(), MOST_MOBS);
		for (int i = 0; i < shownMobs; i++) { Mark m = found.get(i); out.add(new Mark(m.at(), m.kind(), null, true, "", 0, 0, i == 0)); }
		mobMarks = shownMobs;
		if (hiddenBats > hiddenBatsNoted && !GuiMod.pretend) { hiddenBatsNoted = hiddenBats; if (hiddenBats > 0) GuiMod.LOG.info("[Skyblock Progression GUI] mobs: {} bats that cannot be seen or that carry something were left out", hiddenBats); }
	}

	private static int doorMarks, doorKeys, doorDrops;

	/**
	 * The doors that are still shut: a lock over every wither door and a red lock over the blood door. Where they are comes from the map
	 * Hypixel gives you (it draws a locked door black or red), so only doors next to a room your team has found are known. Once Hypixel
	 * says a key was picked up, the door it fits says KEY. The nearest door also shows at the edge of the screen.
	 * A key that a mob dropped and that still lies there gets a marker too ("PICK UP").
	 */
	private static void doors(Minecraft mc, List<Mark> out) {
		List<Dungeon.Door> shut = Dungeon.shutDoors();
		Vec3 eye = mc.player.getEyePosition();
		Dungeon.Door near = null;
		for (Dungeon.Door d : shut) if (near == null || eye.distanceToSqr(d.x(), d.y(), d.z()) < eye.distanceToSqr(near.x(), near.y(), near.z())) near = d;
		int keys = 0;
		for (Dungeon.Door d : shut) {
			boolean key = Dungeon.keyFor(d.blood());
			if (key) keys++;
			out.add(new Mark(new Vec3(d.x(), d.y(), d.z()), d.blood() ? MarkerArt.DOOR_BLOOD : MarkerArt.DOOR_WITHER, null, true, key ? "KEY" : "", 0xFF57E05A, 0, d == near));
		}
		doorMarks = shut.size();
		doorKeys = keys;
		// a key that lies on the ground, by the name Hypixel floats over it: go and pick it up
		int drops = 0;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand a) || a.getCustomName() == null || e.distanceToSqr(mc.player) > 96 * 96) continue;
			String name = words(a).trim();
			if (!name.equals("Wither Key") && !name.equals("Blood Key")) continue;
			drops++;
			out.add(new Mark(new Vec3(a.getX(), a.getY() + 1.3, a.getZ()), name.startsWith("Blood") ? MarkerArt.KEY_BLOOD : MarkerArt.KEY_WITHER, null, true, "PICK UP", name.startsWith("Blood") ? 0xFFFF6B6B : 0xFFFFD75A, 0, true));
		}
		doorDrops = drops;
	}

	// ---------- Ice Fill and Boulder: two boards that are read from the blocks of the room ----------

	/** One ice floor of the Ice Fill room: its height, its corner, how many squares wide it is, the squares you can't step on, and the way you walk across it. A square is row * size + column, rows along x. */
	private record Ice(int y, int x, int z, int size, boolean[][] blocked, String key) {
		Vec3 spot(int square) { return new Vec3(x + square / size + .5, y + 1.07, z + square % size + .5); }
		BlockPos floor(int square) { return new BlockPos(x + square / size, y, z + square % size); }
	}
	/** The Boulder room's board: the middle of its first row (the row in front of the chest), the way its rows run away from the chest, and where the boulders stand. */
	private record Field(BlockPos first, int dx, int dz, boolean[][] boxes) {
		BlockPos square(int row, int col) { return first.offset(dx * 3 * row - dz * 3 * (col - 3), 0, dz * 3 * row + dx * 3 * (col - 3)); }
		BlockPos square(int square) { return square(square / 7, square % 7); }
	}
	private static List<Ice> ices = List.of();
	private static Field field;
	private static String fieldKey = "", iceState = "ice none", boulderState = "boulder none";
	private static final Map<String, int[]> SOLVED = new ConcurrentHashMap<>();          // a board -> its answer; an empty one when there is none
	private static final Set<String> THINKING = ConcurrentHashMap.newKeySet();

	private static long xz(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }
	private static boolean boulder(Minecraft mc, BlockPos p) { BlockState s = mc.level.getBlockState(p); return s.is(Blocks.BIRCH_PLANKS) || s.is(Blocks.JUNGLE_PLANKS); }

	/** Thinks about a board away from the game, so the game never waits for it. */
	private static void think(String key, java.util.function.Supplier<int[]> how) {
		if (SOLVED.containsKey(key) || !THINKING.add(key)) return;
		if (SOLVED.size() > 60) SOLVED.clear();
		CompletableFuture.runAsync(() -> {
			int[] answer = null;
			try { answer = how.get(); } catch (RuntimeException e) { GuiMod.LOG.warn("A puzzle board could not be worked out", e); }
			SOLVED.put(key, answer == null ? new int[0] : answer);
			THINKING.remove(key);
		});
	}

	/**
	 * Once a second: looks at the blocks around you for the two board puzzles.
	 * <p>
	 * Ice Fill has three square floors of ice, 3, 5 and 7 squares wide, each one a step higher than the one before. You walk from the small
	 * one to the large one, in at the middle of one side and out at the middle of the other, and must step on every square once.
	 * A square with a block on it can't be stepped on. To be sure it is that room, at least two such floors must be there.
	 * <p>
	 * Boulder has a chest, and in front of it a board of seven by seven squares, three blocks each, with boulders of planks on some of them.
	 */
	private static void readRoom(Minecraft mc) {
		BlockPos o = mc.player.blockPosition();
		Map<Integer, Set<Long>> floors = new HashMap<>();
		List<BlockPos> chests = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(o.offset(-30, -6, -30), o.offset(30, 6, 30))) {
			BlockState s = mc.level.getBlockState(p);
			if (s.isAir()) continue;
			if (s.is(BlockTags.ICE)) { if (mc.level.getBlockState(p.above()).isAir()) floors.computeIfAbsent(p.getY(), k -> new java.util.HashSet<>()).add(xz(p.getX(), p.getZ())); }
			else if (s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST)) chests.add(p.immutable());
		}

		List<Ice> found = new ArrayList<>();
		for (Map.Entry<Integer, Set<Long>> e : floors.entrySet()) {
			Set<Long> left = e.getValue();
			while (!left.isEmpty()) {
				long any = left.iterator().next();
				left.remove(any);
				ArrayDeque<Long> todo = new ArrayDeque<>(List.of(any));
				List<Long> piece = new ArrayList<>();
				int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
				while (!todo.isEmpty()) {
					long k = todo.poll();
					int x = (int) (k >> 32), z = (int) k;
					piece.add(k);
					x0 = Math.min(x0, x); x1 = Math.max(x1, x); z0 = Math.min(z0, z); z1 = Math.max(z1, z);
					for (long n : new long[]{xz(x + 1, z), xz(x - 1, z), xz(x, z + 1), xz(x, z - 1)}) if (left.remove(n)) todo.add(n);
				}
				int size = x1 - x0 + 1;
				if (size != z1 - z0 + 1 || size != 3 && size != 5 && size != 7 || piece.size() * 2 < size * size) continue;
				boolean[][] blocked = new boolean[size][size];
				for (boolean[] row : blocked) Arrays.fill(row, true);
				for (long k : piece) blocked[(int) (k >> 32) - x0][(int) k - z0] = false;
				found.add(new Ice(e.getKey(), x0, z0, size, blocked, ""));
			}
		}
		found.sort(Comparator.comparingInt(Ice::size));
		List<Ice> ready = new ArrayList<>();
		if (found.size() >= 2 && found.getFirst().size() < found.getLast().size() && found.getFirst().y() < found.getLast().y()) {
			Ice small = found.getFirst(), large = found.getLast();
			double wx = large.x() + large.size() / 2.0 - small.x() - small.size() / 2.0, wz = large.z() + large.size() / 2.0 - small.z() - small.size() / 2.0;
			int dx = Math.abs(wx) >= Math.abs(wz) ? (wx > 0 ? 1 : -1) : 0, dz = dx != 0 ? 0 : wz > 0 ? 1 : -1;
			for (Ice f : found) {
				int n = f.size(), mid = n / 2;
				int fromRow = dx > 0 ? 0 : dx < 0 ? n - 1 : mid, fromCol = dz > 0 ? 0 : dz < 0 ? n - 1 : mid, toRow = dx > 0 ? n - 1 : dx < 0 ? 0 : mid, toCol = dz > 0 ? n - 1 : dz < 0 ? 0 : mid;
				StringBuilder key = new StringBuilder("ice:" + f.y() + ":" + f.x() + ":" + f.z() + ":" + dx + ":" + dz + ":");
				for (boolean[] row : f.blocked()) for (boolean b : row) key.append(b ? '#' : '.');
				ready.add(new Ice(f.y(), f.x(), f.z(), n, f.blocked(), key.toString()));
				think(key.toString(), () -> Puzzles.walk(f.blocked(), fromRow, fromCol, toRow, toCol));
			}
		}
		ices = ready;

		Field best = null;
		int most = 3;
		for (BlockPos chest : chests) for (Direction d : Direction.Plane.HORIZONTAL) {
			int dx = d.getStepX(), dz = d.getStepZ(), quick = 0;
			Field rough = new Field(chest.relative(d, 5), dx, dz, null);
			for (int sq = 0; sq < 49; sq++) if (boulder(mc, rough.square(sq))) quick++;
			if (quick < 4) continue;
			for (int a : new int[]{0, -1, 1}) for (int b : new int[]{0, -1, 1}) {       // the chest may stand a block off the middle: the fit with the most whole boulders is the board
				Field f = new Field(chest.offset(dx * (5 + a) - dz * b, 0, dz * (5 + a) + dx * b), dx, dz, new boolean[7][7]);
				int n = 0;
				for (int sq = 0; sq < 49; sq++) {
					BlockPos p = f.square(sq);
					if (boulder(mc, p) && boulder(mc, p.north()) && boulder(mc, p.south()) && boulder(mc, p.east()) && boulder(mc, p.west())) { f.boxes()[sq / 7][sq % 7] = true; n++; }
				}
				if (n > most) { most = n; best = f; }
			}
		}
		field = best;
		fieldKey = "";
		if (best != null) {
			double rx = mc.player.getX() - best.first().getX() - .5, rz = mc.player.getZ() - best.first().getZ() - .5;
			int row = (int) Math.round((rx * best.dx() + rz * best.dz()) / 3), col = (int) Math.round((-rx * best.dz() + rz * best.dx()) / 3) + 3;
			if (row >= 1) {                                                             // in the first row you are through
				boolean inside = row <= 6 && col >= 0 && col <= 6 && !best.boxes()[row][col];
				int startRow = inside ? row : 6, startCol = inside ? col : -1;
				StringBuilder key = new StringBuilder("boulder:" + best.first().asLong() + ":" + best.dx() + ":" + best.dz() + ":" + startRow + ":" + startCol + ":");
				for (boolean[] r : best.boxes()) for (boolean b : r) key.append(b ? '#' : '.');
				fieldKey = key.toString();
				boolean[][] boxes = best.boxes();
				think(fieldKey, () -> Puzzles.push(boxes, startRow, startCol));
			}
		}
	}

	/** Ice Fill: the walk over each floor. What you have walked already (the ice there is packed) is left out, and your next step is an arrow. */
	private static void iceFill(Minecraft mc, boolean everywhere) {
		int floors = 0, steps = 0;
		for (Ice f : ices) {
			int[] walk = SOLVED.get(f.key());
			if (walk == null || walk.length < 2) continue;
			floors++; steps += walk.length - 1;
			boolean next = true;
			for (int i = 0; i + 1 < walk.length; i++) {
				if (mc.level.getBlockState(f.floor(walk[i + 1])).is(Blocks.PACKED_ICE)) continue;
				GizmoProperties g = next ? Gizmos.arrow(f.spot(walk[i]), f.spot(walk[i + 1]), 0xFFFFFFFF, 5f) : Gizmos.line(f.spot(walk[i]), f.spot(walk[i + 1]), 0xFF6FD3FF, 4f);
				if (everywhere) g.setAlwaysOnTop();
				next = false;
			}
		}
		iceState = ices.isEmpty() ? "ice none" : "ice " + floors + " of " + ices.size() + " floors, " + steps + " steps";
	}

	/** Boulder: the way to the far side that pushes the fewest boulders, a frame around the boulder to push next and a marker on its button. */
	private static void boulders(Minecraft mc, List<Mark> out, boolean everywhere) {
		Field f = field;
		if (f == null) { boulderState = "boulder none"; return; }
		int[] way = fieldKey.isEmpty() ? null : SOLVED.get(fieldKey);
		if (way == null) { boulderState = fieldKey.isEmpty() ? "boulder through" : "boulder thinking"; return; }
		if (way.length == 0) { boulderState = "boulder no way"; return; }
		int push = Puzzles.firstPush(f.boxes(), way);
		boulderState = "boulder " + Puzzles.pushes(f.boxes(), way) + " pushes";
		if (push < 0) return;                                                           // the way is open: nothing to show
		for (int i = 0; i + 1 < way.length; i++) {
			Vec3 a = Vec3.atBottomCenterOf(f.square(way[i])).add(0, .12, 0), b = Vec3.atBottomCenterOf(f.square(way[i + 1])).add(0, .12, 0);
			GizmoProperties g = i == push ? Gizmos.arrow(a, b, 0xFFFF7A3D, 4f) : Gizmos.line(a, b, 0xFFFFC98A, 3f);
			if (everywhere) g.setAlwaysOnTop();
		}
		BlockPos from = f.square(way[push]), box = f.square(way[push + 1]);
		int sx = Integer.signum(box.getX() - from.getX()), sz = Integer.signum(box.getZ() - from.getZ());
		BlockPos face = box.offset(-2 * sx, 0, -2 * sz), button = null;
		for (int h = 0; h <= 2 && button == null; h++) for (int side : new int[]{0, -1, 1}) {
			BlockPos p = face.offset(-sz * side, h, sx * side);
			if (mc.level.getBlockState(p).is(BlockTags.BUTTONS)) { button = p; break; }
		}
		Vec3 at = button != null ? Vec3.atCenterOf(button).add(sx * .3, .3, sz * .3) : new Vec3(face.getX() + .5 + sx * .4, face.getY() + 1.5, face.getZ() + .5 + sz * .4);
		out.add(new Mark(at, MarkerArt.BUTTON));
		GizmoProperties g = Gizmos.cuboid(new AABB(box).inflate(1.03, 0, 1.03).expandTowards(0, 2.03, 0), GizmoStyle.stroke(0xFFFF7A3D, 3f));
		if (everywhere) g.setAlwaysOnTop();
	}

	// ---------- the secrets of the room, from an add-on that knows the rooms ----------

	private static int secretMarks;
	private static final Map<String, Integer> SECRET_KINDS = Map.ofEntries(Map.entry("chest", MarkerArt.CHEST), Map.entry("item", MarkerArt.SECRET_ITEM), Map.entry("bat", MarkerArt.SECRET_BAT),
		Map.entry("wither", MarkerArt.SECRET_WITHER), Map.entry("lever", MarkerArt.LEVER), Map.entry("superboom", MarkerArt.SECRET_BOOM), Map.entry("entrance", MarkerArt.SECRET_ENTRANCE),
		Map.entry("stonk", MarkerArt.SECRET_STONK), Map.entry("aotv", MarkerArt.SECRET_AOTV), Map.entry("pearl", MarkerArt.SECRET_PEARL), Map.entry("prince", MarkerArt.SECRET_PRINCE),
		Map.entry("key", MarkerArt.SECRET_KEY), Map.entry("fairysoul", MarkerArt.SECRET_FAIRY));

	/**
	 * Every secret that is still open in the room you are in and in those you have been in, as an add-on hands it over (Extras.marks: place, color, name, and from newer
	 * add-ons its kind, its number and whether it is the nearest one). Each gets the marker of its kind; the number over it ties a lever
	 * or a way in to its secret. So that the edge of the screen doesn't fill up, only the nearest secret is also shown there.
	 */
	private static void secrets(List<Mark> out) {
		secretMarks = 0;
		for (Object[] m : Extras.marks()) {
			try {
				String name = String.valueOf(m[4]).toLowerCase(java.util.Locale.ROOT).replace(" ", ""), kind = m.length > 5 ? String.valueOf(m[5]) : "";
				Integer art = SECRET_KINDS.get(kind);
				if (art == null) for (Map.Entry<String, Integer> e : SECRET_KINDS.entrySet()) if (name.contains(e.getKey())) art = e.getValue();
				boolean edge = m.length > 7 ? Boolean.TRUE.equals(m[7]) : secretMarks == 0;
				out.add(new Mark(new Vec3(num(m[0]), num(m[1]) + .45, num(m[2])), art == null ? MarkerArt.MOVE : art, null, true, m.length > 6 ? String.valueOf(m[6]) : "", 0xFFFFFFFF, 0, edge));
				secretMarks++;
			} catch (RuntimeException e) { /* a mark from another version of the add-on: leave it out */ }
		}
	}

	// ---------- hints from an add-on, for the puzzles that need the room's plan ----------

	private static volatile List<Object[]> hintLines = List.of();
	private static int hinted, wayMarks;
	private static double num(Object o) { return ((Number) o).doubleValue(); }

	/** The lines of text an add-on's puzzle hints add to the dungeon corner; none while the puzzle helpers are off. */
	static List<Object[]> hintLines() { return hintLines; }

	/** Draws what an add-on worked out (see Extras.hints): markers with words or a countdown over them, and lines. */
	private static void hints(List<Mark> out, boolean everywhere) {
		List<Object[]> texts = new ArrayList<>();
		int n = 0;
		for (Object[] h : Extras.hints()) {
			try {
				switch (String.valueOf(h[0])) {
					case "text" -> {
						String words = String.valueOf(h[1]);
						long left = h.length > 3 ? ((Number) h[3]).longValue() - System.currentTimeMillis() : 0;
						texts.add(new Object[]{words.replace("{t}", left > 0 ? String.format(java.util.Locale.ROOT, "%.1fs", left / 1000.0) : "NOW"), (Integer) h[2]});
					}
					case "mark" -> out.add(new Mark(new Vec3(num(h[1]), num(h[2]), num(h[3])), "lever".equals(h[4]) ? MarkerArt.LEVER : MarkerArt.ANSWER, null, true, String.valueOf(h[5]), (Integer) h[6], ((Number) h[7]).longValue()));
					case "line" -> {
						Vec3 a = new Vec3(num(h[1]), num(h[2]), num(h[3])), b = new Vec3(num(h[4]), num(h[5]), num(h[6]));
						GizmoProperties g = Boolean.TRUE.equals(h[8]) ? Gizmos.arrow(a, b, (Integer) h[7], 5f) : Gizmos.line(a, b, (Integer) h[7], 4f);
						if (everywhere) g.setAlwaysOnTop();
					}
					default -> n--;
				}
				n++;
			} catch (RuntimeException e) { /* a hint from another version of the add-on: leave it out */ }
		}
		hinted = n;
		hintLines = texts;
	}

	/** Another island is another world: nothing that was found on the last one counts here, and the numbers of its creatures belong to others now. */
	private static void newWorld(Minecraft mc) {
		beamWorld = mc.level;
		STILL.clear(); REMEMBERED.clear();
		MUSHROOMS.clear(); BUGS.clear(); PLANTS.clear(); NODES.clear(); NODE_SPARKS.clear();
		CORPSES.clear(); CORPSE_OF.clear(); CORPSE_KINDS.clear(); CORPSES_SEEN.clear(); CORPSES_DONE.clear();
		EGGS.clear(); EGG_OF.clear(); EGG_KINDS.clear(); EGGS_DONE.clear();
		WORDS.clear();
		island = ""; tick = 0; marks = List.of();
	}
	/** For the tests: as if you had just changed to another island. */
	public static void testNewWorld() { beamWorld = null; }

	/** Once per game tick: works out where the markers are. They are drawn with every picture of the game, so they stay steady while you move. */
	static void tick(Minecraft mc) {
		Config c = GuiMod.config();
		if (mc.level == null || mc.player == null || !GuiMod.active()) { MUSHROOMS.clear(); BUGS.clear(); PLANTS.clear(); puzzle = ""; shown = 0; marks = List.of(); blazeLine = null; return; }
		if (mc.level != beamWorld) newWorld(mc);
		if (tick++ % 40 == 0) island = island(mc);
		if (tick % 20 == 1 && (c.findMushrooms || c.findPlants)) learn(mc);
		long now = System.currentTimeMillis();
		List<Mark> out = new ArrayList<>();
		Vec3[] line = null;

		if (c.findPuzzles && (Side.dungeon || GuiMod.pretend)) { line = blaze(mc, out); weirdo(mc, out, now); ticTacToe(mc, out); creeperBeams(mc, c.findEverywhere); teleportMaze(mc, out, c.findEverywhere);
			if (tick % 20 == 13) readRoom(mc);
			iceFill(mc, c.findEverywhere); boulders(mc, out, c.findEverywhere); hints(out, c.findEverywhere); }
		else { puzzle = ""; weirdo = ""; weirdoChest = null; tttMove = null; ttt = "ttt none"; beams = List.of(); beamState = "beams none"; PADS.clear(); padFirst = padLast = null; lastPlace = null; maze = "maze none"; ices = List.of(); field = null; fieldKey = ""; iceState = "ice none"; boulderState = "boulder none"; hintLines = List.of(); hinted = 0; }

		if (c.findMushrooms) {
			MUSHROOMS.entrySet().removeIf(e -> now - e.getValue() > MUSHROOM_STAYS || !mushroom(mc.level.getBlockState(e.getKey())));
			for (BlockPos p : MUSHROOMS.keySet()) out.add(new Mark(top(mc, p), MarkerArt.MUSHROOM, mushroom(mc, p), true));
		} else MUSHROOMS.clear();

		if (c.findEggs) eggs(mc, out); else { EGGS.clear(); EGG_OF.clear(); }

		if (c.findBugs) {
			BUGS.values().removeIf(t -> now - t > BUG_STAYS);
			for (Vec3 v : BUGS.keySet()) out.add(new Mark(v.add(0, .2, 0), MarkerArt.BUG));
		} else BUGS.clear();

		if (c.findCritters) critters(mc, out); else critters = 0;
		if (c.findMyths) myths(mc, out); else myths = 0;
		if (c.findBall) ball(mc, c.findEverywhere); else { BALL_TRACK.clear(); ballPoints = 0; }

		if (c.findMining) {
			NODES.entrySet().removeIf(e -> now - e.getValue() > 5000 || mc.level.getBlockState(e.getKey()).isAir());
			for (BlockPos p : NODES.keySet()) out.add(new Mark(top(mc, p), MarkerArt.ENDNODE));
			corpses(mc, out);
		} else { NODES.clear(); NODE_SPARKS.clear(); CORPSES.clear(); CORPSE_OF.clear(); }

		if (c.findPlants && (galatea() || torrhus())) {
			plants(mc);
			for (Map.Entry<BlockPos, Integer> e : PLANTS.entrySet()) out.add(new Mark(top(mc, e.getKey()), e.getValue()));
		} else PLANTS.clear();

		wayMarks = 0;
		if (!Side.dungeon) for (Object[] m : Extras.way()) {
			try { out.add(new Mark(new Vec3(num(m[0]), num(m[1]) + .45, num(m[2])), SECRET_KINDS.getOrDefault(String.valueOf(m[3]), MarkerArt.MOVE), null, true, String.valueOf(m[4]), 0xFFFF9DF0, 0)); wayMarks++; } catch (RuntimeException e) { /* from another version of the chart mod: leave it out */ }
		}
		if (c.secretMarkers && (Side.dungeon || GuiMod.pretend)) secrets(out); else secretMarks = 0;
		// the crowd in the boss room looks like the mini-bosses, but it only watches
		boolean rooms = (Side.dungeon || GuiMod.pretend) && !Dungeon.atBoss();
		if (rooms && (c.mobMarkers || c.hideDeadTags || !HIDDEN.isEmpty())) { look(mc); hideGhosts(c.hideDeadTags); }
		if (c.mobMarkers && rooms) mobs(mc, out); else mobMarks = 0;
		if (c.livid()) { Livid.tick(mc); if (Livid.at() != null) out.add(new Mark(Livid.at(), MarkerArt.LIVID + Livid.color(), null, true, "REAL LIVID", Livid.TEXT[Livid.color()], 0)); }
		if (c.doorMarkers && (Side.dungeon || GuiMod.pretend)) doors(mc, out); else doorMarks = doorKeys = doorDrops = 0;

		Vec3 eye = mc.player.getEyePosition();
		out.sort(Comparator.comparingDouble(m -> m.at().distanceToSqr(eye)));
		List<Mark> everything = new ArrayList<>(out);                  // also the far ones that get no marker: they still get a beam
		if (out.size() > MOST) {
			// too many to draw: the nearest stay. Doors and keys always stay, however far they are: they are what you are looking for.
			List<Mark> keep = new ArrayList<>(out.subList(0, MOST));
			for (Mark m : out.subList(MOST, out.size())) if (m.kind() == MarkerArt.DOOR_WITHER || m.kind() == MarkerArt.DOOR_BLOOD || m.kind() == MarkerArt.KEY_WITHER || m.kind() == MarkerArt.KEY_BLOOD) keep.add(m);
			out = keep;
		}
		if (!c.findEverywhere) for (int i = 0; i < out.size(); i++) {      // only what you could see: nothing solid between your eyes and the thing
			Mark m = out.get(i);
			var hit = mc.level.clip(new ClipContext(eye, m.at(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
			boolean door = m.kind() == MarkerArt.DOOR_WITHER || m.kind() == MarkerArt.DOOR_BLOOD;        // a door is three blocks thick: seeing its face is seeing it
			out.set(i, m.seen(hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(m.at()) < (door ? 9 : 2.25)));
		}
		java.util.Collections.reverse(out);                               // the far ones first, so the near ones are drawn over them
		shown = out.size();
		marks = out;
		// A beam of light stands on every thing the finders know of, from the thing up into the sky, so its place shows from as far as the game draws.
		// It goes out when you are close: there the marker itself shows the place. A thing that stood still and then left the list because you walked
		// away (the server stops sending far things) keeps its beam, until you come back near it. Our own look: a wide soft beam with a thin bright
		// line in its middle. Like the light of a real beacon it is hidden by the blocks in front of it. Only things you are allowed to see get one. (The mod cannot know of a thing before the server has sent it once.)
		farBeams = 0;
		if (c.markerBeams && !Side.dungeon) {                             // never in a dungeon: too much light in small rooms
			java.util.Set<Vec3> stillThere = new java.util.HashSet<>();
			for (Mark m : c.findEverywhere ? everything : out) {      // in sight only: just the markers that were checked for being in sight
				if (m.kind() == MarkerArt.MUSHROOM) continue;       // a cave full of them would be a forest of light
				int color = (m.color() & 0xFFFFFF) == 0 ? 0xFFE9A8 : m.color() & 0xFFFFFF;
				stillThere.add(m.at()); REMEMBERED.remove(m.at());
				if (m.kind() != MarkerArt.SECRET_FAIRY) STILL.computeIfAbsent(m.at(), k -> new int[]{0, color})[0]++;      // the next soul is no thing that was seen: its beam ends with it
				if (m.at().distanceToSqr(eye) < BEAM_FROM * BEAM_FROM || !(c.findEverywhere || m.seen()) || farBeams >= 64) continue;
				beam(m.at(), color);
			}
			for (var it = STILL.entrySet().iterator(); it.hasNext(); ) {
				var e = it.next();
				if (stillThere.contains(e.getKey())) continue;
				it.remove();
				if (e.getValue()[0] >= 8 && e.getKey().distanceToSqr(eye) > 40 * 40 && REMEMBERED.size() < 200) REMEMBERED.put(e.getKey(), e.getValue()[1]);
			}
			REMEMBERED.keySet().removeIf(p -> p.distanceToSqr(eye) < 36 * 36);
			if (c.findEverywhere) for (Map.Entry<Vec3, Integer> e : REMEMBERED.entrySet()) if (farBeams < 64) beam(e.getKey(), e.getValue());
		} else { STILL.clear(); REMEMBERED.clear(); }
		blazeLine = line;
		if (line != null) {
			GizmoProperties g = Gizmos.arrow(line[0], line[1], 0xFFE9E6F0, 2f);
			if (c.findEverywhere) g.setAlwaysOnTop();
		}
	}

	/**
	 * Draws the markers on your screen. One that is in view stands right over its thing and bobs a little; the nearer ones are a bit bigger.
	 * One that is not in view waits at the edge of the screen, in the direction of the thing, with a small arrow that points there.
	 */
	static void draw(GuiGraphicsExtractor g, Minecraft mc) {
		List<Mark> list = marks;
		if (list.isEmpty() || mc.player == null || mc.level == null) return;
		Config c = GuiMod.config();
		int look = Math.clamp(c.findLook, 0, MarkerArt.LOOKS - 1), W = g.guiWidth(), H = g.guiHeight();
		var cam = mc.gameRenderer.mainCamera();
		Vec3 eye = cam.position();
		Vector3fc ahead = cam.forwardVector(), up = cam.upVector(), left = cam.leftVector();
		double time = System.currentTimeMillis() / 320.0;
		for (Mark m : list) {
			if (!c.findEverywhere && !m.seen()) continue;
			Vec3 to = m.at().subtract(eye);
			double front = to.x * ahead.x() + to.y * ahead.y() + to.z * ahead.z();
			float x = 0, y = 0;
			boolean inView = false;
			if (front > .1) {
				Vec3 p = mc.gameRenderer.projectPointToScreen(m.at());
				x = (float) ((p.x + 1) / 2 * W); y = (float) ((1 - p.y) / 2 * H);
				inView = x > 4 && y > 4 && x < W - 4 && y < H - 4;
			}
			if (inView) {
				float size = m.kind() >= MarkerArt.LIVID ? 2f : to.lengthSqr() < 64 ? 1.5f : 1f;       // the real one among nine that look alike stands out
				marker(g, m, look, x, y - 2 + (float) Math.sin(time + m.at().x * .7 + m.at().z * .3) * 1.5f, size, false);
				words(g, mc, m, x, y - 2 - MarkerArt.height(look) * size - 10);
			} else if (m.edge()) {
				// to the side it lies on: right and down on the screen
				double sx = -(to.x * left.x() + to.y * left.y() + to.z * left.z()), sy = -(to.x * up.x() + to.y * up.y() + to.z * up.z()), len = Math.sqrt(sx * sx + sy * sy);
				if (len < 1e-4) { sx = 0; sy = 1; len = 1; }
				sx /= len; sy /= len;
				double high = 36, low = H - 22, wide = W / 2.0 - 16, tall = (low - high) / 2;    // not over the hotbar and the bars at the top
				double reach = 1 / Math.max(Math.abs(sx) / wide, Math.abs(sy) / tall);
				float ex = (float) (W / 2.0 + sx * reach), ey = (float) ((high + low) / 2 + sy * reach);
				// not under the dungeon map: back towards the middle of the screen until the marker and its words are clear of it
				int[] box = Dungeon.mapBox();
				if (box != null) for (int step = 0; step < 80 && ex > box[0] - 14 && ex < box[0] + box[2] + 10 && ey > box[1] - 8 && ey < box[1] + box[2] + 30; step++) { ex -= (float) sx * 4; ey -= (float) sy * 4; }
				// nor under the compass at the top
				int[] dial = Compass.box();
				if (dial != null) for (int step = 0; step < 80 && ex > dial[0] - 10 && ex < dial[0] + dial[2] + 10 && ey > dial[1] - 8 && ey < dial[1] + dial[3] + 30; step++) { ex -= (float) sx * 4; ey -= (float) sy * 4; }
				marker(g, m, MarkerArt.PIN, ex, ey, 1f, true);
				words(g, mc, m, ex, ey - 17);
				g.pose().pushMatrix();                                      // the small arrow outside the plate, pointing the way
				g.pose().translate(ex, ey);
				g.pose().rotate((float) Math.atan2(sy, sx) - (float) Math.PI / 2);
				int col = MarkerArt.FRAME[m.kind()];
				g.fill(-3, 9, 4, 10, 0xFF17121C); g.fill(-2, 9, 3, 10, col); g.fill(-2, 10, 3, 11, 0xFF17121C); g.fill(-1, 10, 2, 11, col); g.fill(-1, 11, 2, 12, 0xFF17121C); g.fill(0, 11, 1, 12, col);
				g.pose().popMatrix();
			}
		}
	}

	/**
	 * One marker on the screen. In view: the whole marker in the look you chose, its lowest point at x, y.
	 * At the edge of the screen: only the plate, its middle at x, y (the arrow that points the way is drawn by the caller).
	 */
	/** The words over a marker: what an add-on's hint says, or the seconds until it is that hint's turn. */
	private static void words(GuiGraphicsExtractor g, Minecraft mc, Mark m, float x, float y) {
		if (m.words().isEmpty() && m.due() == 0) return;
		long left = m.due() - System.currentTimeMillis();
		String text = m.due() != 0 && left > 0 ? String.format(java.util.Locale.ROOT, "%.1f", left / 1000.0) : m.words();
		int color = m.due() != 0 && left > 0 ? 0xFFFFE96B : m.color(), w = mc.font.width(text);
		int from = Math.clamp((int) x - w / 2, 4, Math.max(4, g.guiWidth() - w - 4));                  // at the edge of the screen the words stay on it
		g.fill(from - 2, (int) y - 1, from + w + 2, (int) y + 9, 0xB017121C);
		g.text(mc.font, text, from, (int) y, color, true);
	}

	private static void marker(GuiGraphicsExtractor g, Mark m, int look, float x, float y, float size, boolean plateOnly) {
		int rows = MarkerArt.height(look);
		boolean item = m.item() != null;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size, size);
		g.pose().translate(-MarkerArt.W / 2f, plateOnly ? -6.5f : -rows);
		Baked b = Baked.of(java.util.List.of("marker", m.kind(), look, item), MarkerArt.W, rows);
		if (b.empty()) for (int[] r : MarkerArt.runs(m.kind(), look, item)) b.fill(r[0], r[2], r[1], r[2] + 1, r[3]);
		b.draw(g, 0, 0, plateOnly ? Math.min(13, rows) : rows);
		if (item) {                                                     // the game's own item, as the game draws it, in the place of our picture
			g.pose().translate(MarkerArt.pictureX(look), MarkerArt.pictureY(look));
			g.pose().scale(9 / 16f, 9 / 16f);
			g.item(m.item(), 0, 0);
		}
		g.pose().popMatrix();
	}

	/** The middle of the top of a block: where its marker points. */
	private static Vec3 top(Minecraft mc, BlockPos p) {
		VoxelShape s = mc.level.getBlockState(p).getShape(mc.level, p);
		if (s.isEmpty()) return new Vec3(p.getX() + .5, p.getY() + 1, p.getZ() + .5);
		AABB b = s.bounds();
		return new Vec3(p.getX() + (b.minX + b.maxX) / 2, p.getY() + b.maxY, p.getZ() + (b.minZ + b.maxZ) / 2);
	}

	/**
	 * The Blaze puzzle ("Higher or Lower"): the blazes must be shot in the order of their health. In the room where they hover above you
	 * the weakest comes first, in the room where they are below you the strongest. Hypixel builds the two rooms at different heights,
	 * which tells them apart. Returns the line from the next blaze to the one after it.
	 */
	private static Vec3[] blaze(Minecraft mc, List<Mark> out) {
		record Tag(Entity stand, int health) {}
		List<Tag> tags = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) || e.getCustomName() == null || e.distanceToSqr(mc.player) > 64 * 64) continue;
			String tag = words(e);
			if (!tag.contains("Blaze")) continue;
			Matcher m = BLAZE.matcher(tag);
			if (m.find()) try { tags.add(new Tag(e, Integer.parseInt(m.group(1).replace(",", "")))); } catch (NumberFormatException ignored) {}
		}
		if (tags.isEmpty()) { puzzle = ""; return null; }
		tags.sort(Comparator.comparingInt(Tag::health));
		if (tags.getFirst().stand().getY() <= 69) tags = tags.reversed();
		Tag next = tags.getFirst(), after = tags.size() > 1 ? tags.get(1) : null;
		puzzle = "blaze " + tags.size() + ": " + next.health() + (after == null ? "" : " then " + after.health());
		out.add(new Mark(over(next.stand()), MarkerArt.BLAZE));
		if (after == null) return null;
		out.add(new Mark(over(after.stand()), MarkerArt.BLAZE_AFTER));
		return new Vec3[]{body(mc, next.stand()), body(mc, after.stand())};
	}

	/** Just over a blaze's name tag (the tag hangs above the blaze and shows its health, so the marker must not cover it). */
	private static Vec3 over(Entity stand) { return new Vec3(stand.getX(), stand.getY() + .7, stand.getZ()); }

	/** The middle of the blaze a name tag belongs to (it hovers right under its tag), or the place under the tag when the blaze itself isn't there yet. */
	private static Vec3 body(Minecraft mc, Entity stand) {
		Entity best = null;
		for (Entity e : mc.level.getEntitiesOfClass(Blaze.class, stand.getBoundingBox().inflate(1.5, 3, 1.5))) if (best == null || e.distanceToSqr(stand) < best.distanceToSqr(stand)) best = e;
		return best != null ? best.getBoundingBox().getCenter() : new Vec3(stand.getX(), stand.getY() - 1, stand.getZ());
	}

	/**
	 * In the Torrhus Canyon it looks for ruby veilshrooms (crimson fungus) and for honey hives that are full (a bee nest full of honey with no fence post on it).
	 * Looks for lushlilacs (flowering azaleas) and fully grown sea lumies (four sea pickles in one block) near you: one column of
	 * 16 x 16 blocks every tick, around in a square of five by five columns, 24 blocks up and down.
	 */
	private static void plants(Minecraft mc) {
		BlockPos me = mc.player.blockPosition();
		int cx = (me.getX() >> 4) + column % 5 - 2, cz = (me.getZ() >> 4) + column / 5 - 2;
		column = (column + 1) % 25;
		int low = Math.max(mc.level.getMinY(), me.getY() - 24), high = Math.min(mc.level.getMaxY(), me.getY() + 24);
		PLANTS.keySet().removeIf(p -> p.getX() >> 4 == cx && p.getZ() >> 4 == cz || p.distManhattan(me) > 96);
		if (!mc.level.hasChunk(cx, cz)) return;
		boolean galatea = galatea(), torrhus = torrhus();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = low; y <= high; y++) {
			BlockState s = mc.level.getBlockState(p.set((cx << 4) + x, y, (cz << 4) + z));
			if (s.isAir()) continue;
			if (galatea && s.is(Blocks.FLOWERING_AZALEA)) PLANTS.put(p.immutable(), MarkerArt.LILAC);
			else if (galatea && s.is(Blocks.SEA_PICKLE) && s.getValue(SeaPickleBlock.PICKLES) >= 4) PLANTS.put(p.immutable(), MarkerArt.LUMIE);
			else if (torrhus && s.is(Blocks.CRIMSON_FUNGUS)) PLANTS.put(p.immutable(), MarkerArt.VEILSHROOM);
			else if (torrhus && s.is(Blocks.BEE_NEST) && s.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS && !mc.level.getBlockState(p.above()).is(Blocks.BIRCH_FENCE)) PLANTS.put(p.immutable(), MarkerArt.HIVE);
		}
	}

	/** /sbpgui finders: which finders are on and what they see right now, on your own screen. Handy when a marker does not show up. */
	static List<String> status() {
		Config c = GuiMod.config();
		String[] names = {"Puzzles", "Plants", "Critters", "Mining", "Eggs", "Secrets", "Mobs", "Doors"};
		boolean[] set = {c.findPuzzles, c.findPlants || c.findMushrooms, c.findCritters || c.findBugs, c.findMining, c.findEggs, c.secretMarkers, c.mobMarkers, c.doorMarkers};
		List<String> on = new ArrayList<>(), off = new ArrayList<>();
		for (int i = 0; i < names.length; i++) (set[i] ? on : off).add(names[i]);
		int lilac = 0, lumie = 0, veil = 0, hive = 0;
		for (int kind : PLANTS.values()) if (kind == MarkerArt.LILAC) lilac++; else if (kind == MarkerArt.LUMIE) lumie++; else if (kind == MarkerArt.VEILSHROOM) veil++; else hive++;
		List<String> out = new ArrayList<>();
		out.add("\u00A7d[GUI] \u00A7fFinders on: " + (on.isEmpty() ? "none" : String.join(", ", on)) + ". Off: " + (off.isEmpty() ? "none" : String.join(", ", off)) + ". Markers: " + (c.findEverywhere ? "Everywhere" : "In sight") + ". You change them in the settings, tabs Dungeon and Finders.");
		out.add("\u00A7d[GUI] \u00A7fArea in the player list: " + (island.isEmpty() ? "not read" : island) + (Side.dungeon ? " (a dungeon)" : "") + ". Markers on your screen: " + shown + ".");
		out.add("\u00A7d[GUI] \u00A7fSeen now: mushrooms " + MUSHROOMS.size() + ", lushlilacs " + lilac + ", sea lumies " + lumie + ", veilshrooms " + veil + ", hives " + hive + ", invisibug sparks " + BUGS.size() + ", critters " + critters + ", eggs " + EGGS.size() + ", ender nodes " + NODES.size() + ", corpses " + CORPSES.size() + ", secrets " + secretMarks + ", mobs " + mobMarks + ", shut doors " + doorMarks + ", keys on the ground " + doorDrops + ".");
		if (c.mobMarkers && Side.dungeon) out.add("\u00A7d[GUI] \u00A7fMobs: " + (c.mobsEverywhere ? "all rooms" : "only rooms with the next key; " + Dungeon.keyStatus() + "; left out in other rooms: " + keyless) + ". Name tags without a living mob: " + ghosts + ".");
		if (c.hideDeadTags && Side.dungeon) out.add("\u00A7d[GUI] \u00A7fName tags of dead mobs hidden now: " + stands.stream().filter(a -> HIDDEN.contains(a.getId())).count() + " of " + stands.size() + " tags near you.");
		if (c.livid() && Dungeon.atBoss() && Dungeon.floorCode().endsWith("5")) out.add("\u00A7d[GUI] \u00A7fLivid: " + Livid.status() + ".");
		if (c.findPuzzles) out.add("\u00A7d[GUI] \u00A7fPuzzle helpers: " + (puzzle.isEmpty() ? "blaze none" : puzzle) + ", " + ttt + ", " + beamState + ", " + maze + ", " + iceState + ", " + boulderState + ", weirdos " + (weirdo.isEmpty() ? "none" : weirdo + (weirdoChest == null ? " (chest not found)" : " (chest found)")) + ".");
		return out;
	}
	public static String testStatus() { return String.join(" / ", status()).replaceAll("\u00A7.", ""); }

	/** For the tests: a line of chat, as the server would send it. */
	public static void testChat(String text) { chat(text); }
	/** For the tests: what is found right now. */
	public static String testState() {
		int lilac = 0, lumie = 0, veil = 0, hive = 0;
		for (int kind : PLANTS.values()) if (kind == MarkerArt.LILAC) lilac++; else if (kind == MarkerArt.LUMIE) lumie++; else if (kind == MarkerArt.VEILSHROOM) veil++; else hive++;
		return puzzle + " | mushrooms " + MUSHROOMS.size() + " | bugs " + BUGS.size() + " | lilacs " + lilac + " | lumies " + lumie + " | markers " + shown + " | " + ttt + " | " + beamState + " | eggs " + EGGS.size() + " | " + maze + " | " + iceState + " | " + boulderState + " | critters " + critters + " | veilshrooms " + veil + " | hives " + hive + " | hints " + hinted + " | nodes " + NODES.size() + " | corpses " + CORPSES.size() + " | secrets " + secretMarks + " | mobs " + mobMarks + " | doors " + doorMarks + (doorKeys > 0 ? " key " + doorKeys : "") + (doorDrops > 0 ? " drop " + doorDrops : "") + " | chest " + (weirdo.isEmpty() ? "none" : weirdo + (weirdoChest == null ? " ?" : " found"));
	}
}
