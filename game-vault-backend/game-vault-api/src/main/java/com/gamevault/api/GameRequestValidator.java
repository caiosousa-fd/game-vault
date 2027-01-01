package com.gamevault.api;

import com.gamevault.api.openapi.model.GameFormat;
import com.gamevault.api.openapi.model.GameUpsertRequest;
import com.gamevault.core.domain.common.AcquisitionDetails;
import com.gamevault.core.domain.common.AcquisitionType;
import com.gamevault.core.domain.common.Money;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.Map;

/** Checks conditional constraints that the generated bean annotations do not express. */
final class GameRequestValidator {

    private GameRequestValidator() {
    }

    static void validate(GameUpsertRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request.getTitle().isBlank()) {
            errors.put("title", "Title must not be blank.");
        }
        if (request.getEdition() != null && request.getEdition().isBlank()) {
            errors.put("edition", "Edition must not be blank.");
        }
        boolean physical = request.getFormat() == GameFormat.PHYSICAL;
        if (physical != (request.getCondition() != null)) {
            errors.put("condition", "Condition is required only for physical copies.");
        }
        checkFlag(errors, physical, "hasBox", request.getHasBox());
        checkFlag(errors, physical, "hasManual", request.getHasManual());
        if (request.getCoverUrl() != null && !isAbsoluteUri(request.getCoverUrl())) {
            errors.put("coverUrl", "An absolute URI is required.");
        }
        var acquisition = request.getAcquisition();
        if (!AcquisitionDetails.isValidAcquisitionDate(acquisition.getAcquiredAt())) {
            errors.put("acquisition.acquiredAt", "Acquisition date cannot be in the future.");
        }
        var price = acquisition.getPrice();
        AcquisitionType type = AcquisitionType.valueOf(acquisition.getType().name());
        if (type.requiresPrice() != (price != null)) {
            errors.put("acquisition.price", "Price is required only for purchases.");
        }
        if (price != null) {
            if (price.getAmount().scale() > Money.SCALE) {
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
