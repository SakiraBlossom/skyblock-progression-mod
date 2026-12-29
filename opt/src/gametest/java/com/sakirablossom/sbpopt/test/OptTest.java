package com.sakirablossom.sbpopt.test;

import com.sakirablossom.sbpopt.Boost;
import com.sakirablossom.sbpopt.Check;
import com.sakirablossom.sbpopt.Lag;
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

			// whose lag is it? Five made-up minutes: calm, the server stands still, the line hangs, the PC hangs, the server is slow
			String[] want = {"Hypixel 0.0 s, your connection 0.0 s, your PC 0.0 s | 100%", "Hypixel 2.0 s (stood still once, longest 2.0 s), your connection 0.0 s, your PC 0.0 s | 100%", "Hypixel 0.0 s, your connection 1.0 s (once), your PC 0.0 s | 100%",
				"Hypixel 0.0 s, your connection 0.0 s, your PC 0.5 s (once) | 100%", "Hypixel 18.0 s (ran slowly), your connection 0.0 s, your PC 0.0 s | 70%"};
			for (int k = 0; k < want.length; k++) { String is = Lag.testRun(k); System.out.println("LAG " + is); if (!is.equals(want[k])) throw new AssertionError("Whose lag, case " + k + ": " + is); }
			String begun = context.computeOnClient(mc -> Lag.testChat("\u00A7e[NPC] \u00A7bMort\u00A7f: Here, I found this map when I first entered the dungeon.", "[NPC] Mort: Good luck.")) + " | " + context.computeOnClient(mc -> Lag.testChat("   \u00A7r\u00A7fTeam Score: \u00A7a300 (S+)"));
			System.out.println("RUN " + begun);
			if (!begun.equals("2>0 | 2>2 over")) throw new AssertionError("When a run begins and ends: " + begun);
			String rhythm = Lag.testRhythm(); System.out.println("RHYTHM " + rhythm);
			if (!rhythm.equals("1+0-0-")) throw new AssertionError("When silence means something: " + rhythm);
			// which floating texts are damage numbers, and which are not
			String numbers = Boost.testNumbers("\u00A7f\u2727\u00A7e1\u00A762,\u00A7c345\u2727", "12,345", "987", "\u272F Zombie Soldier 187.5k\u2764", "5/8", "12:05", "3.2s", "10", "Superboom TNT", "\u272712\u2727");
			if (!numbers.equals("xxx------x")) throw new AssertionError("Damage numbers: " + numbers);
			// the boost in a dungeon: a dying mob, an arrow in the ground, a sinking block, a damage number and a head far away are left out
			for (String c : new String[]{"difficulty normal", "execute at @p run summon husk ~3 ~ ~6 {NoAI:1b,Silent:1b,Tags:[\"m\"]}", "execute at @p run summon arrow ~1 ~1 ~5", "execute at @p run summon armor_stand ~-2 ~1 ~5 {Invisible:1b,Marker:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"\u27271,234\u2727\"}", "execute at @p run summon armor_stand ~-4 ~1 ~5 {Invisible:1b,Marker:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"Superboom TNT\"}",
				"execute at @p run setblock ~ ~1 ~40 player_head"}) world.getServer().runCommand("/" + c);
			context.waitTicks(50); context.takeScreenshot("o6-boost-off");
			String[] seen = new String[3];
			for (int k = 0; k < 3; k++) {
				int how = k;
				context.runOnClient(mc -> { OptMod.pretendDungeon = true; OptMod.config().boost = how; }); context.waitTicks(5);
				if (k == 2) { world.getServer().runCommand("/kill @e[tag=m]"); world.getServer().runCommand("/execute at @p run summon falling_block ~2 ~9 ~7 {BlockState:{Name:\"minecraft:stone\"},NoGravity:1b,Time:1}"); context.waitTicks(6); context.takeScreenshot("o7-boost-heavy"); }
				seen[k] = context.computeOnClient(mc -> { java.util.TreeSet<String> gone = new java.util.TreeSet<>(); for (var e : mc.level.entitiesForRendering()) if (Boost.hide(e)) gone.add(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + (e.getCustomName() == null ? "" : " " + e.getCustomName().getString())); return String.join(", ", gone); });
			}
			System.out.println("BOOST off: " + seen[0] + " | normal: " + seen[1] + " | heavy: " + seen[2]);
			if (!seen[0].isEmpty() || !seen[1].equals("arrow") || !seen[2].equals("armor_stand \u27271,234\u2727, arrow, falling_block, husk")) throw new AssertionError("The boost: off " + seen[0] + " | normal " + seen[1] + " | heavy " + seen[2]);
			long left = context.computeOnClient(mc -> Boost.testLeft()); context.waitTicks(10);
			if (context.computeOnClient(mc -> Boost.testLeft()) <= left) throw new AssertionError("Nothing was left out while drawing");
			// the server's own counter is heard, also here
			context.waitTicks(60);
			int beats = context.computeOnClient(mc -> Lag.testBeats()); System.out.println("BEATS heard " + beats);
			int silences = context.computeOnClient(mc -> Lag.testVerdicts());
			if (silences > 0) throw new AssertionError("A quiet meadow was taken for lag " + silences + " times");
			if (beats < 2) throw new AssertionError("What arrives from the server is not heard: " + beats);
			context.runOnClient(mc -> { OptMod.pretendDungeon = false; OptMod.config().boost = 1; Lag.testSign = "Hypixel stood still for 2.1 s"; }); context.waitTicks(5); context.takeScreenshot("o8-lag-sign");
			context.runOnClient(mc -> Lag.testSign = null);
			// the check writes its table
			context.runOnClient(mc -> Check.start(Thread.currentThread())); context.waitTicks(60);
			String table = context.computeOnClient(Check::stop);
			if (!table.contains("IN PARTS") || !table.contains("processors")) throw new AssertionError("The table of the lag check: " + table);
			for (String l : table.split("\n")) if (l.contains("%  ")) { System.out.println("CHECK " + l); }

			context.setScreen(OptScreen::new); context.waitTicks(20);
			context.takeScreenshot("o5-settings");
			context.setScreen(() -> null);
		}
	}
}
