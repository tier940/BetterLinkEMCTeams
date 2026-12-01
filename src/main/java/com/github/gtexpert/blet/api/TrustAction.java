package com.github.gtexpert.blet.api;

/**
 * Enumerates the actions that can be configured per-party via trust levels.
 * <p>
 * Each action maps to one or more BLET integration points.
 * The party owner can set the minimum {@link TrustLevel} required for each action.
 * </p>
 */
public enum TrustAction {

    /** Deposit EMC into the team pool */
    EMC_DEPOSIT("emcDeposit", TrustLevel.BOTH),
    /** Withdraw EMC from the team pool */
    EMC_WITHDRAW("emcWithdraw", TrustLevel.BOTH),
    /** Share knowledge with the team */
    KNOWLEDGE_SHARE("knowledgeShare", TrustLevel.BOTH);

    private final String nbtKey;
    private final TrustLevel defaultLevel;

    TrustAction(String nbtKey, TrustLevel defaultLevel) {
        this.nbtKey = nbtKey;
        this.defaultLevel = defaultLevel;
    }

    /** Returns the NBT key for serialization. */
    public String getNbtKey() {
        return nbtKey;
    }

    /** Returns the default trust level for this action. */
    public TrustLevel getDefaultLevel() {
        return defaultLevel;
    }

    /** Parses a trust action from its NBT key. Returns null if not found. */
    public static TrustAction fromNbtKey(String key) {
        for (TrustAction action : values()) {
            if (action.nbtKey.equals(key)) {
                return action;
            }
        }
        return null;
    }
}
