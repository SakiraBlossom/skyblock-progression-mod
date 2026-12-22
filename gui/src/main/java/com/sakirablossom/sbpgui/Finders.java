package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finders: a box in the world around things that are easy to miss.
 * <ul>
 * <li>The Blaze puzzle of the dungeons: the blaze to shoot next (green), the one after it (white) and an arrow between them.</li>
 * <li>Glowing mushrooms in the Glowing Mushroom Cave: the mushrooms Hypixel lets glitter.</li>
 * <li>Invisibugs on Galatea: the place where their sparks were seen last.</li>
 * <li>Lushlilacs and fully grown Sea Lumies on Galatea.</li>
 * </ul>
 * It only uses what the server has already sent to your game: the blocks and mobs around you, their name tags and the glitter
 * you can see yourself. It never aims, clicks or sends anything, and every finder is off until you switch it on.
 * The boxes are drawn with the game's own drawing of boxes, so nothing new is added to the picture pipeline.
 */
public final class Finders {
	private Finders() {}

	/** One box in the world. strong: a thicker line, for the thing to go for first. */
	private record Box(AABB at, int color, boolean strong) {}

	private static final int NEXT = 0xFF57E05A, AFTER = 0xFFFFFFFF, MUSHROOM = 0xFFFFE14A, BUG = 0xFF7CF0A0, LILAC = 0xFFE08CFF, LUMIE = 0xFF5CE1E6;
	/** How long a glitter counts: a glowing mushroom glitters again and again; an invisibug moves on. */
	private static final long MUSHROOM_STAYS = 5000, BUG_STAYS = 3000;
	/** "[Lv15] Blaze 12,000/12,000": the number after the slash is what the puzzle goes by. */
	private static final Pattern BLAZE = Pattern.compile("Blaze\\b.*?/([\\d,]+)");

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

