package @PACKAGE@;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** Small things of the game that take something else since 26.4. */
final class OldGame {
	private OldGame() {}
	/** A sound of a menu, as loud as before. */
	static SimpleSoundInstance forUI(Holder<SoundEvent> sound, float pitch) { return SimpleSoundInstance.forUI(sound, pitch, .25f); }
	static SimpleSoundInstance forUI(SoundEvent sound, float pitch) { return forUI(Holder.direct(sound), pitch); }
}
