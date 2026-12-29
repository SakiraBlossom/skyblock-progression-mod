package @PACKAGE@;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** The same for buttons and other parts of a screen. */
abstract class OldWidget extends AbstractWidget {
	protected OldWidget(int x, int y, int w, int h, Component text) { super(x, y, w, h, text); }

	@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) { extractWidgetRenderState(g, g.mouseX(), g.mouseY(), g.partialTicks()); }
	protected abstract void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a);
}
