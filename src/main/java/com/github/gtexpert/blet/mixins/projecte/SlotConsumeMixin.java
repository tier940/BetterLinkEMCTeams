package com.github.gtexpert.blet.mixins.projecte;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.container.slots.transmutation.SlotConsume;
import moze_intel.projecte.utils.EMCHelper;

@Mixin(SlotConsume.class)
abstract class SlotConsumeMixin {

    @Shadow(remap = false)
    @Final
    private TransmutationInventory inv;

    @Inject(method = "isItemValid(Lnet/minecraft/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void blet$validate(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (inv.provider instanceof SplitKnowledgeProvider split && split.usesSharedEmc()) {
            cir.setReturnValue(blet$canConsume(split, stack));
        }
    }

    @Inject(method = "putStack(Lnet/minecraft/item/ItemStack;)V", at = @At("HEAD"), cancellable = true)
    private void blet$consume(ItemStack stack, CallbackInfo ci) {
        if (!(inv.provider instanceof SplitKnowledgeProvider split) || !split.usesSharedEmc()) return;
        ci.cancel();
        if (!blet$canConsume(split, stack)) return;
        ItemStack learned = stack.copy();
        inv.addEmc(EMCHelper.getEmcSellValue(stack) * stack.getCount());
        stack.setCount(0);
        ((SlotConsume) (Object) this).onSlotChanged();
        inv.handleKnowledge(learned);
    }

    @org.spongepowered.asm.mixin.Unique
    private static boolean blet$canConsume(SplitKnowledgeProvider split, ItemStack stack) {
        if (stack.isEmpty() || !split.canDeposit()) return false;
        long unit = EMCHelper.getEmcSellValue(stack);
        return unit >= 0 && (EMCHelper.doesItemHaveEmc(stack) || stack.getItem() == ObjHandler.tome) &&
                unit <= (Long.MAX_VALUE - split.getEmc()) / stack.getCount();
    }
}
