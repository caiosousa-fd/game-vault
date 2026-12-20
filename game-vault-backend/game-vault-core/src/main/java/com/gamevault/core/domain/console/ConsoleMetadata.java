package com.gamevault.core.domain.console;

import com.gamevault.core.domain.common.ItemRegion;
import lombok.Builder;
import lombok.NonNull;

import java.net.URI;

@Builder(toBuilder = true)
public record ConsoleMetadata(
        @NonNull ItemRegion region,
        String variant,
        URI imageUrl,
        String notes
) {
    public ConsoleMetadata {
        if (variant != null && variant.isBlank()) {
            throw new IllegalArgumentException(
                    "Variant must be null or contain text"
            );
        }
    }
}
