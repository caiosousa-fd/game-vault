package com.gamevault.core.domain.console;

import com.gamevault.core.domain.common.AcquisitionDetails;
import com.gamevault.core.domain.common.ItemCondition;
import lombok.Builder;
import lombok.NonNull;

import java.util.UUID;

@Builder(toBuilder = true)
public record Console(
        @NonNull UUID id,
        @NonNull UUID platformId,
        @NonNull String model,
        @NonNull ConsoleMetadata metadata,
        @NonNull ItemCondition condition,
        @NonNull AcquisitionDetails acquisitionDetails
) {
    public Console {
        if (model.isBlank()) {
            throw new IllegalArgumentException("Model must not be blank");
        }
    }
}
