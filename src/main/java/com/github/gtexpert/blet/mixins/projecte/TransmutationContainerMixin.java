package com.github.gtexpert.blet.mixins.projecte;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.gameObjs.container.slots.transmutation.SlotOutput;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.ItemHelper;

@Mixin(TransmutationContainer.class)
abstract class TransmutationContainerMixin extends Container {

    @Shadow(remap = false)
    @Final
    public TransmutationInventory transmutationInventory;

    @Inject(method = "transferStackInSlot(Lnet/minecraft/entity/player/EntityPlayer;I)Lnet/minecraft/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true)
    private void blet$preflightShiftClick(EntityPlayer player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index < 0 || index >= inventorySlots.size()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        Slot slot = getSlot(index);
        ItemStack stack = slot.getStack();
        if (stack.isEmpty() || !(transmutationInventory.provider instanceof SplitKnowledgeProvider split)) return;
        if (slot instanceof SlotOutput && (EMCHelper.getEmcValue(stack) <= 0 || !split.hasKnowledge(stack))) {
            cir.setReturnValue(ItemStack.EMPTY);
        } else if (slot instanceof SlotOutput && split.usesSharedEmc()) {
            long unit = EMCHelper.getEmcValue(stack);
            IItemHandler inventory = player.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
            if (inventory != null && split.canWithdraw()) {
                int count = (int) Math.min(stack.getMaxStackSize(), split.getEmc() / unit);
                for (int i = 0; i < count; i++) {
                    ItemStack output = ItemHelper.getNormalizedStack(stack);
                    if (!ItemHandlerHelper.insertItemStacked(inventory, output, true).isEmpty() ||
                            !ItemHandlerHelper.insertItemStacked(inventory, output, false).isEmpty())
                        break;
                    transmutationInventory.removeEmc(unit);
                }
                transmutationInventory.updateClientTargets();
            }
            cir.setReturnValue(ItemStack.EMPTY);
        } else if (index > 26 && split.usesSharedEmc()) {
            long unit = EMCHelper.getEmcSellValue(stack);
            if (unit == 0 && stack.getItem() != ObjHandler.tome) return;
            if (!split.canDeposit() || unit < 0 || unit > (Long.MAX_VALUE - split.getEmc()) / stack.getCount()) {
                cir.setReturnValue(ItemStack.EMPTY);
            } else {
                ItemStack learned = stack.copy();
                transmutationInventory.addEmc(unit * stack.getCount());
                slot.putStack(ItemStack.EMPTY);
                transmutationInventory.handleKnowledge(learned);
                cir.setReturnValue(ItemStack.EMPTY);
            }
        }
    }

    @Inject(method = "slotClick(IILnet/minecraft/inventory/ClickType;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true)
    private void blet$outputSwap(int index, int button, ClickType type, EntityPlayer player,
                                 CallbackInfoReturnable<ItemStack> cir) {
        // Vanilla hotbar swap copies the display stack without calling SlotOutput.decrStackSize.
        if (type == ClickType.SWAP && index >= 0 && index < inventorySlots.size() &&
                getSlot(index) instanceof SlotOutput) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
