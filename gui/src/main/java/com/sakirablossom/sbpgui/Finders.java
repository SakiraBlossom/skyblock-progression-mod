package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.joml.Vector3fc;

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
 * The markers are drawn on your screen, right over the thing; when the thing is not in view, its marker waits at the edge of the
 * screen with a small arrow that points the way. Where the thing is an item of the game (a lushlilac, sea lumies, a glowing mushroom),
 * the marker shows that item just as the game draws it, once the game has shown it to you; nothing of it is stored in the mod.
 */
public final class Finders {
	private Finders() {}

	/** One find: the place its marker points at (the top of the thing), what kind of thing it is, the item to show for it (or none), and whether nothing stands in the way. */
	private record Mark(Vec3 at, int kind, ItemStack item, boolean seen) {
		Mark(Vec3 at, int kind) { this(at, kind, picture(kind), true); }
	}
	private static List<Mark> marks = List.of();
	private static Vec3[] blazeLine;

	// ---------- the game's own item as a marker's picture ----------

	/** The names Hypixel gives the items of three kinds; a stack with that name, seen in your inventory, a menu or on the ground, becomes the kind's picture. */
	private static final String[] ITEM_NAMES = new String[MarkerArt.KINDS];
	static { ITEM_NAMES[MarkerArt.MUSHROOM] = "Glowing Mushroom"; ITEM_NAMES[MarkerArt.LILAC] = "Lushlilac"; ITEM_NAMES[MarkerArt.LUMIE] = "Sea Lumies"; }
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

	/** Once per game tick: works out where the markers are. They are drawn with every picture of the game, so they stay steady while you move. */
	static void tick(Minecraft mc) {
		Config c = GuiMod.config();
		if (mc.level == null || mc.player == null || !GuiMod.active()) { MUSHROOMS.clear(); BUGS.clear(); PLANTS.clear(); puzzle = ""; shown = 0; marks = List.of(); blazeLine = null; return; }
		if (tick++ % 40 == 0) island = island(mc);
		if (tick % 20 == 1 && (c.findMushrooms || c.findPlants)) learn(mc);
		long now = System.currentTimeMillis();
		List<Mark> out = new ArrayList<>();
		Vec3[] line = null;

		if (c.findPuzzles && (Side.dungeon || GuiMod.pretend)) { line = blaze(mc, out); weirdo(mc, out, now); } else { puzzle = ""; weirdo = ""; weirdoChest = null; }

		if (c.findMushrooms) {
			MUSHROOMS.entrySet().removeIf(e -> now - e.getValue() > MUSHROOM_STAYS || !mushroom(mc.level.getBlockState(e.getKey())));
			for (BlockPos p : MUSHROOMS.keySet()) out.add(new Mark(top(mc, p), MarkerArt.MUSHROOM, mushroom(mc, p), true));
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
		out.sort(Comparator.comparingDouble(m -> m.at().distanceToSqr(eye)));
		if (out.size() > MOST) out = new ArrayList<>(out.subList(0, MOST));
		if (!c.findEverywhere) for (int i = 0; i < out.size(); i++) {      // only what you could see: nothing solid between your eyes and the thing
			Mark m = out.get(i);
			var hit = mc.level.clip(new ClipContext(eye, m.at(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
			out.set(i, new Mark(m.at(), m.kind(), m.item(), hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(m.at()) < 2.25));
		}
		java.util.Collections.reverse(out);                               // the far ones first, so the near ones are drawn over them
		shown = out.size();
		marks = out;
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
				float size = to.lengthSqr() < 64 ? 1.5f : 1f;
				marker(g, m, look, x, y - 2 + (float) Math.sin(time + m.at().x * .7 + m.at().z * .3) * 1.5f, size, false);
			} else {
				// to the side it lies on: right and down on the screen
				double sx = -(to.x * left.x() + to.y * left.y() + to.z * left.z()), sy = -(to.x * up.x() + to.y * up.y() + to.z * up.z()), len = Math.sqrt(sx * sx + sy * sy);
				if (len < 1e-4) { sx = 0; sy = 1; len = 1; }
				sx /= len; sy /= len;
				double high = 36, low = H - 22, wide = W / 2.0 - 16, tall = (low - high) / 2;    // not over the hotbar and the bars at the top
				double reach = 1 / Math.max(Math.abs(sx) / wide, Math.abs(sy) / tall);
				float ex = (float) (W / 2.0 + sx * reach), ey = (float) ((high + low) / 2 + sy * reach);
				marker(g, m, MarkerArt.PIN, ex, ey, 1f, true);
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
	private static void marker(GuiGraphicsExtractor g, Mark m, int look, float x, float y, float size, boolean plateOnly) {
		int rows = MarkerArt.height(look);
		boolean item = m.item() != null;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size, size);
		g.pose().translate(-MarkerArt.W / 2f, plateOnly ? -6.5f : -rows);
		for (int[] r : MarkerArt.runs(m.kind(), look, item)) if (!plateOnly || r[2] < 13) g.fill(r[0], r[2], r[1], r[2] + 1, r[3]);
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
