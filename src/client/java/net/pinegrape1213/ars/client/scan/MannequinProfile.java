package net.pinegrape1213.ars.client.scan;

import java.util.UUID;

public record MannequinProfile(int entityId, UUID profileUuid, String name, UUID resolveUuid, String provider) {}
