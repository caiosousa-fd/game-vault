package com.gamevault.api;

import java.util.UUID;

public final class CanonicalUuid {
    private CanonicalUuid() {
    }

    public static UUID parse(String value) {
        UUID uuid = UUID.fromString(value);
        if (!uuid.toString().equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("Expected a canonical UUID.");
        }
        return uuid;
    }
}
