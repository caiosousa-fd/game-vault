package com.gamevault.api;

import com.gamevault.api.openapi.model.AcquisitionDetails;
import com.gamevault.api.openapi.model.AcquisitionType;
import com.gamevault.api.openapi.model.GameFormat;
import com.gamevault.api.openapi.model.GameUpsertRequest;
import com.gamevault.api.openapi.model.Money;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDate;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.Map;

/** Checks conditional constraints that the generated bean annotations do not express. */
final class GameRequestValidator {
    private static final int MAX_SCALE = 2;

    private GameRequestValidator() {
    }

    static void validate(GameUpsertRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        boolean physical = request.getFormat() == GameFormat.PHYSICAL;
        if (physical != (request.getCondition() != null)) {
            errors.put("condition", "Condition is required only for physical copies.");
        }
        checkFlag(errors, physical, "hasBox", request.getHasBox());
        checkFlag(errors, physical, "hasManual", request.getHasManual());
        if (request.getCoverUrl() != null && !isAbsoluteUri(request.getCoverUrl())) {
            errors.put("coverUrl", "An absolute URI is required.");
        }
        AcquisitionDetails acquisition = request.getAcquisition();
        if (acquisition.getAcquiredAt() != null && acquisition.getAcquiredAt().isAfter(LocalDate.now())) {
            errors.put("acquisition.acquiredAt", "Acquisition date cannot be in the future.");
        }
        Money price = acquisition.getPrice();
        if ((acquisition.getType() == AcquisitionType.PURCHASED) != (price != null)) {
            errors.put("acquisition.price", "Price is required only for purchases.");
        }
        if (price != null) {
            if (price.getAmount().scale() > MAX_SCALE) {
                errors.put("acquisition.price.amount", "At most two decimal places are allowed.");
            }
            try {
                Currency.getInstance(price.getCurrency());
            } catch (IllegalArgumentException _) {
                errors.put("acquisition.price.currency", "Unknown currency code.");
            }
        }
        if (!errors.isEmpty()) {
            ResponseStatusException problem = new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "One or more fields are invalid.");
            problem.getBody().setProperty("errors", errors);
            throw problem;
        }
    }

    private static boolean isAbsoluteUri(String value) {
        try {
            return URI.create(value).isAbsolute();
        } catch (IllegalArgumentException _) {
            return false;
        }
    }

    private static void checkFlag(Map<String, String> errors, boolean physical, String field, Boolean value) {
        if (physical && value == null) {
            errors.put(field, "Required for physical copies.");
        } else if (!physical && Boolean.TRUE.equals(value)) {
            errors.put(field, "Must be false for digital copies.");
        }
    }
}
