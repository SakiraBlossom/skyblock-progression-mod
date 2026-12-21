package com.sakirablossom.sbpgui.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets our screens put slots in other places. Only changes where they are drawn. */
@Mixin(Slot.class)
public interface SlotAccessor {
	@Mutable @Accessor("x") void sbpgui$setX(int x);
	@Mutable @Accessor("y") void sbpgui$setY(int y);
}
