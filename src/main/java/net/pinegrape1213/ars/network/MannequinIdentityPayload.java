package net.pinegrape1213.ars.network;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

public record MannequinIdentityPayload(int entityId, UUID profileUuid, UUID resolveUuid, String provider)
        implements CustomPacketPayload {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("auto-restore-skin", "mannequin_identity");
    public static final Type<MannequinIdentityPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, MannequinIdentityPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MannequinIdentityPayload::entityId,
            UUIDUtil.STREAM_CODEC, MannequinIdentityPayload::profileUuid,
            UUIDUtil.STREAM_CODEC, MannequinIdentityPayload::resolveUuid,
            ByteBufCodecs.STRING_UTF8, MannequinIdentityPayload::provider,
            MannequinIdentityPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}