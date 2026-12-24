package com.sakirablossom.sbpgui.mixin;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reads how fast a thing on show turns to a new place. Only looks. */
@Mixin(Display.class)
public interface DisplayAccessor {
	@Invoker("getPosRotInterpolationDuration") int sbpgui$turnTime();
}
