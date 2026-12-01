package com.github.gtexpert.blet.mixins.projectex;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.FMLCommonHandler;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.latmod.mods.projectex.integration.OfflineKnowledgeProvider;

import com.github.gtexpert.blet.data.PartyEmcState;
import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.playerData.Transmutation;
import moze_intel.projecte.utils.ItemHelper;

@Mixin(value = OfflineKnowledgeProvider.class, remap = false)
abstract class OfflineKnowledgeProviderMixin {

    @Shadow
    @Final
    public UUID playerId;
    @Shadow
    @Final
    private List<ItemStack> knowledge;
    @Shadow
    private boolean fullKnowledge;
    @Shadow
    private long emc;

    @Inject(method = "serializeNBT()Lnet/minecraft/nbt/NBTTagCompound;", at = @At("RETURN"))
    private void blet$savePersonalEmc(CallbackInfoReturnable<NBTTagCompound> cir) {
        cir.getReturnValue().setLong("transmutationEmc", emc);
    }

    @Inject(method = "deserializeNBT(Lnet/minecraft/nbt/NBTTagCompound;)V", at = @At("RETURN"))
    private void blet$loadPersonalEmc(NBTTagCompound tag, CallbackInfo ci) {
        if (tag.hasKey("transmutationEmc", 4)) emc = Math.max(0, tag.getLong("transmutationEmc"));
    }

    @Unique
    private PartyEmcState blet$state() {
        return SplitKnowledgeProvider.resolveState(FMLCommonHandler.instance().getMinecraftServerInstance(), playerId,
                true);
    }

    @Unique
    private PartyEmcState blet$knowledgeState() {
        PartyEmcState state = blet$state();
        return state != null && state.isShareKnowledge() && state.isKnowledgeShared(playerId) ? state : null;
    }

    @Inject(method = "getEmc", at = @At("HEAD"), cancellable = true)
    private void blet$getEmc(CallbackInfoReturnable<Long> cir) {
        PartyEmcState state = blet$state();
        if (state != null && state.isShareEmc()) cir.setReturnValue(state.getEmc());
    }

    @Inject(method = "setEmc", at = @At("HEAD"), cancellable = true)
    private void blet$setEmc(long emc, CallbackInfo ci) {
        PartyEmcState state = blet$state();
        if (state == null || !state.isShareEmc()) return;
        if (emc > state.getEmc() ? state.canDepositEmc(playerId) : state.canWithdrawEmc(playerId)) state.setEmc(emc);
        ci.cancel();
    }

    @Inject(method = "hasFullKnowledge", at = @At("RETURN"), cancellable = true)
    private void blet$hasFullKnowledge(CallbackInfoReturnable<Boolean> cir) {
        PartyEmcState state = blet$knowledgeState();
        if (state != null && state.hasFullKnowledge()) cir.setReturnValue(true);
    }

    @Inject(method = "setFullKnowledge", at = @At("HEAD"))
    private void blet$grantFullKnowledge(boolean full, CallbackInfo ci) {
        PartyEmcState state = blet$knowledgeState();
        if (full && !fullKnowledge && state != null) state.grantFullKnowledge();
    }

    @Inject(method = "hasKnowledge", at = @At("RETURN"), cancellable = true)
    private void blet$hasKnowledge(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.isEmpty() || cir.getReturnValue()) return;
        PartyEmcState state = blet$knowledgeState();
        if (state != null && (state.hasFullKnowledge() ||
                state.getKnowledge().stream().anyMatch(item -> ItemHelper.basicAreStacksEqual(item, stack)))) {
            cir.setReturnValue(true);
        }
    }

    @Redirect(method = "addKnowledge",
              at = @At(value = "INVOKE",
                       target = "Lcom/latmod/mods/projectex/integration/OfflineKnowledgeProvider;hasKnowledge(Lnet/minecraft/item/ItemStack;)Z"))
    private boolean blet$personalKnowledge(OfflineKnowledgeProvider provider, ItemStack stack) {
        return knowledge.stream().anyMatch(item -> ItemHelper.basicAreStacksEqual(item, stack));
    }

    @Inject(method = "addKnowledge", at = @At("RETURN"))
    private void blet$learn(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        PartyEmcState state = blet$knowledgeState();
        if (state != null) {
            if (stack.getItem() == ObjHandler.tome) state.grantFullKnowledge();
            else state.learn(stack);
        }
    }

    @Inject(method = "getKnowledge", at = @At("RETURN"), cancellable = true)
    private void blet$combineKnowledge(CallbackInfoReturnable<List<ItemStack>> cir) {
        PartyEmcState state = blet$knowledgeState();
        if (state == null || fullKnowledge) return;
        if (state.hasFullKnowledge()) {
            cir.setReturnValue(Transmutation.getCachedTomeKnowledge());
        } else if (!state.getKnowledge().isEmpty()) {
            List<ItemStack> result = new ArrayList<>(cir.getReturnValue());
            for (ItemStack stack : state.getKnowledge()) {
                if (knowledge.stream().noneMatch(item -> ItemHelper.basicAreStacksEqual(item, stack)))
                    result.add(stack);
            }
            cir.setReturnValue(result);
        }
    }
}
