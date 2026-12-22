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
 * Finders: a marker in the world over things that are easy to miss. Every kind of thing has its own marker: our own picture of it
 * with an arrow (or a beam of light) under it that points down at the thing. There are three looks to choose from.
 * <ul>
 * <li>The Blaze puzzle of the dungeons: the blaze to shoot next (a blaze's head in a green frame), the one after it (a grey one) and a line between them.</li>
 * <li>The Three Weirdos puzzle of the dungeons: the chest of the one who tells the truth.</li>
 * <li>Glowing mushrooms in the Glowing Mushroom Cave: the mushrooms Hypixel lets glitter.</li>
 * <li>Invisibugs on Galatea: the place where their sparks were seen last.</li>
 * <li>Lushlilacs and fully grown Sea Lumies on Galatea.</li>
 * </ul>
 * It only uses what the server has already sent to your game: the blocks and mobs around you, their name tags and the glitter
 * you can see yourself. It never aims, clicks or sends anything, and every finder is off until you switch it on.
 * The markers are drawn with the game's own drawing of flat colored pieces, so nothing new is added to the picture pipeline.
 */
public final class Finders {
	private Finders() {}

	/** One find: the place its marker points at (the top of the thing) and what kind of thing it is. */
	private record Mark(Vec3 at, int kind) {}

	/** Not more markers than this at once; the nearest ones win. */
	private static final int MOST = 24;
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

	/** A line of chat: the Three Weirdos puzzle is all talk. */
	static void chat(String text) {
		if (!GuiMod.config().findPuzzles) return;
		String t = text.replaceAll("\u00A7.", "").trim();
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

	/** Once per game tick: works out the markers and hands them to the game to draw until the next tick. */
	static void tick(Minecraft mc) {
		Config c = GuiMod.config();
		if (mc.level == null || mc.player == null || !GuiMod.active()) { MUSHROOMS.clear(); BUGS.clear(); PLANTS.clear(); puzzle = ""; shown = 0; return; }
		if (tick++ % 40 == 0) island = island(mc);
		long now = System.currentTimeMillis();
		List<Mark> out = new ArrayList<>();
		Vec3[] line = null;

		if (c.findPuzzles && (Side.dungeon || GuiMod.pretend)) { line = blaze(mc, out); weirdo(mc, out, now); } else { puzzle = ""; weirdo = ""; weirdoChest = null; }

		if (c.findMushrooms) {
			MUSHROOMS.entrySet().removeIf(e -> now - e.getValue() > MUSHROOM_STAYS || !mushroom(mc.level.getBlockState(e.getKey())));
			for (BlockPos p : MUSHROOMS.keySet()) out.add(new Mark(top(mc, p), MarkerArt.MUSHROOM));
		} else MUSHROOMS.clear();

		if (c.findBugs) {
			BUGS.values().removeIf(t -> now - t > BUG_STAYS);
			for (Vec3 v : BUGS.keySet()) out.add(new Mark(v.add(0, .2, 0), MarkerArt.BUG));
		} else BUGS.clear();

		if (c.findPlants && (island.equals("Galatea") || GuiMod.pretend)) {
			plants(mc);
			for (Map.Entry<BlockPos, Integer> e : PLANTS.entrySet()) out.add(new Mark(top(mc, e.getKey()), e.getValue()));
		} else PLANTS.clear();

		Vec3 eye = mc.player.getEyePosition();
		if (out.size() > MOST) { out.sort(Comparator.comparingDouble(m -> m.at().distanceToSqr(eye))); out = out.subList(0, MOST); }
		shown = out.size();
		int look = Math.clamp(c.findLook, 0, MarkerArt.LOOKS - 1);
		for (Mark m : out) marker(eye, m.at(), m.kind(), look, now, c.findEverywhere);
		if (line != null) {
			GizmoProperties g = Gizmos.arrow(line[0], line[1], 0xFFE9E6F0, 2f);
			if (c.findEverywhere) g.setAlwaysOnTop();
		}
	}

	/**
	 * One marker: the kind's picture in the look you chose, upright, turned to face you, its lowest point a little above the thing, slowly bobbing.
	 * The further away it is, the bigger it is drawn, so it always looks the same size on your screen.
	 */
	private static void marker(Vec3 eye, Vec3 at, int kind, int look, long time, boolean everywhere) {
		double dx = at.x - eye.x, dz = at.z - eye.z, flat = Math.sqrt(dx * dx + dz * dz);
		if (flat < 1e-4) { dx = 0; dz = -1; flat = 1; }                // right above or below you: any side will do
		double rx = -dz / flat, rz = dx / flat;                         // to your right when you look at it
		double scale = Math.clamp(eye.distanceTo(at) / 9, .3, 14), dot = .05 * scale;   // further away, bigger: the same size on your screen from 3 blocks to 120
		double lift = (.22 + .07 * Math.sin(time / 320.0)) * scale;
		int rows = MarkerArt.height(look);
		for (int[] r : MarkerArt.runs(kind, look)) {
			double x0 = (r[0] - MarkerArt.W / 2.0) * dot, x1 = (r[1] - MarkerArt.W / 2.0) * dot, high = at.y + lift + (rows - r[2]) * dot, low = high - dot;
			GizmoProperties g = Gizmos.rect(new Vec3(at.x + rx * x0, low, at.z + rz * x0), new Vec3(at.x + rx * x1, low, at.z + rz * x1),
				new Vec3(at.x + rx * x1, high, at.z + rz * x1), new Vec3(at.x + rx * x0, high, at.z + rz * x0), GizmoStyle.fill(r[3]));
			if (everywhere) g.setAlwaysOnTop();
		}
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
			Matcher m = BLAZE.matcher(e.getCustomName().getString().replaceAll("\u00A7.", ""));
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
			if (s.is(Blocks.FLOWERING_AZALEA)) PLANTS.put(p.immutable(), MarkerArt.LILAC);
			else if (s.is(Blocks.SEA_PICKLE) && s.getValue(SeaPickleBlock.PICKLES) >= 4) PLANTS.put(p.immutable(), MarkerArt.LUMIE);
		}
	}

	/** For the tests: a line of chat, as the server would send it. */
	public static void testChat(String text) { chat(text); }
	/** For the tests: what is found right now. */
	public static String testState() {
		int lilac = 0, lumie = 0;
		for (int kind : PLANTS.values()) if (kind == MarkerArt.LILAC) lilac++; else lumie++;
		return puzzle + " | mushrooms " + MUSHROOMS.size() + " | bugs " + BUGS.size() + " | lilacs " + lilac + " | lumies " + lumie + " | markers " + shown + " | chest " + (weirdo.isEmpty() ? "none" : weirdo + (weirdoChest == null ? " ?" : " found"));
	}
}
