package com.github.gtexpert.blet.mixins.projectex;

import java.util.UUID;

import net.minecraft.tileentity.TileEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.latmod.mods.projectex.block.EnumTier;
import com.latmod.mods.projectex.tile.TilePowerFlower;
import com.latmod.mods.projectex.tile.TileRelay;

import com.github.gtexpert.blet.data.PartyEmcState;
import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

@Mixin(TilePowerFlower.class)
abstract class TilePowerFlowerMixin extends TileEntity {

    @Shadow(remap = false)
    public UUID owner;
    @Shadow(remap = false)
    public long storedEMC;

    @Inject(method = "update()V", at = @At("HEAD"), cancellable = true)
    private void blet$credit(CallbackInfo ci) {
        if (world.isRemote || world.getTotalWorldTime() % 20 != TileRelay.mod(hashCode(), 20) || owner == null) return;
        PartyEmcState state = SplitKnowledgeProvider.resolveState(world.getMinecraftServer(), owner, true);
        if (state == null || !state.isShareEmc()) return;
        ci.cancel();
        if (!state.canDepositEmc(owner)) return;
        double output = EnumTier.byMeta(getBlockMetadata()).properties.powerFlowerOutput();
        if (!Double.isFinite(output) || output < 0 || output >= 0x1.0p63) return;
        long generated = (long) output;
        if (generated > Long.MAX_VALUE - storedEMC) return;
        long amount = storedEMC + generated;
        if (state.addEmc(amount) > 0 && storedEMC != 0) {
            storedEMC = 0;
            markDirty();
        }
    }
}
