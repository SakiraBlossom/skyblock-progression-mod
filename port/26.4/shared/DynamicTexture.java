package @PACKAGE@;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** A picture we paint ourselves while the game runs (the dungeon map). The game's own class for this is gone since 26.4. */
final class DynamicTexture {
	private static final Map<Identifier, DynamicTexture> SHOWN = new HashMap<>();
	private final NativeImage pixels;
	private final TextureResources there;

	DynamicTexture(Supplier<String> name, int w, int h, boolean empty) {
		pixels = new NativeImage(w, h, empty);
		there = TextureResources.from2dImage(name, pixels);
	}

	NativeImage getPixels() { return pixels; }
	void upload() { pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), there.texture()); }

	/** From now on the game finds this picture under that name; the one that was there before is thrown away. */
	static void register(Identifier id, DynamicTexture picture) {
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(picture.there));
		DynamicTexture old = SHOWN.put(id, picture);
		if (old != null && old != picture) { old.there.close(); old.pixels.close(); }
	}
}
