package com.sakirablossom.sbpopt.test;

import com.sakirablossom.sbpopt.Crowd;
import com.sakirablossom.sbpopt.OptMod;
import com.sakirablossom.sbpopt.OptScreen;
import com.sakirablossom.sbpopt.Sparks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** A row of figures as a crowd and a burst of particles, in the real game. */
public final class OptTest implements FabricClientGameTest {
	/** The game tells its particle count as text with letters in it; the last number is all of them. */
	private static int count(String told) {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+").matcher(told);
		int last = 0;
		while (m.find()) last = Integer.parseInt(m.group());
		return last;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("/time set noon");
			world.getServer().runCommand("/difficulty peaceful");
			world.getServer().runCommand("/kill @e[type=!player]");
			world.getServer().runCommand("/execute as @a at @s run tp @s ~ ~ ~ 0 5");
			for (int i = 0; i < 6; i++) world.getServer().runCommand("/execute at @a run summon armor_stand ~" + (i - 2.5) * 1.2 + " ~ ~" + (4 + i * 2) + " {NoGravity:1b,ShowArms:1b}");
			context.waitTicks(40);
			context.takeScreenshot("o1-crowd-everyone");
			// six figures, the three nearest are drawn
			context.runOnClient(mc -> { OptMod.pretend = true; Crowd.testAll = true; OptMod.config().players = 3; });
			context.waitTicks(30);
			int out = context.computeOnClient(mc -> Crowd.leftOut());
			context.takeScreenshot("o2-crowd-nearest-three");
			// the nearest figure is drawn and the farthest is not
			boolean[] ends = context.computeOnClient(mc -> {
				net.minecraft.world.entity.Entity nearest = null, farthest = null;
				for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
					if (!(e instanceof net.minecraft.world.entity.decoration.ArmorStand)) continue;
					if (nearest == null || e.distanceToSqr(mc.player) < nearest.distanceToSqr(mc.player)) nearest = e;
					if (farthest == null || e.distanceToSqr(mc.player) > farthest.distanceToSqr(mc.player)) farthest = e;
				}
				return new boolean[]{nearest != null && Crowd.hide(nearest), farthest != null && Crowd.hide(farthest)};
			});
			System.out.println("CROWD left out " + out + ", nearest hidden " + ends[0] + ", farthest hidden " + ends[1]);
			if (out < 3 || ends[0] || !ends[1]) throw new AssertionError("Of six figures the three farthest should be left out, but left out " + out + ", nearest hidden " + ends[0] + ", farthest hidden " + ends[1]);
			context.runOnClient(mc -> OptMod.config().players = 0); context.waitTicks(20);
			if (context.computeOnClient(mc -> Crowd.leftOut()) != 0) throw new AssertionError("With no limit everyone is drawn");
			context.runOnClient(mc -> { Crowd.testAll = false; OptMod.config().players = 30; });
			world.getServer().runCommand("/execute at @a run kill @e[type=armor_stand,distance=..40]");

			// a burst of 3000 particles far away: with the limit only a part of them comes, without it all do
			context.runOnClient(mc -> OptMod.config().particles = 150);
			world.getServer().runCommand("/execute at @a run particle minecraft:end_rod ~ ~3 ~20 1 1 1 0 3000 force");
			context.waitTicks(6);
			int with = context.computeOnClient(mc -> count(mc.particleEngine.countParticles()));
			int dropped = context.computeOnClient(mc -> Sparks.dropped());
			context.takeScreenshot("o3-particles-limited");
			context.waitTicks(100);
			context.runOnClient(mc -> OptMod.config().particles = 0);
			world.getServer().runCommand("/execute at @a run particle minecraft:end_rod ~ ~3 ~20 1 1 1 0 3000 force");
			context.waitTicks(6);
			int without = context.computeOnClient(mc -> count(mc.particleEngine.countParticles()));
			System.out.println("PARTICLES with the limit " + with + " (left out " + dropped + "), without " + without);
			context.takeScreenshot("o4-particles-all");
			if (with > 400 || dropped < 2000 || without < 2000) throw new AssertionError("Particles with the limit " + with + " (left out " + dropped + "), without " + without);
			context.runOnClient(mc -> OptMod.config().particles = 150);

			context.setScreen(OptScreen::new); context.waitTicks(20);
			context.takeScreenshot("o5-settings");
			context.setScreen(() -> null);
		}
	}
}
