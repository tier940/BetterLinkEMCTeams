package com.github.gtexpert.blet.integration;

import java.util.Collections;
import java.util.List;

import net.minecraftforge.fml.common.event.FMLInitializationEvent;

import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.modules.TModule;

import com.github.gtexpert.blet.Tags;
import com.github.gtexpert.blet.api.util.ModLog;
import com.github.gtexpert.blet.module.Modules;

/**
 * Umbrella module for third-party integrations.
 * <p>
 * Carries no logic of its own — every {@link IntegrationSubmodule}
 * declares it as a dependency, so disabling this module in config
 * disables all integrations at once.
 * </p>
 */
@TModule(
         moduleID = Modules.MODULE_INTEGRATION,
         containerID = Tags.MODID,
         name = "BLET Integration",
         description = "General BLET Integration Module. Disabling this disables all integration modules.")
public class IntegrationModule extends IntegrationSubmodule {

    @NotNull
    @Override
    public Logger getLogger() {
        return ModLog.logger;
    }

    @NotNull
    @Override
    public List<Class<?>> getEventBusSubscribers() {
        return Collections.singletonList(this.getClass());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
    }
}
