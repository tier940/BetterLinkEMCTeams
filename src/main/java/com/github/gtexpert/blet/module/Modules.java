package com.github.gtexpert.blet.module;

import com.github.gtexpert.blpc.api.modules.IModuleContainer;
import com.github.gtexpert.blpc.api.modules.ModuleContainer;

import com.github.gtexpert.blet.Tags;

/**
 * BLET's module container. Also the canonical registry of module IDs.
 * <p>
 * Constants here are referenced from each module's {@code @TModule}
 * annotation and from dependency declarations, keeping IDs typo-safe and
 * grep-able.
 * </p>
 */
@ModuleContainer
public class Modules implements IModuleContainer {

    public static final String MODULE_CORE = "core";
    public static final String MODULE_INTEGRATION = "integration";

    // Integration modules
    public static final String MODULE_PROJECT_E = "projecte_integration";
    public static final String MODULE_PROJECT_EX = "projectex_integration";

    @Override
    public String getID() {
        return Tags.MODID;
    }
}
