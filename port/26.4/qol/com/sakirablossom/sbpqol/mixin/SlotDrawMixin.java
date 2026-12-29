package com.sakirablossom.sbpqol.mixin;

import com.sakirablossom.sbpqol.Bags;
import com.sakirablossom.sbpqol.Locks;
import com.sakirablossom.sbpqol.SlotLevels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft 26.4, where every slot draws itself: the level numbers and padlocks on the slots of every menu. */
@Mixin(SlotWidget.class)
abstract class SlotDrawMixin {
	@Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
	private void sbpqol$level(GuiGraphicsExtractor g, CallbackInfo ci) {
		SlotWidget me = (SlotWidget) (Object) this;
		Slot slot = me.slot();
		Screen screen = Minecraft.getInstance().gui.screen();
		if (!slot.isActive() || !(screen instanceof AbstractContainerScreen<?>)) return;
		g.pose().pushMatrix();
		g.pose().translate(me.getX() + 1 - slot.x, me.getY() + 1 - slot.y);      // our drawing counts from the corner of the menu, like the slots themselves
		SlotLevels.draw(g, slot.getItem(), slot.x, slot.y);
		Locks.draw(g, slot.getItem(), slot.x, slot.y);
		Bags.draw(g, screen, slot);
		g.pose().popMatrix();
	}
}
