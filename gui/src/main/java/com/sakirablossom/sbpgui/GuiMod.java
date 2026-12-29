package com.sakirablossom.sbpgui;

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
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/**
 * Skyblock Progression GUI: a new look for the hotbar, health and mana on Hypixel SkyBlock.
 * It changes how things look. Its menu buttons send one command per click (like typing /pets), never anything by themselves.
 */
public final class GuiMod implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("skyblock-progression-gui");
	public static final Stats STATS = new Stats();
	private static long ticks = 0;
	/** Only used by the automatic screenshots: pretend to be on SkyBlock. */
	public static boolean pretend = false;

	private static Config config;
	private static boolean onSkyblock = false, openSettings = false;
	private static int tick = 0;

	public static Config config() { return config; }
	public static boolean active() { return config.enabled && (onSkyblock || pretend); }

	/** The look that belongs to your maximum health. */
	public static Bars.Look look() {
		return Bars.Look.of(config.keepBestLook ? Math.max(config.bestMaxHealth, STATS.maxHealth) : STATS.maxHealth);
	}

	/** The look that belongs to your maximum mana. */
	public static Bars.ManaLook manaLook() {
		return Bars.ManaLook.of(config.keepBestLook ? Math.max(config.bestMaxMana, STATS.maxMana) : STATS.maxMana);
	}

	/** In our menus: opens the recipe book at the item under the mouse. */
	static KeyMapping recipeKey;

	@Override
	public void onInitializeClient() {
		config = Config.load();
		Skin.use(config.skin);
		HudView.register();

		// Read the text above the hotbar before other mods change it, then take out what the bars show.
		Identifier early = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "early");
		ClientReceiveMessageEvents.ALLOW_GAME.addPhaseOrdering(early, Event.DEFAULT_PHASE);
		ClientReceiveMessageEvents.ALLOW_GAME.register(early, (message, overlay) -> {
			if (onSkyblock || pretend) { if (overlay) onActionBar(message.getString()); else { Cookie.chat(message.getString()); Pets.chat(message.getString()); BossBars.chat(message.getString()); Dungeon.chat(message.getString()); Finders.chat(message.getString()); LevelUp.chat(message.getString()); Vault.chat(message); } }
			return true;
		});
		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
			if (!overlay || !active()) return message;
			String s = message.getString(), rest = Stats.without(s, config().defenseBar, config().dungeonMap && Side.dungeon);
			return rest.equals(s.trim()) ? message : Component.literal(rest);
		});

		NpcTalk.register();

		KeyMapping.Category keys = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("skyblock-progression-gui", "main"));
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-gui.settings", InputConstants.KEY_H, keys));
		recipeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-gui.recipe", InputConstants.KEY_R, keys));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (settings.consumeClick()) openSettings = true;
			if (openSettings) { openSettings = false; mc.gui.setScreen(new SettingsScreen()); }
			BallNote.tick(mc);
			NpcTalk.tick(mc);
			Vault.tick(ticks++);
			if (++tick % 20 == 0) onSkyblock = checkSkyblock(mc);
			if (tick % 10 == 0 && active()) { Side.read(mc); Pets.items(mc); Pets.list(mc); if (Side.dungeon) Dungeon.read(mc); else Dungeon.away(mc); }
			if (Side.dungeon && active() && mc.level != null) Dungeon.watch(mc);
			if (tick % 5 == 0) Pickups.look(mc);
			Finders.tick(mc);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> onSkyblock = false);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> config.save());

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(
			ClientCommands.literal("sbpgui")
				.executes(c -> { openSettings = true; return Command.SINGLE_SUCCESS; })
				.then(ClientCommands.literal("on").executes(c -> { config.enabled = true; config.save(); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("bars").executes(c -> { if (Minecraft.getInstance().player != null) { for (String s : BossBars.last()) Minecraft.getInstance().player.sendSystemMessage(Component.literal(s)); if (BossBars.last().isEmpty()) Minecraft.getInstance().player.sendSystemMessage(Component.literal("No bars seen yet.")); } return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("bars").executes(c -> {
					var me = Minecraft.getInstance().player;
					if (me == null) return Command.SINGLE_SUCCESS;
					me.sendSystemMessage(Component.literal(BossBars.last().isEmpty() ? "No bars seen yet." : "Bars seen since the game started:"));
					for (String s : BossBars.last()) me.sendSystemMessage(Component.literal(s));
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("dungeon").executes(c -> {
					var me = Minecraft.getInstance().player;
					if (me != null) for (String s : Dungeon.status()) me.sendSystemMessage(Component.literal(s));
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("ball").executes(c -> {
					var me = Minecraft.getInstance().player;
					if (me != null) me.sendSystemMessage(Component.literal("[Skyblock Progression] " + BallNote.start()));
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("levelup").executes(c -> { LevelUp.example(true); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("finders").executes(c -> {
					var me = Minecraft.getInstance().player;
					if (me != null) for (String s : Finders.status()) me.sendSystemMessage(Component.literal(s));
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("off").executes(c -> { config.enabled = false; config.save(); return Command.SINGLE_SUCCESS; }))
		));
		LOG.info("[Skyblock Progression GUI] ready");
	}

	public static void onActionBar(String text) {
		STATS.read(text);
		if (pretend) return;
		if (STATS.maxHealth > config.bestMaxHealth) { config.bestMaxHealth = STATS.maxHealth; config.save(); }
		if (STATS.maxMana > config.bestMaxMana) { config.bestMaxMana = STATS.maxMana; config.save(); }
	}

	/** On Hypixel with a sidebar titled SKYBLOCK. */
	private static boolean checkSkyblock(Minecraft mc) {
		try {
			var server = mc.getCurrentServer();
			String ip = server == null ? "" : server.ip.toLowerCase(Locale.ROOT);
			if (mc.level == null || !(ip.contains("hypixel.net") || ip.contains("hypixel.io"))) return false;
			Objective o = mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
			return o != null && o.getDisplayName().getString().replaceAll("\u00A7.", "").toUpperCase(Locale.ROOT).contains("SKYBLOCK");
		} catch (RuntimeException e) { return false; }
	}
}
