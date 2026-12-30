package com.sakirablossom.sbpqol;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
 * Skyblock Progression QOL: small comforts. A zoom key, and buttons that pick the chat you talk in.
 * It never plays for you: the zoom only changes the picture, and the chat buttons only put Hypixel's own chat command in front of a
 * message you send yourself.
 */
public final class QolMod implements ClientModInitializer {
	static final Logger LOG = LoggerFactory.getLogger("skyblock-progression-qol");
	private static Config config = new Config();
	private static boolean onHypixel, onSkyblock;
	/** For the tests: as if you were in Hypixel SkyBlock. */
	public static boolean pretend;
	private static int tick;
	private static boolean settingsAsked;

	public static Config config() { return config; }
	/** Asked by the GUI mod's settings page: open ours (on the next tick, when its own page has closed). */
	static final String FETCHUR_HELP = "Fetchur in the Dwarven Mines asks for a different item every day, as a riddle. With this on, a line under his says which item he means, with a link to the wiki for how many. Only you see the line. It is a helper, so it is off until you switch it on.";

	/**
	 * The helpers of this mod, for the Finders page of the GUI mod (entry "skyblock-progression:finder-cells"): for each one the text on its
	 * button, what a click does, and the words shown when you hover it. No field may have this method's name (see openSettings).
	 */
	public static java.util.List<Object[]> finderCells() {
		java.util.function.Supplier<String> text = () -> "Fetchur's riddle: " + (config.fetchur ? "Answered" : "Off");
		Runnable click = () -> { config.fetchur = !config.fetchur; config.save(); };
		return java.util.List.of(new Object[][]{{text, click, FETCHUR_HELP}});
	}

	/** Other mods open this page through the "skyblock-progression:settings" entry. No field may have this name: Fabric Loader refuses an entry that names both a field and a method. */
	public static void openSettings() { settingsAsked = true; }
	static boolean onHypixel() { return onHypixel || pretend; }
	static boolean onSkyblock() { return onSkyblock || pretend; }
	/** Without the pretending of the tests: only then may anything be fetched from the internet. */
	static boolean reallyOnSkyblock() { return onSkyblock; }

	@Override
	public void onInitializeClient() {
		config = Config.load();
		KeyMapping.Category keys = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("skyblock-progression-qol", "main"));
		Zoom.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.zoom", InputConstants.KEY_C, keys));

