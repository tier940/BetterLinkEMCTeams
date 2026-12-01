package com.github.gtexpert.blet.module;

import java.util.Collections;
import java.util.Set;

import net.minecraft.util.ResourceLocation;

import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.modules.IModule;
import com.github.gtexpert.blpc.api.util.ModUtility;

import com.github.gtexpert.blet.api.util.ModLog;

/**
 * Convenience base for modules that depend on {@code CoreModule}.
 * <p>
 * Subclasses inherit a single-element dependency set pointing at
 * {@link Modules#MODULE_CORE} so they always run after core initialization.
 * </p>
 */
public abstract class BaseModule implements IModule {

    @NotNull
    @Override
    public Logger getLogger() {
        return ModLog.logger;
    }

    @NotNull
    @Override
    public Set<ResourceLocation> getDependencyUids() {
        return Collections.singleton(ModUtility.id(Modules.MODULE_CORE));
    }
}
