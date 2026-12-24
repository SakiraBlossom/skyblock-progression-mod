package com.sakirablossom.sbpopt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A hub full of players is what costs the most pictures per second in SkyBlock. When there are more players around than you set, only
 * the nearest ones are drawn; the others are still there, the game just doesn't paint them. Hypixel's own characters (shop keepers,
 * quest givers) are never left out, and in a small group (a dungeon team) nobody is.
 */
public final class Crowd {
	private Crowd() {}

	/** The players that are drawn right now, by their number in the game; null while everyone is. */
	private static Set<Integer> near;
	private static int leftOut;
	/** For the tests: every living thing counts as a player. */
	public static boolean testAll;

	/** A real player? Hypixel's own characters are player figures too, but their ids are of another make (version 2, players have 4). */
	private static boolean counts(Entity e, Minecraft mc) {
		if (e == mc.player) return false;
		if (testAll) return e instanceof LivingEntity;
		// Only a figure that is sure to be a player counts: an id of the players' make and a name a player can have.
		// Anything else (a shop keeper, a quest giver) is never left out.
		return e instanceof AbstractClientPlayer p && p.getUUID().version() == 4 && p.getGameProfile().name().matches("[A-Za-z0-9_]{2,16}");
	}

	/** Twice a second: who are the nearest? */
	static void tick(Minecraft mc) {
		int most = OptMod.config().players;
		if (most <= 0 || mc.level == null || mc.player == null || !OptMod.onSkyblock()) { near = null; leftOut = 0; return; }
		List<Entity> all = new ArrayList<>();
		if (testAll) { for (Entity e : mc.level.entitiesForRendering()) if (counts(e, mc)) all.add(e); }
		else for (AbstractClientPlayer p : mc.level.players()) if (counts(p, mc)) all.add(p);
		if (all.size() <= most) { near = null; leftOut = 0; return; }
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(eye)));
		Set<Integer> keep = new HashSet<>();
		for (int i = 0; i < most; i++) keep.add(all.get(i).getId());
		near = keep;
		leftOut = all.size() - most;
	}

	/** Asked for everything the game is about to draw: true when it is a player beyond the nearest ones, or (when you want that) another player's fishing line. */
	public static boolean hide(Entity e) {
		if (e instanceof net.minecraft.world.entity.projectile.FishingHook hook && OptMod.config().hideRods && OptMod.onSkyblock()) {
			Minecraft mc = Minecraft.getInstance();
			return mc.player != null && hook.getPlayerOwner() != mc.player;
		}
		Set<Integer> keep = near;
		return keep != null && !keep.contains(e.getId()) && counts(e, Minecraft.getInstance());
	}

	/** How many players are not drawn right now. */
	public static int leftOut() { return leftOut; }
}
