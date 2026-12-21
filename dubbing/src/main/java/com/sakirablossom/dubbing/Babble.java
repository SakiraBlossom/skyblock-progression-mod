package com.sakirablossom.dubbing;

/** Placeholder voice until someone records the real one: a soft made-up mumble, one small sound per letter, with its own pitch for every character. */
final class Babble {
	private static final int RATE = 44100;

	private Babble() {}

	static byte[] make(Line line) {
		String t = line.text().replace("{player}", "you");
		if (t.length() > 160) t = t.substring(0, 160);
		int seed = line.npc().hashCode() & 0x7FFFFFFF;
		double pitch = 130 + seed % 170, open = .8 + seed / 170 % 5 * .1;
		int step = (int) (RATE * .058);
		byte[] out = new byte[(t.length() + 2) * step * 2];
		double phase = 0, low = 0;
		for (int i = 0; i < t.length(); i++) {
			char c = Character.toLowerCase(t.charAt(i));
			if (!Character.isLetterOrDigit(c)) continue;
			boolean vowel = "aeiou\u00E4\u00F6\u00FCy".indexOf(c) >= 0;
			boolean ask = t.indexOf('?', i) >= 0 && t.indexOf('?', i) - i < 8;
			double f = pitch * (1 + ((c * 7) % 9 - 4) * .022 + (ask ? .25 : 0)) * (1 - .1 * i / t.length());
			double soft = vowel ? .16 * open : .07;
			int len = (int) (step * 1.15);
			for (int n = 0; n < len; n++) {
				double k = (double) n / len, env = Math.min(1, Math.min(k * 9, (1 - k) * 5)) * (vowel ? 1 : .62);
				phase += f / RATE;
				double saw = 2 * (phase - Math.floor(phase + .5));
				low += (saw - low) * soft;
				int at = (i * step + n) * 2;
				if (at + 1 >= out.length) break;
				int old = (short) (out[at] & 255 | out[at + 1] << 8), s = Math.clamp(old + (int) (low * env * 15000), -32768, 32767);
				out[at] = (byte) s; out[at + 1] = (byte) (s >> 8);
			}
		}
		return out;
	}
}
