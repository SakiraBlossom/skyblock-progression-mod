package com.sakirablossom.dubbing;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/** Plays recordings one after another, without slowing down the game. A new line stops the old one. */
final class Voice {
	private static final AudioFormat FORMAT = new AudioFormat(44100, 16, 1, true, false);
	private static final AtomicInteger TURN = new AtomicInteger();

	private Voice() {}

	static void stop() { TURN.incrementAndGet(); }

	static void play(Path wav, float volume) {
		start(() -> {
			try (AudioInputStream in = AudioSystem.getAudioInputStream(wav.toFile()); AudioInputStream pcm = AudioSystem.getAudioInputStream(FORMAT, in)) { return pcm.readAllBytes(); }
		}, volume, wav.toString());
	}

	static void babble(Line line, float volume) { start(() -> Babble.make(line), volume * .6f, "babble"); }

	private interface Source { byte[] get() throws Exception; }

	private static void start(Source source, float volume, String what) {
		int turn = TURN.incrementAndGet();
		if (volume <= 0) return;
		Thread t = new Thread(() -> {
			try {
				byte[] data = source.get();
				for (int i = 0; i + 1 < data.length; i += 2) {
					int s = (short) (data[i] & 255 | data[i + 1] << 8);
					s = (int) (s * volume);
					data[i] = (byte) s; data[i + 1] = (byte) (s >> 8);
				}
				try (SourceDataLine out = AudioSystem.getSourceDataLine(FORMAT)) {
					out.open(FORMAT, 8820);
					out.start();
					for (int at = 0; at < data.length && TURN.get() == turn; at += 2204) out.write(data, at, Math.min(2204, data.length - at));
					if (TURN.get() == turn) out.drain(); else out.flush();
				}
			} catch (Exception | IllegalAccessError e) { DubbingMod.LOG.warn("Couldn't play {}: {}", what, e.toString()); }
		}, "dubbing-voice");
		t.setDaemon(true);
		t.start();
	}

	/** Checks a recording without playing it. Length in seconds, or -1 if the file can't be read. */
	static double length(Path wav) {
		if (!Files.exists(wav)) return -1;
		try (AudioInputStream in = AudioSystem.getAudioInputStream(wav.toFile()); AudioInputStream pcm = AudioSystem.getAudioInputStream(FORMAT, in)) { return pcm.readAllBytes().length / 88200.0; }
		catch (Exception e) { return -1; }
	}

	static byte[] wav(byte[] pcm) throws java.io.IOException {
		var out = new java.io.ByteArrayOutputStream();
		AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm), FORMAT, pcm.length / 2), javax.sound.sampled.AudioFileFormat.Type.WAVE, out);
		return out.toByteArray();
	}
}
