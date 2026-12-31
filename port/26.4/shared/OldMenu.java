package @PACKAGE@;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Since 26.4 every slot of a menu is a small part of the screen of its own that draws itself. Our menus move slots around and draw around them,
 * so here the screen draws its slots like before. Clicking, dragging, number keys and moving with the arrow keys are still all the game's.
 */
abstract class OldMenu<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	/** The slot under the mouse, or null. */
	protected Slot hoveredSlot;
	private final Map<Slot, Place> places = new IdentityHashMap<>();

	protected OldMenu(T menu, Inventory inventory, Component title) { super(menu, inventory, title); }

	/** A slot that is always where the slot is, also when we move it. */
	private final class Place extends SlotWidget {
		private boolean own;
		Place(Slot slot) { super(slot, OldMenu.this.minecraft, OldMenu.this.imageWidth, OldMenu.this.leftPos, OldMenu.this.topPos, SlotWidget.defaultTooltip(OldMenu.this.minecraft)); }
		@Override public int getX() { return slot().x + leftPos - 1; }
		@Override public int getY() { return slot().y + topPos - 1; }
		/** The menu says what counts as "over the slot", like before 26.4: a whole card for its slot, and nothing that is scrolled out of sight. */
		@Override protected boolean areCoordinatesInRectangle(double x, double y) { return isHovering(slot().x, slot().y, 16, 16, x, y); }
		/** Slots we put far away are not there for the keyboard either. */
		@Override public boolean isActive() { return super.isActive() && slot().x > -1000; }
		@Override protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor g) {}
		@Override protected void extractSlotHighlight(GuiGraphicsExtractor g, Identifier sprite) { if (!own) super.extractSlotHighlight(g, sprite); }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			if (!slot().isActive()) return;
			extractSlotHighlight(g, SLOT_HIGHLIGHT_BACK_SPRITE);
			own = true;
			try { extractSlot(g, slot(), g.mouseX(), g.mouseY()); } finally { own = false; }
			extractSlotHighlight(g, SLOT_HIGHLIGHT_FRONT_SPRITE);
		}
		void game(GuiGraphicsExtractor g) { super.extractWidgetRenderState(g); }
	}

	@Override protected void updateSlotWidgets() {
		places.clear();
		List<SlotWidget> all = new ArrayList<>();
		for (Slot s : menu.slots) { Place p = new Place(s); places.put(s, p); all.add(p); }
		setSlotWidgets(all);
	}

	/** The groups of slots reach over everything between their slots, also over our buttons: they never take a click away from them. */
	@Override public Optional<GuiEventListener> getChildAt(double x, double y) {
		for (GuiEventListener c : children()) if (!(c instanceof SlotGroup) && c.isMouseOver(x, y)) return Optional.of(c);
		return Optional.empty();
	}
	@Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
		SlotWidget at = getHoveredSlot();
		return at != null && at.mouseScrolled(x, y, dx, dy) || super.mouseScrolled(x, y, dx, dy);
	}

	@Override public void extractRenderState(GuiGraphicsExtractor g) { extractRenderState(g, g.mouseX(), g.mouseY(), g.partialTicks()); }
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) { super.extractRenderState(g); extractTooltip(g, mouseX, mouseY); }
	@Override public void extractBackground(GuiGraphicsExtractor g) { extractBackground(g, g.mouseX(), g.mouseY(), g.partialTicks()); }
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) { super.extractBackground(g); }
	@Override protected void extractLabels(GuiGraphicsExtractor g) { extractLabels(g, g.mouseX(), g.mouseY()); }
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) { super.extractLabels(g); }

	@Override protected void extractSlots(GuiGraphicsExtractor g) {
		SlotWidget at = getHoveredSlot();
		hoveredSlot = at == null ? null : at.slot();
		super.extractSlots(g);
	}
	/** Draws one slot: its item, or what the game shows in it while you drag. */
	protected void extractSlot(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY) { Place p = places.get(slot); if (p != null) p.game(g); }

	protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {}
	protected List<Component> getTooltipFromContainerItem(ItemStack stack) { return Screen.getTooltipFromItem(minecraft, stack); }

	@Override protected void slotClicked(SlotWidget at, int id, int button, ContainerInput input) { slotClicked(at == null ? null : at.slot(), id, button, input); }
	protected void slotClicked(Slot slot, int id, int button, ContainerInput input) { super.slotClicked(slot == null ? null : places.get(slot), id, button, input); }

	@Override protected boolean hasClickedOutside(double x, double y) { return hasClickedOutside(x, y, leftPos, topPos); }
	protected boolean hasClickedOutside(double x, double y, int left, int top) { return super.hasClickedOutside(x, y); }
}
