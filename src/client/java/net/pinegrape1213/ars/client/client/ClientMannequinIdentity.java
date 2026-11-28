package net.pinegrape1213.ars.client.client;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientMannequinIdentity {

    private static final ConcurrentHashMap<Integer, Identity> IDENTITIES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, Identity> PROFILE_IDENTITIES = new ConcurrentHashMap<>();

    private ClientMannequinIdentity() {}

    public static void put(int entityId, UUID profileUuid, UUID resolveUuid, String provider) {
        if (profileUuid == null || resolveUuid == null) return;
        if (provider == null || provider.isBlank()) return;
        Identity identity = new Identity(profileUuid, resolveUuid, provider);
        IDENTITIES.put(entityId, identity); PROFILE_IDENTITIES.put(profileUuid, identity);}

    public static Identity get(int entityId) {
        return IDENTITIES.get(entityId);
    }

    public static Identity get(UUID profileUuid) {
        if (profileUuid == null) return null;
        return PROFILE_IDENTITIES.get(profileUuid);}

    public static void remove(int entityId) {
        Identity identity = IDENTITIES.remove(entityId);
        if (identity != null) PROFILE_IDENTITIES.remove(identity.profileUuid());}

    public static void clear() {IDENTITIES.clear(); PROFILE_IDENTITIES.clear();}

    public record Identity(UUID profileUuid, UUID resolveUuid, String provider) { }
}