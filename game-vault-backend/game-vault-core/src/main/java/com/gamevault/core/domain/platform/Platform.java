package com.gamevault.core.domain.platform;

import lombok.Builder;
import lombok.NonNull;

import java.util.UUID;

@Builder(toBuilder = true)
public record Platform(
        @NonNull UUID id,
        @NonNull String name
) {
    public Platform {
        if (name.isBlank()) {
            throw new IllegalArgumentException("Platform name must not be blank");
        }
    }
}
