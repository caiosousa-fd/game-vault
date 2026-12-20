package com.gamevault.core.domain.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AcquisitionDetailsTest {
    private static final Money PRICE = new Money(BigDecimal.TEN, Currency.getInstance("EUR"));
    private static final LocalDate DATE = LocalDate.of(2024, 1, 15);

    @Test
    void shouldRequireType() {
        assertThrows(NullPointerException.class, () -> new AcquisitionDetails(null, DATE, null));
    }

    @Test
    void shouldRequirePriceForPurchase() {
        assertThrows(IllegalArgumentException.class, () -> AcquisitionDetails.purchased(DATE, null));
    }

    @ParameterizedTest
    @EnumSource(value = AcquisitionType.class, mode = EnumSource.Mode.EXCLUDE, names = "PURCHASED")
    void shouldRejectPriceForOtherTypes(AcquisitionType type) {
        assertThrows(IllegalArgumentException.class, () -> new AcquisitionDetails(type, DATE, PRICE));
    }

    @Test
    void shouldRejectFutureDates() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        assertThrows(IllegalArgumentException.class, () -> AcquisitionDetails.gifted(tomorrow));
    }

    @Test
    void shouldAllowPurchaseWithoutDateAndPreservePriceOnUpdate() {
        AcquisitionDetails purchase = AcquisitionDetails.purchased(null, PRICE);
        assertEquals(new AcquisitionDetails(AcquisitionType.PURCHASED, null, PRICE), purchase);
        assertEquals(
                new AcquisitionDetails(AcquisitionType.PURCHASED, DATE, PRICE),
                purchase.toBuilder().acquiredAt(DATE).build()
        );
    }

    @Test
    void shouldCreateAcquisitionsWithoutPrice() {
        assertEquals(new AcquisitionDetails(AcquisitionType.GIFTED, DATE, null), AcquisitionDetails.gifted(DATE));
        assertEquals(new AcquisitionDetails(AcquisitionType.TRADED, DATE, null), AcquisitionDetails.traded(DATE));
        assertEquals(new AcquisitionDetails(AcquisitionType.UNKNOWN, null, null), AcquisitionDetails.unknown());
    }
}
