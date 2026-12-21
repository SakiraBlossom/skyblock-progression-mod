package com.sakirablossom.sbpgui.mixin;

import com.sakirablossom.sbpgui.Screens;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** When the game opens the inventory or a chest-like menu on SkyBlock, open ours instead. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen sbpgui$ours(Screen screen) { return Screens.replace(screen); }
}
