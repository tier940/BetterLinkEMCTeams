package com.github.gtexpert.blet.mixins.projectex;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.latmod.mods.projectex.gui.ContainerLink;
import com.latmod.mods.projectex.tile.TileLink;

@Mixin(ContainerLink.class)
abstract class ContainerLinkMixin {

    @Shadow(remap = false)
    @Final
    public TileLink link;

    @Inject(method = "canInteractWith(Lnet/minecraft/entity/player/EntityPlayer;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void blet$validateAccess(EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (!player.world.isRemote && !LinkAccess.canAccess(player.getUniqueID(), link.owner))
            cir.setReturnValue(false);
    }

    @Inject(method = "enchantItem(Lnet/minecraft/entity/player/EntityPlayer;I)Z", at = @At("HEAD"), cancellable = true)
    private void blet$validateAction(EntityPlayer player, int action, CallbackInfoReturnable<Boolean> cir) {
        if (action < 0 || !player.world.isRemote && !LinkAccess.canAccess(player.getUniqueID(), link.owner)) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = "enchantItem(Lnet/minecraft/entity/player/EntityPlayer;I)Z",
              at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z", remap = false))
    private boolean blet$canConfigure(UUID player, Object owner) {
        return true;
    }
}
