package com.breakinblocks.pncfluidpatcher;

import com.mojang.logging.LogUtils;
import me.desht.pneumaticcraft.common.recipes.PneumaticCraftRecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.slf4j.Logger;

@Mod(PNCFluidPatcher.MODID)
public class PNCFluidPatcher {
    public static final String MODID = "pncfluidpatcher";
    private static final Logger LOGGER = LogUtils.getLogger();

    public PNCFluidPatcher(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(this::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(this::onDatapackSync);
        LOGGER.info("PNC Fluid Patcher loaded; FluidIngredient tag race patched");
    }

    private void onTagsUpdated(TagsUpdatedEvent event) {
        clearPncCaches("tag update");
    }

    private void onDatapackSync(OnDatapackSyncEvent event) {
        clearPncCaches("datapack sync");
    }

    private static void clearPncCaches(String reason) {
        try {
            PneumaticCraftRecipeType.clearCachedRecipes();
            LOGGER.debug("Cleared PNC recipe / acceptability caches ({})", reason);
        } catch (Throwable t) {
            LOGGER.warn("PNC cache clear failed ({}): {}", reason, t.toString());
        }
    }
}
