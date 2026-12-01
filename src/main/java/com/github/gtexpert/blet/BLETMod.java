package com.github.gtexpert.blet;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLConstructionEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;

import com.github.gtexpert.blpc.modules.ModuleManager;

import com.github.gtexpert.blet.api.util.Mods;
import com.github.gtexpert.blet.common.network.BLETNetwork;
import com.github.gtexpert.blet.module.Modules;

/**
 * Main mod class for BetterLinkEMCTeam (BLET).
 */
@Mod(modid = Tags.MODID,
     version = Tags.VERSION,
     name = Tags.MODNAME,
     acceptedMinecraftVersions = "[1.12.2]",
     dependencies = "required-after:blpc@[0.19.0-beta,);" + "required-after:" + Mods.Names.PROJECT_E + ";" + "after:" +
             Mods.Names.PROJECT_EX + ";")
public class BLETMod {

    public static BLETMod INSTANCE;

    private ModuleManager moduleManager;

    @EventHandler
    public void onConstruction(FMLConstructionEvent event) {
        INSTANCE = this;
        moduleManager = ModuleManager.getInstance();
        moduleManager.registerContainer(new Modules());
        moduleManager.setup(event.getASMHarvestedData(),
                Loader.instance().getConfigDir());
        moduleManager.onConstruction(event);
    }

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {}

    @EventHandler
    public void init(FMLInitializationEvent event) {
        BLETNetwork.init();
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {}

    @EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {}

    @EventHandler
    public void serverStarting(FMLServerStartingEvent event) {}

    @EventHandler
    public void serverStarted(FMLServerStartedEvent event) {}

    @EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {}

    /**
     * Returns the active module manager instance.
     */
    public ModuleManager getModuleManager() {
        return moduleManager;
    }
}
