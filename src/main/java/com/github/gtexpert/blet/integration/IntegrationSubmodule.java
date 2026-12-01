package com.github.gtexpert.blet.integration;

import java.util.Collections;
import java.util.Set;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.NotNull;

import com.github.gtexpert.blpc.api.util.ModUtility;

import com.github.gtexpert.blet.module.BaseModule;
import com.github.gtexpert.blet.module.Modules;

/**
 * Base class for mod-specific integration modules.
 * <p>
 * Declaring {@link IntegrationModule} as a hard dependency means
 * turning integrations off in config cascades to every submodule
 * automatically.
 * </p>
 */
public abstract class IntegrationSubmodule extends BaseModule {

    private static final Set<ResourceLocation> DEPENDENCY_UID = Collections.singleton(
            ModUtility.id(Modules.MODULE_INTEGRATION));

    @NotNull
    @Override
    public Set<ResourceLocation> getDependencyUids() {
        return DEPENDENCY_UID;
    }
}
