package com.github.gtexpert.blet.mixins.projecte;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.api.item.IItemEmc;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.container.slots.transmutation.SlotInput;

@Mixin(value = SlotInput.class, remap = false)
abstract class SlotInputMixin {

    @Shadow
    @Final
    private TransmutationInventory inv;

    @Redirect(method = "putStack(Lnet/minecraft/item/ItemStack;)V",
              remap = true,
              at = @At(value = "INVOKE",
                       target = "Lmoze_intel/projecte/api/item/IItemEmc;addEmc(Lnet/minecraft/item/ItemStack;J)J",
                       remap = false))
    private long blet$charge(IItemEmc item, ItemStack stack, long requested) {
        if (!(inv.provider instanceof SplitKnowledgeProvider split) || !split.usesSharedEmc()) {
            return item.addEmc(stack, requested);
        }
        if (requested <= 0 || !split.canWithdraw() || requested > split.getEmc()) return 0;
        long accepted = item.addEmc(stack, requested);
        if (accepted > 0 && accepted <= requested) inv.removeEmc(accepted);
        return accepted;
    }

    @Redirect(method = "putStack(Lnet/minecraft/item/ItemStack;)V",
              remap = true,
              at = @At(value = "INVOKE",
                       target = "Lmoze_intel/projecte/gameObjs/container/inventory/TransmutationInventory;removeEmc(J)V",
                       remap = false))
    private void blet$skipRequestedDebit(TransmutationInventory inventory, long requested) {
        if (!(inventory.provider instanceof SplitKnowledgeProvider split) || !split.usesSharedEmc()) {
            inventory.removeEmc(requested);
        }
    }
}