		Wiki.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.wiki", InputConstants.KEY_I, keys));
		Locks.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.lock", InputConstants.KEY_L, keys));
		for (int i = 0; i < Shortcuts.KEYS; i++) Shortcuts.keys[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.command" + (i + 1), InputConstants.UNKNOWN.getValue(), keys));
		Zoom.lockKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.mouselock", InputConstants.UNKNOWN.getValue(), keys));
		Spots.key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.place", InputConstants.UNKNOWN.getValue(), keys));
		KeyMapping hideChat = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.hidechat", InputConstants.UNKNOWN.getValue(), keys));
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-qol.settings", InputConstants.UNKNOWN.getValue(), keys));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (++tick % 20 == 0) { look(mc); ChatSwitch.check(); hello(mc); }
			Zoom.tick(mc);
			Shortcuts.tick(mc);
			Notes.tick(mc, tick % 10 == 0);
			Spots.tick(mc);
			Loot.tick(mc);
			Hints.tick(mc);
			while (Zoom.lockKey.consumeClick()) Zoom.locked = !Zoom.locked && onSkyblock();
			while (hideChat.consumeClick()) if (ChatView.on()) ChatView.hide(!ChatView.hidden());
			while (settings.consumeClick()) settingsAsked = true;
			if (settingsAsked && mc.player != null) { settingsAsked = false; mc.gui.setScreen(new QolScreen()); }
		});
		// chat tidy-up: a line is shown or kept out; what stands above your hotbar is never touched
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !Tidy.hide(message.getString()));
		// a place written in the chat ("x: 1, y: 2, z: 3") gets a pin; lines of the game and lines of players both count
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) { Cookie.chat(message.getString()); Spots.chat(message.getString()); Hints.chat(message.getString()); Notes.chat(message.getString()); } });
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> Spots.chat(message.getString()));
		Notes.register();
		Locks.register();
		Bags.register();
		ChatView.register();
		Spots.register();
		Loot.register();
		net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> { Tips.add(stack, lines); Loot.tip(stack, lines); });
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> { onHypixel = onSkyblock = false; ChatSwitch.reset(); ChatView.hide(false); Zoom.locked = false; });
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> config.save());
		ClientSendMessageEvents.ALLOW_CHAT.register(ChatSwitch::send);
		ClientSendMessageEvents.MODIFY_COMMAND.register(Shortcuts::expand);

		// /sbpqol opens the settings page; /sbpqol status says what the mod sees; /sbpqol unlock takes every item lock off; /sbpqol zoom and /sbpqol chat switch a part off or on. Typed by you, answered only on your own screen.
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(
			ClientCommands.literal("sbpqol")
				.executes(c -> { settingsAsked = true; return Command.SINGLE_SUCCESS; })
				.then(ClientCommands.literal("status").executes(c -> { status(); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("item").executes(c -> { say(Tips.note(Minecraft.getInstance())); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("unlock").executes(c -> { int n = config.locked.size(); config.locked.clear(); config.save(); say(n == 0 ? "No item is locked." : n == 1 ? "The lock is off." : "All " + n + " locks are off."); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("zoom").executes(c -> { config.zoom = !config.zoom; config.save(); say("Zoom is now " + (config.zoom ? "on" : "off") + "."); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("chat").executes(c -> { config.chatButtons = !config.chatButtons; config.save(); ChatSwitch.reset(); say("Chat buttons are now " + (config.chatButtons ? "on" : "off") + "."); return Command.SINGLE_SUCCESS; }))));
	}

	/** /sbpqol status: what the mod sees right now, on your own screen. Handy when something does not show up. */
	private static void status() {
		Minecraft mc = Minecraft.getInstance();
		say("Hypixel: " + (onHypixel ? "yes" : "no") + ", SkyBlock: " + (onSkyblock ? "yes" : "no") + ". " + Notes.status(mc) + "; " + Tips.status() + ".");
		say("You talk in: " + ChatSwitch.now().label + ". You read: " + ChatView.now().label + ". Locked items: " + config.locked.size() + ". SkyBlock time: " + Events.dateAndTime(System.currentTimeMillis() / 1000) + ".");
	}

	/** Once, the first time you are in SkyBlock with the mod: one line that says where its settings are. */
	private static void hello(Minecraft mc) {
		if (config.greeted || mc.player == null || !onSkyblock()) return;
		config.greeted = true;
		config.save();
		mc.player.sendSystemMessage(Component.literal("\u00A7d[QOL] \u00A7fSkyblock Progression QOL is on. Its settings: ").append(Component.literal("/sbpqol")
			.setStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0x6FD8F2).withUnderlined(true).withClickEvent(new net.minecraft.network.chat.ClickEvent.SuggestCommand("/sbpqol")))));
	}

	private static void say(String text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.sendSystemMessage(Component.literal("\u00A7d[QOL] \u00A7f" + text));
	}

	/** Are you on Hypixel, and in SkyBlock? Read from the server address and the title of the board at the side, nothing else. */
	private static void look(Minecraft mc) {
		try {
			var server = mc.getCurrentServer();
			String ip = server == null ? "" : server.ip.toLowerCase(Locale.ROOT);
			onHypixel = mc.level != null && (ip.contains("hypixel.net") || ip.contains("hypixel.io"));
			Objective o = onHypixel ? mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) : null;
			onSkyblock = o != null && o.getDisplayName().getString().replaceAll("\u00A7.", "").toUpperCase(Locale.ROOT).contains("SKYBLOCK");
		} catch (RuntimeException e) { onHypixel = onSkyblock = false; }
	}
}
