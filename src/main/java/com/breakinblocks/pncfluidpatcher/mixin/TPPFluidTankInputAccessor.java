package com.breakinblocks.pncfluidpatcher.mixin;

import me.desht.pneumaticcraft.common.block.entity.processing.ThermoPlantBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "me.desht.pneumaticcraft.common.block.entity.processing.ThermoPlantBlockEntity$ThermopneumaticFluidTankInput", remap = false)
public interface TPPFluidTankInputAccessor {

    @Accessor("this$0")
    ThermoPlantBlockEntity pncfluidpatcher$getOuter();
}
