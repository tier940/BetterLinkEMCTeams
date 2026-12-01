package com.github.gtexpert.blet.common.network.message;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.common.party.ClientPartyCache;

import com.github.gtexpert.blet.api.TrustAction;
import com.github.gtexpert.blet.data.PartyEmcState;

import io.netty.buffer.ByteBuf;

public class EmcSyncPKT implements IMessage {

    private NBTTagCompound snapshot;

    public EmcSyncPKT() {}

    public EmcSyncPKT(Party party, PartyEmcState state) {
        snapshot = new NBTTagCompound();
        if (party == null) return;
        snapshot.setUniqueId("party", party.getPartyId());
        snapshot.setLong("balance", state == null ? 0 : state.getEmc());
        snapshot.setBoolean("emc", state == null || state.isShareEmc());
        snapshot.setBoolean("knowledge", state == null || state.isShareKnowledge());
        NBTTagCompound members = new NBTTagCompound();
        for (UUID member : party.getMemberUUIDs()) {
            NBTTagCompound flags = new NBTTagCompound();
            flags.setBoolean(TrustAction.EMC_DEPOSIT.getNbtKey(), state == null || state.canDepositEmc(member));
            flags.setBoolean(TrustAction.EMC_WITHDRAW.getNbtKey(), state == null || state.canWithdrawEmc(member));
            flags.setBoolean(TrustAction.KNOWLEDGE_SHARE.getNbtKey(), state == null || state.isKnowledgeShared(member));
            members.setTag(member.toString(), flags);
        }
        snapshot.setTag("members", members);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        snapshot = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeTag(buf, snapshot);
    }

    public static class Handler implements IMessageHandler<EmcSyncPKT, IMessage> {

        @Override
        public IMessage onMessage(EmcSyncPKT message, MessageContext ctx) {
            Minecraft minecraft = Minecraft.getMinecraft();
            minecraft.addScheduledTask(() -> {
                if (minecraft.getConnection() != ctx.netHandler) return;
                ClientPartyCache.putAddonData("blet", "snapshot", message.snapshot);
            });
            return null;
        }
    }
}
