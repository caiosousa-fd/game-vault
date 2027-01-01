package com.gamevault.core.domain.common;

import lombok.NonNull;

import java.math.BigDecimal;
import java.util.Currency;

public record Money(
        @NonNull BigDecimal amount,
        @NonNull Currency currency
) {
    public static final int SCALE = 2;

    public Money {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (amount.scale() > SCALE) {
            throw new IllegalArgumentException("Amount cannot have more than two decimal places");
        }
        amount = amount.setScale(SCALE);
    }
}
