package com.github.gtexpert.blet.integration.projecte;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;

public final class ProjectEIntegration {

    private ProjectEIntegration() {}

    public static long getEffectiveEmc(EntityPlayerMP player) {
        IKnowledgeProvider provider = player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY, null);
        return provider == null ? 0 : provider.getEmc();
    }

    public static boolean canSpendPartyEmc(EntityPlayerMP player) {
        return !(player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY,
                null) instanceof SplitKnowledgeProvider split) || split.canWithdraw();
    }

    public static boolean spendEmc(EntityPlayerMP player, long amount) {
        IKnowledgeProvider provider = player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY, null);
        if (provider == null || amount <= 0 || !canSpendPartyEmc(player) || amount > provider.getEmc()) return false;
        provider.setEmc(provider.getEmc() - amount);
        provider.sync(player);
        return true;
    }

    public static void addEmc(EntityPlayerMP player, long amount) {
        IKnowledgeProvider provider = player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY, null);
        if (provider == null || amount <= 0 || amount > Long.MAX_VALUE - provider.getEmc()) return;
        if (provider instanceof SplitKnowledgeProvider split && !split.canDeposit()) return;
        provider.setEmc(provider.getEmc() + amount);
        provider.sync(player);
    }

    public static long getEmcValue(ItemStack stack) {
        return ProjectEAPI.getEMCProxy().getValue(stack);
    }
}
