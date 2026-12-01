package com.github.gtexpert.blet.api.util;

import java.util.function.Function;

import net.minecraftforge.fml.common.Loader;

/**
 * Enum of known mod IDs with lazy-loaded presence check.
 * Mirrors {@code com.github.gtexpert.blpc.api.util.Mods} pattern.
 */
public enum Mods {

    ProjectE(Names.PROJECT_E),
    ProjectEX(Names.PROJECT_EX);

    public static class Names {

        public static final String PROJECT_E = "projecte";
        public static final String PROJECT_EX = "projectex";
    }

    private final String ID;
    private final Function<Mods, Boolean> extraCheck;
    protected Boolean modLoaded;

    Mods(String ID) {
        this.ID = ID;
        this.extraCheck = null;
    }

    public boolean isModLoaded() {
        if (this.modLoaded == null) {
            this.modLoaded = Loader.isModLoaded(this.ID);
            if (this.modLoaded) {
                if (this.extraCheck != null && !this.extraCheck.apply(this)) {
                    this.modLoaded = false;
                }
            }
        }
        return this.modLoaded;
    }
}
