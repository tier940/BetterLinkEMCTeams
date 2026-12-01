package com.github.gtexpert.blet.common.network.message;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyProviderRegistry;
import com.github.gtexpert.blpc.api.party.PartyRole;

import com.github.gtexpert.blet.api.TrustAction;
import com.github.gtexpert.blet.api.TrustLevel;
import com.github.gtexpert.blet.data.PartyEmcManager;
import com.github.gtexpert.blet.data.PartyEmcState;

import io.netty.buffer.ByteBuf;

/**
 * C→S packet for changing sharing settings or trust levels on a Party.
 * <p>
 * Sent when an OWNER/ADMIN toggles EMC or Knowledge sharing via the
 * BLETPartyPanel. Only the setting being toggled is carried; the other
 * setting is left unchanged.
 * </p>
 */
public class ShareSettingAction implements IMessage {

    private UUID partyId;
    /** Which setting to change: "emc", "knowledge", or a TrustAction NBT key. */
    private String setting;
    private boolean value;
    /** Member UUID for per-member trust level changes. */
    private UUID memberId;

    public ShareSettingAction() {}

    /**
     * Creates a share-setting change packet.
     *
     * @param partyId the party to modify
     * @param setting "emc" or "knowledge"
     * @param value   new value
     */
    public ShareSettingAction(UUID partyId, String setting, boolean value) {
        this.partyId = partyId;
        this.setting = setting;
        this.value = value;
    }

    /**
     * Creates a trust-level change packet.
     *
     * @param partyId  the party to modify
     * @param setting  TrustAction NBT key (e.g. "emcDeposit", "emcWithdraw", "knowledgeShare")
     * @param value    {@code true} for ALLOW, {@code false} for DENY
     * @param memberId the member whose trust level to change
     */
    public ShareSettingAction(UUID partyId, String setting, boolean value, UUID memberId) {
        this.partyId = partyId;
        this.setting = setting;
        this.value = value;
        this.memberId = memberId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        long msb = buf.readLong();
        long lsb = buf.readLong();
        partyId = new UUID(msb, lsb);
        int len = buf.readInt();
        if (len < 1 || len > 14 || buf.readableBytes() < len + 2) {
            throw new IllegalArgumentException("Invalid sharing setting length");
        }
        byte[] bytes = new byte[len];
        buf.readBytes(bytes);
        setting = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        value = buf.readBoolean();
        boolean hasMemberId = buf.readBoolean();
        if (hasMemberId) {
            msb = buf.readLong();
            lsb = buf.readLong();
            memberId = new UUID(msb, lsb);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(partyId.getMostSignificantBits());
        buf.writeLong(partyId.getLeastSignificantBits());
        byte[] bytes = setting.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
        buf.writeBoolean(value);
        buf.writeBoolean(memberId != null);
        if (memberId != null) {
            buf.writeLong(memberId.getMostSignificantBits());
            buf.writeLong(memberId.getLeastSignificantBits());
        }
    }

    public UUID getPartyId() {
        return partyId;
    }

    public String getSetting() {
        return setting;
    }

    public boolean isValue() {
        return value;
    }

    public UUID getMemberId() {
        return memberId;
    }

    boolean apply(PartyEmcManager manager, Party party, UUID senderId) {
        if (party == null || !party.getPartyId().equals(partyId)) return false;
        PartyRole role = party.getRole(senderId);
        if (role != PartyRole.OWNER && role != PartyRole.ADMIN) return false;

        TrustAction action = TrustAction.fromNbtKey(setting);
        if (memberId != null) {
            if (action == null || !party.isMember(memberId)) return false;
            PartyEmcState state = manager.getState(partyId);
            switch (action) {
                case EMC_DEPOSIT:
                    state.setEmcLevel(memberId, TrustLevel.of(value, state.canWithdrawEmc(memberId)));
                    break;
                case EMC_WITHDRAW:
                    state.setEmcLevel(memberId, TrustLevel.of(state.canDepositEmc(memberId), value));
                    break;
                case KNOWLEDGE_SHARE:
                    state.setKnowledgeShare(memberId, value);
                    break;
            }
        } else if ("emc".equals(setting)) {
            manager.getState(partyId).setShareEmc(value);
        } else if ("knowledge".equals(setting)) {
            manager.getState(partyId).setShareKnowledge(value);
        } else {
            return false;
        }
        manager.markDirty();
        return true;
    }

    /** Server-side handler. */
    public static class Handler implements IMessageHandler<ShareSettingAction, IMessage> {

        @Override
        public IMessage onMessage(ShareSettingAction message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            MinecraftServer server = player.server;

            server.addScheduledTask(() -> {
                UUID senderId = player.getUniqueID();
                if (server.getPlayerList().getPlayerByUUID(senderId) != player) return;
                Party party = PartyProviderRegistry.getSafe().map(provider -> provider.getEffectiveParty(senderId))
                        .orElse(null);
                PartyEmcManager manager = PartyEmcManager.get(server);
                if (manager != null) message.apply(manager, party, senderId);
            });
            return null;
        }
    }
}
