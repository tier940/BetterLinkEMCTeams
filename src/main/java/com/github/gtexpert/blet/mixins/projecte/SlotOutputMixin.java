package com.github.gtexpert.blet.mixins.projecte;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.container.slots.transmutation.SlotOutput;
import moze_intel.projecte.utils.EMCHelper;

@Mixin(SlotOutput.class)
abstract class SlotOutputMixin {

    @Shadow(remap = false)
    @Final
    private TransmutationInventory inv;

    @Inject(method = "canTakeStack(Lnet/minecraft/entity/player/EntityPlayer;)Z", at = @At("HEAD"), cancellable = true)
    private void blet$validate(EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = ((SlotOutput) (Object) this).getStack();
        if (!stack.isEmpty() && !inv.provider.hasKnowledge(stack)) cir.setReturnValue(false);
    }

    @Inject(method = "decrStackSize(I)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void blet$preflight(int count, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack stack = ((SlotOutput) (Object) this).getStack();
        long unit = EMCHelper.getEmcValue(stack);
        if (stack.isEmpty() || count <= 0 || unit <= 0 || unit > inv.getAvailableEMC() / count ||
                !inv.provider.hasKnowledge(stack)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
