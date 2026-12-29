package @PACKAGE@;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Since 26.4 a screen asks where the mouse is instead of being told. Our screens keep being told. */
abstract class OldScreen extends Screen {
	protected OldScreen(Component title) { super(title); }

	@Override public void extractRenderState(GuiGraphicsExtractor g) { extractRenderState(g, g.mouseX(), g.mouseY(), g.partialTicks()); }
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) { super.extractRenderState(g); }

	@Override public void extractBackground(GuiGraphicsExtractor g) { extractBackground(g, g.mouseX(), g.mouseY(), g.partialTicks()); }
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) { super.extractBackground(g); }
}
