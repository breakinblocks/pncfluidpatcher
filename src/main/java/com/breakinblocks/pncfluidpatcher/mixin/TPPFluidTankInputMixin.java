package com.breakinblocks.pncfluidpatcher.mixin;

import me.desht.pneumaticcraft.common.block.entity.processing.ThermoPlantBlockEntity;
import me.desht.pneumaticcraft.common.registry.ModRecipeTypes;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "me.desht.pneumaticcraft.common.block.entity.processing.ThermoPlantBlockEntity$ThermopneumaticFluidTankInput", remap = false)
public abstract class TPPFluidTankInputMixin {

    @Inject(method = "isFluidValid", at = @At("HEAD"), cancellable = true)
    private void pncfluidpatcher$amountAgnosticValidation(FluidStack fluid, CallbackInfoReturnable<Boolean> cir) {
        if (fluid.isEmpty()) {
            cir.setReturnValue(true);
            return;
        }
        ThermoPlantBlockEntity outer = ((TPPFluidTankInputAccessor) this).pncfluidpatcher$getOuter();
        Level level = outer.getLevel();
        if (level == null) {
            return;
        }
        boolean accepted = ModRecipeTypes.THERMO_PLANT.get().stream(level)
                .anyMatch(holder -> holder.value().getInputFluid()
                        .map(ingr -> ingr.testFluid(fluid.getFluid()))
                        .orElse(false));
        cir.setReturnValue(accepted);
    }
}
