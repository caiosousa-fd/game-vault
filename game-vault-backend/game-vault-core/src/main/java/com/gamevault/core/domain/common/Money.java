package com.gamevault.core.domain.common;

import lombok.NonNull;

import java.math.BigDecimal;
import java.util.Currency;

public record Money(
        @NonNull BigDecimal amount,
        @NonNull Currency currency
) {
    public Money {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (amount.scale() > 2) {
            throw new IllegalArgumentException("Amount cannot have more than two decimal places");
        }
        amount = amount.setScale(2);
    }
}
