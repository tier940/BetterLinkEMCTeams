package com.github.gtexpert.blet.core;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.modules.IModule;
import com.github.gtexpert.blpc.api.modules.TModule;

import com.github.gtexpert.blet.Tags;
import com.github.gtexpert.blet.data.PartyEmcManager;
import com.github.gtexpert.blet.data.PartyEventListener;
import com.github.gtexpert.blet.integration.projecte.provider.PartyKnowledgeListener;
import com.github.gtexpert.blet.module.Modules;

/**
 * Core module — always loaded, runs first.
 * <p>
 * Responsibilities:
 * <ul>
 * <li>Register the {@link PartyEventListener} on the Forge event bus.</li>
 * <li>Initialize the {@link PartyEmcManager} on {@code serverStarting}.</li>
 * <li>Register {@link PartyKnowledgeListener} on the Forge event bus.</li>
 * </ul>
 */
@TModule(
         moduleID = Modules.MODULE_CORE,
         containerID = Tags.MODID,
         name = "BLET Core",
         description = "Core module: Party EMC bridge, event handling, persistence",
         coreModule = true)
public class CoreModule implements IModule {

    public static final Logger logger = LogManager.getLogger(Tags.MODNAME + " Core");

    @Override
    public @NotNull Logger getLogger() {
        return logger;
    }

    @Override
    public Set<ResourceLocation> getDependencyUids() {
        return Collections.emptySet();
    }

    @Override
    public void init(net.minecraftforge.fml.common.event.FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new PartyEventListener());
        MinecraftForge.EVENT_BUS.register(new PartyKnowledgeListener());
        logger.info("Core module initialized");
    }

    @Override
    public void serverStarting(net.minecraftforge.fml.common.event.FMLServerStartingEvent event) {
        PartyEmcManager.get(event.getServer());
    }

    @Override
    public void serverStopping(net.minecraftforge.fml.common.event.FMLServerStoppingEvent event) {
        logger.info("BLET Core shutting down");
    }

    @Override
    public void registerPackets() {}

    @Override
    public @NotNull List<Class<?>> getEventBusSubscribers() {
        return Collections.emptyList();
    }
}
