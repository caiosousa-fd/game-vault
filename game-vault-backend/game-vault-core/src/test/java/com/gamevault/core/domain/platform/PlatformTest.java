package com.gamevault.core.domain.platform;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;

class PlatformTest {
    @Test
    void shouldRequireIdAndNonBlankName() {
        UUID id = UUID.randomUUID();
        assertThrows(NullPointerException.class, () -> new Platform(null, "PlayStation 3"));
        assertThrows(NullPointerException.class, () -> new Platform(id, null));
        assertThrows(IllegalArgumentException.class, () -> new Platform(id, "  "));
    }
}
