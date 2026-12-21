package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.BossBars;
import com.sakirablossom.sbpgui.GuiMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/** Draws our boss bars instead of the normal ones. */
@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
	@Shadow @Final private Map<UUID, LerpingBossEvent> events;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void sbpgui$draw(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (!GuiMod.active()) return;
		BossBars.draw(graphics, events.values());
		ci.cancel();
	}
}
