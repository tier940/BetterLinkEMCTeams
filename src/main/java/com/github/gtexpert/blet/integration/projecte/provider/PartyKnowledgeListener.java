package com.github.gtexpert.blet.integration.projecte.provider;

import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import moze_intel.projecte.impl.KnowledgeImpl;

public final class PartyKnowledgeListener {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof EntityPlayer player) || player instanceof FakePlayer) return;
        // Keep the original ForgeCaps key so existing ProjectE saves and ProjectEX can read it.
        Map<ResourceLocation, ICapabilityProvider> caps = ReflectionHelper.getPrivateValue(
                AttachCapabilitiesEvent.class, event, "caps");
        caps.computeIfPresent(KnowledgeImpl.Provider.NAME, (key, original) -> new SplitKnowledgeProvider(player));
    }
}
