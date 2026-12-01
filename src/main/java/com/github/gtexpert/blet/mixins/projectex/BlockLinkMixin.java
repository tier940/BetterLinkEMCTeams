package com.github.gtexpert.blet.mixins.projectex;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.latmod.mods.projectex.block.BlockLink;

@Mixin(BlockLink.class)
abstract class BlockLinkMixin {

    @Redirect(method = "onBlockActivated(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/EnumHand;Lnet/minecraft/util/EnumFacing;FFF)Z",
              at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z", remap = false))
    private boolean blet$canOpen(UUID player, Object owner) {
        return LinkAccess.canAccess(player, (UUID) owner);
    }
}
