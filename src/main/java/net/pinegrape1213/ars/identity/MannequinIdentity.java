package net.pinegrape1213.ars.identity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.CustomData;

import java.util.UUID;

public final class MannequinIdentity {

    private static final String ROOT = "ars", RESOLVE_UUID = "resolve_uuid", PROVIDER = "provider";
    public static final UUID UNRESOLVED_UUID = new UUID(0L, 0L);

    private MannequinIdentity() {}

    private static CompoundTag getTag(Entity entity) {
        if (entity == null) return new CompoundTag();
        CustomData data = entity.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();}

    public static boolean has(Entity entity) {
        CompoundTag root = getTag(entity).getCompound(ROOT).orElse(new CompoundTag());
        String provider = root.getString(PROVIDER).orElse(null);
        return provider != null && !provider.isBlank();}

    public static boolean isResolved(Entity entity) {return has(entity) && getResolveUuid(entity) != null;}

    public static boolean isUnresolved(UUID uuid) {return uuid == null || UNRESOLVED_UUID.equals(uuid);}

    public static UUID getResolveUuid(Entity entity) {
        CompoundTag root = getTag(entity).getCompound(ROOT).orElse(new CompoundTag());
        String value = root.getString(RESOLVE_UUID).orElse(null);
        if (value == null || value.isBlank()) return null;
        try {return UUID.fromString(value);} catch (IllegalArgumentException ignored) {return null;}
    }

    public static String getProvider(Entity entity) {
        CompoundTag root = getTag(entity).getCompound(ROOT).orElse(new CompoundTag());
        return root.getString(PROVIDER).orElse(null);
    }

    public static void save(Entity entity, UUID resolveUuid, String provider) {
        if (entity == null || provider == null || provider.isBlank()) return;
        CompoundTag data = getTag(entity), root = data.getCompound(ROOT).orElse(new CompoundTag());
        if (resolveUuid == null) root.remove(RESOLVE_UUID);
        else root.putString(RESOLVE_UUID, resolveUuid.toString());
        root.putString(PROVIDER, provider); data.put(ROOT, root);
        entity.setComponent(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }
}