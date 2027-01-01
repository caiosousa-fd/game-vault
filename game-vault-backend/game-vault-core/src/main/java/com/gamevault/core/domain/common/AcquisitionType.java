package com.gamevault.core.domain.common;

public enum AcquisitionType {
    PURCHASED,
    GIFTED,
    TRADED,
    UNKNOWN;

    public boolean requiresPrice() {
        return this == PURCHASED;
    }
}
