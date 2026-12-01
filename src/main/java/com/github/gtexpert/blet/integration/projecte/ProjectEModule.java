package com.github.gtexpert.blet.integration.projecte;

import java.util.Collections;
import java.util.List;

import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.integration.AddonRegistry;
import com.github.gtexpert.blpc.api.modules.TModule;

import com.github.gtexpert.blet.Tags;
import com.github.gtexpert.blet.api.util.Mods;
import com.github.gtexpert.blet.client.gui.BLETPartyPanel;
import com.github.gtexpert.blet.data.PartyEmcManager;
import com.github.gtexpert.blet.integration.IntegrationSubmodule;
import com.github.gtexpert.blet.module.Modules;

/**
 * ProjectE integration module.
 *
 * <p>
 * Registers the BLPC Addons UI panel via {@code AddonRegistry}
 * and initializes the Party EMC manager.
 * <p>
 * Note: {@code BLETNetwork.init()} is called from {@code BLETMod.init()}
 * instead of this method to avoid double registration of messages.
 * </p>
 */
@TModule(
         moduleID = Modules.MODULE_PROJECT_E,
         containerID = Tags.MODID,
         modDependencies = Mods.Names.PROJECT_E,
         name = "BLET ProjectE",
         description = "ProjectE integration: Party EMC, knowledge, transmutation")
public class ProjectEModule extends IntegrationSubmodule {

    public static final Logger logger = LogManager.getLogger(Tags.MODNAME + " ProjectE");

    @Override
    public Logger getLogger() {
        return logger;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Mods.ProjectE.isModLoaded()) {
            logger.info("BLET ProjectE module pre-init");
        } else {
            logger.debug("BLET ProjectE module skipped — ProjectE not loaded");
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Mods.ProjectE.isModLoaded()) {
            logger.debug("ProjectE integration skipped — mod not loaded");
            return;
        }

        if (event.getSide().isClient()) {
            // Register BLPC Addons panel in the Party screen
            // Uses Tags.MODID as the modId for dedup (BLPC 0.16.1+ API)
            AddonRegistry.register(
                    Tags.MODID,
                    "blpc.addons.projecte.title", "blpc.addons.projecte.tooltip",
                    Mods.ProjectE::isModLoaded,
                    (playerUuid) -> BLETPartyPanel.build(playerUuid));
            logger.info("BLPC Addons panel registered for BLET");
        }
        // Note: BLETNetwork.init() is called from BLETMod.init() to avoid double registration
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        if (Mods.ProjectE.isModLoaded()) {
            logger.info("BLET ProjectE post-init complete");
        }
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        if (Mods.ProjectE.isModLoaded()) {
            PartyEmcManager.get(event.getServer());
        }
    }

    @Override
    public void serverStopping(FMLServerStoppingEvent event) {
        logger.info("BLET ProjectE module shutting down");
    }

    @Override
    public void registerPackets() {}

    @NotNull
    @Override
    public List<Class<?>> getEventBusSubscribers() {
        return Collections.emptyList();
    }
}
