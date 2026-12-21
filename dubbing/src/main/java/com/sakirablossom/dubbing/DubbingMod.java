package com.sakirablossom.dubbing;

import com.google.gson.GsonBuilder;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The Great Dubbing Project (test version): reads the characters' chat lines, plays the matching recording from a folder on this PC,
 * and collects every line you hear in lines.tsv for the voice sheet. It never sends anything.
 */
public final class DubbingMod implements ClientModInitializer {
	static final Logger LOG = LoggerFactory.getLogger("great-dubbing-project");
	public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("great-dubbing-project"), VOICES = DIR.resolve("voices"), LINES = DIR.resolve("lines.tsv"), SETTINGS = DIR.resolve("settings.json");

	static final class Settings { boolean on = true; boolean babble = true; int volume = 100; }
	private static Settings settings = new Settings();
	private static final Set<String> KNOWN = new LinkedHashSet<>();

	@Override
	public void onInitializeClient() {
		try {
			Files.createDirectories(VOICES);
			if (Files.exists(SETTINGS)) { Settings s = new com.google.gson.Gson().fromJson(Files.readString(SETTINGS), Settings.class); if (s != null) settings = s; }
			if (Files.exists(LINES)) for (String l : Files.readAllLines(LINES)) { String[] c = l.split("\t"); if (c.length > 5) KNOWN.add(c[5]); }
			else Files.writeString(LINES, "Place\tCharacter\tLine\tStatus\tVoice actor\tFile name\n");
		} catch (IOException | RuntimeException e) { LOG.warn("Couldn't prepare the folder", e); }
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) heard(message.getString()); });
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> Voice.stop());
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(ClientCommands.literal("dubbing")
			.executes(c -> { status(); return Command.SINGLE_SUCCESS; })
			.then(ClientCommands.literal("on").executes(c -> { settings.on = true; save(); say("Voices are on."); return Command.SINGLE_SUCCESS; }))
			.then(ClientCommands.literal("off").executes(c -> { settings.on = false; Voice.stop(); save(); say("Voices are off. New lines are still collected."); return Command.SINGLE_SUCCESS; }))
			.then(ClientCommands.literal("mumble").executes(c -> { settings.babble = !settings.babble; save(); say("Mumbling for lines without a recording: " + (settings.babble ? "on" : "off")); return Command.SINGLE_SUCCESS; }))
			.then(ClientCommands.literal("folder").executes(c -> { link(); return Command.SINGLE_SUCCESS; }))
			.then(ClientCommands.literal("test").executes(c -> { heard("[NPC] Test: Hello there! Can you hear me? This is how lines without a recording sound."); return Command.SINGLE_SUCCESS; }))));
	}

	private static void save() { try { Files.writeString(SETTINGS, new GsonBuilder().setPrettyPrinting().create().toJson(settings)); } catch (IOException e) { LOG.warn("Couldn't save the settings", e); } }
	private static void say(String t) { var p = Minecraft.getInstance().player; if (p != null) p.sendSystemMessage(Component.literal("[Dubbing] " + t)); }

	private static void link() {
		var p = Minecraft.getInstance().player;
		if (p != null) p.sendSystemMessage(Component.literal("[Dubbing] Click here to open the folder").withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.OpenFile(DIR.toAbsolutePath()))));
	}

	private static void status() {
		long made = KNOWN.stream().filter(f -> Files.exists(VOICES.resolve(f))).count();
		say("Voices " + (settings.on ? "on" : "off") + ". Lines heard so far: " + KNOWN.size() + ", with a recording: " + made + ".");
		say("Commands: /dubbing on, off, mumble, folder, test");
	}

	public static void heard(String chat) {
		Minecraft mc = Minecraft.getInstance();
		Line line = Line.of(chat, mc.player == null ? "" : mc.player.getGameProfile().name());
		if (line == null) return;
		String file = line.file();
		if (!line.npc().equals("Test") && KNOWN.add(file)) {
			String row = String.join("\t", place(mc), line.npc(), line.text().replace('\t', ' '), "Free", "", file) + "\n";
			try { Files.writeString(LINES, row, StandardOpenOption.CREATE, StandardOpenOption.APPEND); } catch (IOException e) { LOG.warn("Couldn't write down a line", e); }
		}
		if (!settings.on) return;
		float volume = settings.volume / 100f * mc.options.getSoundSourceVolume(SoundSource.VOICE) * mc.options.getSoundSourceVolume(SoundSource.MASTER);
		Path wav = VOICES.resolve(file);
		if (Files.exists(wav)) Voice.play(wav, volume);
		else if (settings.babble) Voice.babble(line, volume);
	}

	/** Island from the player list ("Area: Hub"), empty when it isn't there. */
	private static String place(Minecraft mc) {
		if (mc.getConnection() == null) return "";
		for (var p : mc.getConnection().getListedOnlinePlayers()) {
			var c = p.getTabListDisplayName();
			String t = c == null ? "" : c.getString().replaceAll("\u00A7.", "").trim();
			if (t.startsWith("Area: ")) return t.substring(6).trim();
		}
		return "";
	}

	/** For the automatic test: makes a small recording for a line and measures it. */
	public static double testRecording(String chat) throws IOException {
		Line l = Line.of(chat, "");
		Path f = VOICES.resolve(l.file());
		Files.createDirectories(f.getParent());
		Files.write(f, Voice.wav(Babble.make(l)));
		return Voice.length(f);
	}
}
