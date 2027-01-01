package com.gamevault.api;

import com.gamevault.api.openapi.GamesApiController;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.beans.PropertyEditorSupport;
import java.util.Optional;
import java.util.UUID;

@RestControllerAdvice(assignableTypes = GamesApiController.class)
public class GamesUuidBinding {

    @InitBinder({"id", "platformId"})
    public void bindUuid(WebDataBinder binder) {
        // The generated controller accepts UUID for id and Optional<UUID> for platformId.
        boolean optional = "platformId".equals(binder.getObjectName());
        binder.registerCustomEditor(optional ? Optional.class : UUID.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                UUID parsed = CanonicalUuid.parse(text);
                setValue(optional ? Optional.of(parsed) : parsed);
            }
        });
    }
}
