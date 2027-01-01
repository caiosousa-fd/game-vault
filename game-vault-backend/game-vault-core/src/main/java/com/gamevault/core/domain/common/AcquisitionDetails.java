package com.gamevault.core.domain.common;

import lombok.Builder;
import lombok.NonNull;

import java.time.LocalDate;

@Builder(toBuilder = true)
public record AcquisitionDetails(
        @NonNull AcquisitionType type,
        LocalDate acquiredAt,
        Money price
) {
    public AcquisitionDetails {
        if (!isValidAcquisitionDate(acquiredAt)) {
            throw new IllegalArgumentException("Acquisition date cannot be in the future");
        }
        if (type.requiresPrice() && price == null) {
            throw new IllegalArgumentException("Purchased items require a price");
        }
        if (!type.requiresPrice() && price != null) {
            throw new IllegalArgumentException("Only purchased items can have a price");
        }
    }

    public static boolean isValidAcquisitionDate(LocalDate date) {
        return date == null || !date.isAfter(LocalDate.now());
    }

    public static AcquisitionDetails purchased(LocalDate acquiredAt, Money price) {
        return new AcquisitionDetails(AcquisitionType.PURCHASED, acquiredAt, price);
    }

    public static AcquisitionDetails gifted(LocalDate acquiredAt) {
        return new AcquisitionDetails(AcquisitionType.GIFTED, acquiredAt, null);
    }

    public static AcquisitionDetails traded(LocalDate acquiredAt) {
        return new AcquisitionDetails(AcquisitionType.TRADED, acquiredAt, null);
    }

    public static AcquisitionDetails unknown() {
        return new AcquisitionDetails(AcquisitionType.UNKNOWN, null, null);
    }
}
