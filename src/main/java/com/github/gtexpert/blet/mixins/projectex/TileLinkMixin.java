package com.github.gtexpert.blet.mixins.projectex;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.latmod.mods.projectex.ProjectEXUtils;
import com.latmod.mods.projectex.integration.PersonalEMC;
import com.latmod.mods.projectex.tile.TileLink;

import com.github.gtexpert.blet.data.PartyEmcState;
import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.config.ProjectEConfig;

@Mixin(TileLink.class)
abstract class TileLinkMixin extends TileEntity {

    @Shadow(remap = false)
    public UUID owner;
    @Shadow(remap = false)
    public long storedEMC;
    @Shadow(remap = false)
    private boolean isDirty;
    @Shadow(remap = false)
    @Final
    public ItemStack[] inputSlots;
    @Shadow(remap = false)
    @Final
    public ItemStack[] outputSlots;

    @Shadow(remap = false)
    public abstract boolean learnItems();

    @Unique
    private PartyEmcState blet$sharedState() {
        if (world.isRemote || owner == null) return null;
        PartyEmcState state = SplitKnowledgeProvider.resolveState(world.getMinecraftServer(), owner, true);
        return state != null && state.isShareEmc() ? state : null;
    }

    @Inject(method = "update()V", at = @At("HEAD"), cancellable = true)
    private void blet$burn(CallbackInfo ci) {
        PartyEmcState state = blet$sharedState();
        if (state == null) return;
        ci.cancel();
        if (isDirty) {
            isDirty = false;
            world.markChunkDirty(pos, this);
        }
        if (!state.canDepositEmc(owner)) return;
        if (storedEMC > 0 && state.addEmc(storedEMC) != 0) {
            storedEMC = 0;
            world.markChunkDirty(pos, this);
        }
        IKnowledgeProvider knowledge = null;
        boolean learned = false;
        for (int i = 0; i < inputSlots.length; i++) {
            ItemStack stack = inputSlots[i];
            if (stack.isEmpty()) continue;
            long unit = ProjectEAPI.getEMCProxy().getValue(stack);
            if (unit <= 0) continue;
            double loss = ProjectEConfig.difficulty.covalenceLoss;
            if (!Double.isFinite(loss) || loss < 0) continue;
            BigDecimal amount = BigDecimal.valueOf(unit).multiply(BigDecimal.valueOf(stack.getCount()))
                    .multiply(BigDecimal.valueOf(loss)).setScale(0, RoundingMode.DOWN);
            if (amount.compareTo(BigDecimal.valueOf(Long.MAX_VALUE - state.getEmc())) > 0)
                continue;
            long credit = amount.longValue();
            if (credit > 0 && state.addEmc(credit) == 0) continue;
            inputSlots[i] = ItemStack.EMPTY;
            world.markChunkDirty(pos, this);
            if (learnItems()) {
                if (knowledge == null) knowledge = PersonalEMC.get(world, owner);
                if (knowledge != null) learned |= knowledge.addKnowledge(ProjectEXUtils.fixOutput(stack));
            }
        }
        EntityPlayerMP player = learned ? world.getMinecraftServer().getPlayerList().getPlayerByUUID(owner) : null;
        if (player != null) knowledge.sync(player);
    }

    @Inject(method = "extractItem", at = @At("HEAD"), cancellable = true, remap = false)
    private void blet$extract(int slot, int requested, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        PartyEmcState state = blet$sharedState();
        if (state == null) return;
        int index = slot - inputSlots.length;
        if (index < 0 || index >= outputSlots.length || requested <= 0 || !state.canWithdrawEmc(owner)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack template = outputSlots[index];
        long unit = template.isEmpty() ? 0 : ProjectEAPI.getEMCProxy().getValue(template);
        IKnowledgeProvider knowledge = unit > 0 ? PersonalEMC.get(world, owner) : null;
        if (knowledge == null || !knowledge.hasKnowledge(template)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        int count = (int) Math.min(Math.min(requested, template.getMaxStackSize()), state.getEmc() / unit);
        if (count <= 0 || !simulate && !state.removeEmc(unit * count)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack result = template.copy();
        result.setCount(count);
        cir.setReturnValue(result);
    }

    @Inject(method = "acceptEMC", at = @At("HEAD"), cancellable = true, remap = false)
    private void blet$accept(EnumFacing facing, long amount, CallbackInfoReturnable<Long> cir) {
        PartyEmcState state = blet$sharedState();
        if (state != null) cir.setReturnValue(state.canDepositEmc(owner) ? state.addEmc(amount) : 0L);
    }
}
