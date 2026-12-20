package com.gamevault.core.domain.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {
    private static final Currency EUR = Currency.getInstance("EUR");

    @Test
    void shouldRequireAmountAndCurrency() {
        assertThrows(NullPointerException.class, () -> new Money(null, EUR));
        assertThrows(NullPointerException.class, () -> new Money(BigDecimal.ONE, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "10.999"})
    void shouldRejectInvalidAmount(String amount) {
        assertThrows(IllegalArgumentException.class, () -> new Money(new BigDecimal(amount), EUR));
    }

    @Test
    void shouldNormalizeScaleWithoutRounding() {
        assertEquals(new BigDecimal("0.00"), new Money(BigDecimal.ZERO, EUR).amount());
        assertEquals(new Money(new BigDecimal("10.50"), EUR), new Money(new BigDecimal("10.5"), EUR));
    }
}