	private static boolean mushroom(BlockState s) { return s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.BROWN_MUSHROOM); }

	/** The server showed a glitter at this place. Called for every particle the server sends; looks at two kinds only. */
	public static void seen(ParticleType<?> type, double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		Config c = GuiMod.config();
		if (mc.level == null || mc.player == null || !mc.isSameThread() || !GuiMod.active()) return;
		if (type == ParticleTypes.ENTITY_EFFECT && c.findMushrooms && (Side.area.contains("Glowing Mushroom Cave") || GuiMod.pretend)) {
			BlockPos at = BlockPos.containing(x, y, z);
			if (mushroom(mc.level.getBlockState(at))) MUSHROOMS.put(at, System.currentTimeMillis());
		} else if (type == ParticleTypes.CRIT && c.findBugs && (island.equals("Galatea") || GuiMod.pretend)) {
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

	/** Once per game tick: works out the boxes and hands them to the game to draw until the next tick. */
	static void tick(Minecraft mc) {
		Config c = GuiMod.config();
		if (mc.level == null || mc.player == null || !GuiMod.active()) { MUSHROOMS.clear(); BUGS.clear(); PLANTS.clear(); puzzle = ""; shown = 0; return; }
		if (tick++ % 40 == 0) island = island(mc);
		long now = System.currentTimeMillis();
		List<Box> out = new ArrayList<>();
		Vec3[] arrow = null;

		if (c.findPuzzles && (Side.dungeon || GuiMod.pretend)) arrow = blaze(mc, out); else puzzle = "";

		if (c.findMushrooms) {
			MUSHROOMS.entrySet().removeIf(e -> now - e.getValue() > MUSHROOM_STAYS || !mushroom(mc.level.getBlockState(e.getKey())));
			for (BlockPos p : MUSHROOMS.keySet()) out.add(new Box(shape(mc, p), MUSHROOM, true));
		} else MUSHROOMS.clear();

		if (c.findBugs) {
			BUGS.values().removeIf(t -> now - t > BUG_STAYS);
			for (Vec3 v : BUGS.keySet()) out.add(new Box(AABB.ofSize(v, .7, .7, .7), BUG, true));
		} else BUGS.clear();

		if (c.findPlants && (island.equals("Galatea") || GuiMod.pretend)) {
			plants(mc);
			for (Map.Entry<BlockPos, Integer> e : PLANTS.entrySet()) out.add(new Box(shape(mc, e.getKey()), e.getValue(), false));
		} else PLANTS.clear();

		shown = out.size();
		for (Box b : out) {
			GizmoProperties g = Gizmos.cuboid(b.at().inflate(.03), GizmoStyle.strokeAndFill(b.color(), b.strong() ? 3.5f : 2.5f, b.color() & 0xFFFFFF | 0x38000000));
			if (c.findWalls) g.setAlwaysOnTop();
		}
		if (arrow != null) {
			GizmoProperties g = Gizmos.arrow(arrow[0], arrow[1], AFTER, 2.5f);
			if (c.findWalls) g.setAlwaysOnTop();
		}
	}

	/** The room a block fills, or the whole block when it has no shape of its own. */
	private static AABB shape(Minecraft mc, BlockPos p) {
		VoxelShape s = mc.level.getBlockState(p).getShape(mc.level, p);
		return s.isEmpty() ? new AABB(p) : s.bounds().move(p);
	}

	/**
	 * The Blaze puzzle ("Higher or Lower"): the blazes must be shot in the order of their health. In the room where they hover above you
	 * the weakest comes first, in the room where they are below you the strongest. Hypixel builds the two rooms at different heights,
	 * which tells them apart. Returns the arrow from the next blaze to the one after it.
	 */
	private static Vec3[] blaze(Minecraft mc, List<Box> out) {
		record Tag(Entity stand, int health) {}
		List<Tag> tags = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) || e.getCustomName() == null || e.distanceToSqr(mc.player) > 64 * 64) continue;
			Matcher m = BLAZE.matcher(e.getCustomName().getString().replaceAll("\u00A7.", ""));
			if (m.find()) try { tags.add(new Tag(e, Integer.parseInt(m.group(1).replace(",", "")))); } catch (NumberFormatException ignored) {}
		}
		if (tags.isEmpty()) { puzzle = ""; return null; }
		tags.sort(Comparator.comparingInt(Tag::health));
		if (tags.getFirst().stand().getY() <= 69) tags = tags.reversed();
		Tag next = tags.getFirst(), after = tags.size() > 1 ? tags.get(1) : null;
		puzzle = "blaze " + tags.size() + ": " + next.health() + (after == null ? "" : " then " + after.health());
		AABB a = body(mc, next.stand());
		out.add(new Box(a, NEXT, true));
		if (after == null) return null;
		AABB b = body(mc, after.stand());
		out.add(new Box(b, AFTER, false));
		return new Vec3[]{a.getCenter(), b.getCenter()};
	}

	/** The blaze a name tag belongs to (it hovers right under its tag), or the place under the tag when the blaze itself isn't there yet. */
	private static AABB body(Minecraft mc, Entity stand) {
		Entity best = null;
		for (Entity e : mc.level.getEntitiesOfClass(Blaze.class, stand.getBoundingBox().inflate(1.5, 3, 1.5))) if (best == null || e.distanceToSqr(stand) < best.distanceToSqr(stand)) best = e;
		if (best != null) return best.getBoundingBox();
		return new AABB(stand.getX() - .4, stand.getY() - 1.9, stand.getZ() - .4, stand.getX() + .4, stand.getY() - .1, stand.getZ() + .4);
	}

	/**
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
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = low; y <= high; y++) {
			BlockState s = mc.level.getBlockState(p.set((cx << 4) + x, y, (cz << 4) + z));
			if (s.is(Blocks.FLOWERING_AZALEA)) PLANTS.put(p.immutable(), LILAC);
			else if (s.is(Blocks.SEA_PICKLE) && s.getValue(SeaPickleBlock.PICKLES) >= 4) PLANTS.put(p.immutable(), LUMIE);
		}
	}

	/** For the tests: what is found right now. */
	public static String testState() {
		int lilac = 0, lumie = 0;
		for (int col : PLANTS.values()) if (col == LILAC) lilac++; else lumie++;
		return puzzle + " | mushrooms " + MUSHROOMS.size() + " | bugs " + BUGS.size() + " | lilacs " + lilac + " | lumies " + lumie + " | boxes " + shown;
	}
}
