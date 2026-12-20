package com.gamevault.core.domain.game;

import com.gamevault.core.domain.common.ItemCondition;
import lombok.NonNull;

public record PhysicalGameCopy(
        @NonNull ItemCondition condition,
        boolean hasBox,
        boolean hasManual
) implements GameCopy {

    @Override
    public GameFormat format() {
        return GameFormat.PHYSICAL;
    }
}
