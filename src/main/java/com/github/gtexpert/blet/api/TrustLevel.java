package com.github.gtexpert.blet.api;

/**
 * Represents a player's trust level for EMC actions within a party.
 * <p>
 * EMC trust levels are ordered by privilege: {@code DENY < DEPOSIT_ONLY <
 * WITHDRAW_ONLY < BOTH}. Each level controls what the player can do with
 * party EMC.
 * <p>
 * Ordering: {@code DENY < DEPOSIT_ONLY < WITHDRAW_ONLY < BOTH}.
 * </p>
 */
public enum TrustLevel {

    /** No access — denied all EMC operations */
    DENY,
    /** Can deposit EMC but not withdraw */
    DEPOSIT_ONLY,
    /** Can withdraw EMC but not deposit */
    WITHDRAW_ONLY,
    /** Can both deposit and withdraw EMC */
    BOTH;

    /** Checks if this level is at least the required level. */
    public boolean isAtLeast(TrustLevel required) {
        return this.ordinal() >= required.ordinal();
    }

    /** Checks if deposit is allowed at this level. */
    public boolean canDeposit() {
        return this == DEPOSIT_ONLY || this == BOTH;
    }

    /** Checks if withdraw is allowed at this level. */
    public boolean canWithdraw() {
        return this == WITHDRAW_ONLY || this == BOTH;
    }

    public static TrustLevel of(boolean deposit, boolean withdraw) {
        if (deposit) return withdraw ? BOTH : DEPOSIT_ONLY;
        return withdraw ? WITHDRAW_ONLY : DENY;
    }

    /** Parses a trust level from a string. Defaults to {@code BOTH}. */
    public static TrustLevel fromName(String name) {
        switch (name.toUpperCase()) {
            case "DENY":
                return DENY;
            case "DEPOSIT":
            case "DEPOSIT_ONLY":
                return DEPOSIT_ONLY;
            case "WITHDRAW":
            case "WITHDRAW_ONLY":
                return WITHDRAW_ONLY;
            case "BOTH":
            default:
                return BOTH;
        }
    }
}
