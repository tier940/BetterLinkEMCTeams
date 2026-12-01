package com.github.gtexpert.blet.api;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/**
 * Public API for BLET.
 *
 * <p>
 * This class is the main entry point for other mods that want to interact
 * with BLET's Party EMC system. It mirrors the pattern used by ProjectE and
 * BLPC — a static utility class that delegates to the active module.
 * </p>
 *
 * <p>
 * Usage example:
 * </p>
 * 
 * <pre>
 * 
 * {
 *     &#64;code
 *     // Get player's effective EMC (personal or party)
 *     long emc = BLETAmbientAPI.getEffectiveEmc(player);
 *
 *     // Spend party EMC (requires ADMIN+ in party)
 *     boolean spent = BLETAmbientAPI.spendEmc(player, 1000L);
 *
 *     // Get EMC value of an item
 *     long value = BLETAmbientAPI.getEmcValue(itemStack);
 * }
 * </pre>
 *
 * @see com.github.gtexpert.blet.integration.projecte.ProjectEIntegration
 */
public final class BLETAmbientAPI {

    private BLETAmbientAPI() {
        // utility class
    }

    /**
     * Returns the current effective EMC for the player, considering party
     * membership.
     *
     * <p>
     * If the player is in a party, returns the Party EMC balance.
     * Otherwise, returns the player's personal EMC.
     * </p>
     *
     * @param player the player to query
     * @return the effective EMC value
     */
    public static long getEffectiveEmc(EntityPlayerMP player) {
        return com.github.gtexpert.blet.integration.projecte.ProjectEIntegration
                .getEffectiveEmc(player);
    }

    /**
     * Attempts to spend EMC for the player.
     *
     * <p>
     * If in a party, checks ADMIN+ permission and deducts from the
     * Party EMC pool. Otherwise, deducts from personal EMC.
     * </p>
     *
     * @param player the player to spend for
     * @param amount the amount to spend
     * @return {@code true} if the EMC was successfully spent
     */
    public static boolean spendEmc(EntityPlayerMP player, long amount) {
        return com.github.gtexpert.blet.integration.projecte.ProjectEIntegration
                .spendEmc(player, amount);
    }

    /**
     * Adds EMC to the player's effective pool.
     *
     * <p>
     * If in a party, contributes to Party EMC. Otherwise, adds to personal
     * EMC.
     * </p>
     *
     * @param player the player to credit
     * @param amount the amount to add
     */
    public static void addEmc(EntityPlayerMP player, long amount) {
        com.github.gtexpert.blet.integration.projecte.ProjectEIntegration
                .addEmc(player, amount);
    }

    /**
     * Gets the EMC value of an ItemStack via ProjectE's EMC proxy.
     *
     * @param stack the item stack to query
     * @return the EMC value, or 0 if the item has no value
     */
    public static long getEmcValue(ItemStack stack) {
        return com.github.gtexpert.blet.integration.projecte.ProjectEIntegration
                .getEmcValue(stack);
    }

    /**
     * Checks if the player can spend from the party EMC pool.
     *
     * @param player the player to check
     * @return {@code true} if the player is ADMIN+ in their party, or has no
     *         party
     */
    public static boolean canSpendPartyEmc(EntityPlayerMP player) {
        return com.github.gtexpert.blet.integration.projecte.ProjectEIntegration
                .canSpendPartyEmc(player);
    }
}
