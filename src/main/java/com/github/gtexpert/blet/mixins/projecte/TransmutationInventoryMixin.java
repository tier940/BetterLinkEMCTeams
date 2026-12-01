package com.github.gtexpert.blet.mixins.projecte;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;

@Mixin(value = TransmutationInventory.class, remap = false)
abstract class TransmutationInventoryMixin {

    @Shadow
    @Final
    public IKnowledgeProvider provider;

    @Inject(method = "getAvailableEMC", at = @At("HEAD"), cancellable = true)
    private void blet$available(CallbackInfoReturnable<Long> cir) {
        if (provider instanceof SplitKnowledgeProvider split && split.usesSharedEmc()) {
            cir.setReturnValue(split.canWithdraw() ? split.getEmc() : 0L);
        }
    }

    @Inject(method = "addEmc", at = @At("HEAD"), cancellable = true)
    private void blet$add(long amount, CallbackInfo ci) {
        if (provider instanceof SplitKnowledgeProvider split && split.usesSharedEmc()) {
            if (amount > 0 && split.canDeposit() && amount <= Long.MAX_VALUE - split.getEmc()) {
                split.setEmc(split.getEmc() + amount);
            }
            ci.cancel();
        }
    }

    @Inject(method = "removeEmc", at = @At("HEAD"), cancellable = true)
    private void blet$remove(long amount, CallbackInfo ci) {
        if (provider instanceof SplitKnowledgeProvider split && split.usesSharedEmc()) {
            if (amount > 0 && split.canWithdraw() && amount <= split.getEmc()) {
                split.setEmc(split.getEmc() - amount);
            }
            ci.cancel();
        }
    }

    @Redirect(method = "handleKnowledge",
              at = @At(value = "INVOKE",
                       target = "Lmoze_intel/projecte/api/capabilities/IKnowledgeProvider;hasKnowledge(Lnet/minecraft/item/ItemStack;)Z"))
    private boolean blet$knowsPersonally(IKnowledgeProvider knowledge, ItemStack stack) {
        return knowledge instanceof SplitKnowledgeProvider split ? split.hasPersonalKnowledge(stack) :
                knowledge.hasKnowledge(stack);
    }
}
