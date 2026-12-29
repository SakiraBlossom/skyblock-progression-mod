package com.sakirablossom.sbpopt;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * In a dungeon a lot is drawn that nobody looks at: mobs that are already dead and still tip over, blocks that sink into the floor when a door opens,
 * arrows that stick in the walls. Normal leaves those out. Heavy also leaves out the damage numbers and the heads on the walls that are far away, and
 * lets fewer particles through. Only the picture on your screen changes; everything is still there.
 */
public final class Boost {
	private Boost() {}
	static final String[] NAMES = {"Off", "Normal", "Heavy"};
	/** "✧1,234✧", "12,345": digits with signs around them and no letters. Names, health and timers have letters, a stroke or a colon. */
	private static final Pattern NUMBER = Pattern.compile("^[^\\p{L}\\d]*(?:\\d{1,3}(?:,\\d{3})+|\\d{3,}|\\d+(?=[\u2727\u272F]))[^\\p{L}\\d/:]*$");
	private static final double HEADS = 24;
	private static final Map<Integer, Object[]> NAMED = new HashMap<>();
	private static Object level;
	private static long left;

	static int now() { return OptMod.dungeon() ? OptMod.config().boost : 0; }
	static void tick(Minecraft mc) { if (mc.level != level || NAMED.size() > 4000) { level = mc.level; NAMED.clear(); } }

	/** A damage number floats on an invisible armor stand. Each name is only looked at once. */
	static boolean number(Entity e) {
		if (!(e instanceof ArmorStand) || !e.isInvisible()) return false;
		Component name = e.getCustomName();
		if (name == null) return false;
		Object[] known = NAMED.get(e.getId());
		if (known != null && known[0] == name) return (Boolean) known[1];
		boolean is = number(name.getString());
		NAMED.put(e.getId(), new Object[]{name, is});
		return is;
	}
	static boolean number(String s) { return NUMBER.matcher(s.replaceAll("\u00A7.", "").trim()).matches(); }

	/** Is this left out of the picture? */
	public static boolean hide(Entity e) {
		int how = now();
		if (how == 0) return false;
		boolean out = e instanceof LivingEntity l && l.isDeadOrDying() && !(e instanceof Player) && !(e instanceof ArmorStand)
			|| e instanceof FallingBlockEntity
			|| e instanceof AbstractArrow && e.tickCount > 20 && e.getX() == e.xo && e.getY() == e.yo && e.getZ() == e.zo
			|| how == 2 && number(e);
		if (out) left++;
		return out;
	}
	/** Need its own steps not be worked out either? Only for what is never seen again: a damage number just disappears. */
	public static boolean rest(Entity e) { return now() == 2 && e instanceof ArmorStand && e.getPassengers().isEmpty() && !e.isPassenger() && number(e); }

	/** Heads on the walls, far away. */
	public static boolean hide(BlockEntity b) {
		if (!(b instanceof SkullBlockEntity) || now() < 2) return false;
		Vec3 eye = Minecraft.getInstance().gameRenderer.mainCamera().position();
		boolean out = Vec3.atCenterOf(b.getBlockPos()).distanceToSqr(eye) > HEADS * HEADS;
		if (out) left++;
		return out;
	}

	/** The most new particles for each tick right now: Heavy lets few through in a dungeon. */
	static int particles(int most) { return now() == 2 ? most == 0 ? 60 : Math.min(most, 60) : most; }

	/** For the tests: how often something was left out. */
	public static long testLeft() { return left; }
	public static String testNumbers(String... all) { StringBuilder b = new StringBuilder(); for (String s : all) b.append(number(s) ? 'x' : '-'); return b.toString(); }
}
