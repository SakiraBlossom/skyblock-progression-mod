package com.sakirablossom.sbpopt;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/**
 * Skyblock Progression Optimizations: speed-ups that only make sense in Hypixel SkyBlock. The big engines (Sodium, Lithium and friends)
 * are other people's mods and stay theirs; this one sits next to them and trims what SkyBlock itself throws at you: crowds and
 * particle bursts. It only decides what your own game draws.
 */
public final class OptMod implements ClientModInitializer {
	static final Logger LOG = LoggerFactory.getLogger("skyblock-progression-optimizations");
	private static Config config = new Config();
	private static boolean onSkyblock, settingsAsked;
	/** For the tests: as if you were in Hypixel SkyBlock. */
	public static boolean pretend;
	private static int tick;

	public static Config config() { return config; }
	/** Asked by the GUI mod's settings page: open ours (on the next tick, when its own page has closed). */
	/** Other mods open this page through the "skyblock-progression:settings" entry. No field may have this name: Fabric Loader refuses an entry that names both a field and a method. */
	public static void openSettings() { settingsAsked = true; }
	static boolean onSkyblock() { return onSkyblock || pretend || pretendDungeon; }
	private static boolean dungeon;
	/** For the tests: as if you were in a dungeon. */
	public static boolean pretendDungeon;
	static boolean dungeon() { return dungeon && onSkyblock || pretendDungeon; }

	/** Once, the first time you are in SkyBlock with the mod: one line that says where its settings are. */
	private static void hello(Minecraft mc) {
		if (config.greeted || mc.player == null || !onSkyblock()) return;
		config.greeted = true;
		config.save();
		mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("\u00A7b[Optimizations] \u00A7fSkyblock Progression Optimizations is on. Its settings: ").append(net.minecraft.network.chat.Component.literal("/sbpopt")
			.setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0x6FD8F2).withUnderlined(true).withClickEvent(new net.minecraft.network.chat.ClickEvent.SuggestCommand("/sbpopt")))));
	}

	@Override
	public void onInitializeClient() {
		config = Config.load();
		KeyMapping.Category keys = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("skyblock-progression-optimizations", "main"));
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-optimizations.settings", InputConstants.UNKNOWN.getValue(), keys));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (++tick % 20 == 0) { look(mc); hello(mc); }
			if (tick % 10 == 0) Crowd.tick(mc);
			Sparks.tick();
			Boost.tick(mc);
			Lag.tick(mc);
			while (settings.consumeClick()) settingsAsked = true;
			if (settingsAsked && mc.player != null) { settingsAsked = false; mc.gui.setScreen(new OptScreen()); }
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> onSkyblock = false);
		Quiet.start();
		Lag.register();
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> { if (!overlay) Lag.chat(message.getString()); return true; });
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> config.save());
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(
			ClientCommands.literal("sbpopt").executes(c -> { settingsAsked = true; return Command.SINGLE_SUCCESS; })
				.then(ClientCommands.literal("check").executes(c -> {
					Minecraft mc = Minecraft.getInstance();
					Check.toggle(mc);
					if (mc.player != null) mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("\u00A7b[Optimizations] \u00A7f" + (Check.running() ? "Looking at what your game is busy with. Type /sbpopt check again to end it." : "Done: logs/skyblock-progression-lag.txt")));
					return Command.SINGLE_SUCCESS;
				}))));
	}

	/** Are you in Hypixel SkyBlock? Read from the server address and the title of the board at the side, nothing else. */
	private static void look(Minecraft mc) {
		try {
			var server = mc.getCurrentServer();
			String ip = server == null ? "" : server.ip.toLowerCase(Locale.ROOT);
			boolean hypixel = mc.level != null && (ip.contains("hypixel.net") || ip.contains("hypixel.io"));
			Objective o = hypixel ? mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) : null;
			onSkyblock = o != null && o.getDisplayName().getString().replaceAll("\u00A7.", "").toUpperCase(Locale.ROOT).contains("SKYBLOCK");
			boolean in = false;
			if (onSkyblock) for (var t : mc.level.getScoreboard().getPlayerTeams()) if ((t.getPlayerPrefix().getString() + t.getPlayerSuffix().getString()).replaceAll("\u00A7.", "").contains("The Catacombs")) { in = true; break; }
			dungeon = in;
		} catch (RuntimeException e) { onSkyblock = dungeon = false; }
	}
}
