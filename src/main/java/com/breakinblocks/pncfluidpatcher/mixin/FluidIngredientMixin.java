package com.breakinblocks.pncfluidpatcher.mixin;

import me.desht.pneumaticcraft.api.crafting.ingredient.FluidIngredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.List;

@Mixin(value = FluidIngredient.class, remap = false)
public abstract class FluidIngredientMixin {

    @Shadow @Final private FluidIngredient.Value[] fluidValues;

    @Inject(method = "getFluidEntryList", at = @At("HEAD"), cancellable = true)
    private void pncfluidpatcher$alwaysResolveTags(CallbackInfoReturnable<List<FluidIngredient.FluidEntry>> cir) {
        cir.setReturnValue(Arrays.stream(fluidValues)
                .flatMap(val -> val.getFluids().stream())
                .distinct()
                .toList());
    }
}
