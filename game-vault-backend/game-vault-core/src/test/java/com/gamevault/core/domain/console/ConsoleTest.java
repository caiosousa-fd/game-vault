package com.gamevault.core.domain.console;

import com.gamevault.core.domain.common.AcquisitionDetails;
import com.gamevault.core.domain.common.ItemCondition;
import com.gamevault.core.domain.common.ItemRegion;
import com.gamevault.core.domain.platform.Platform;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConsoleTest {
    private final Platform platform = new Platform(UUID.randomUUID(), "PlayStation 3");
    private final Console console = new Console(
            UUID.randomUUID(),
            platform.id(),
            "Slim",
            new ConsoleMetadata(ItemRegion.PAL, null, null, null),
            ItemCondition.GOOD,
            AcquisitionDetails.unknown()
    );

    @Test
    void shouldDistinguishUnitsOfSameModelOnSamePlatform() {
        Console other = console.toBuilder().id(UUID.randomUUID()).build();
        assertEquals(platform.id(), other.platformId());
        assertNotEquals(console, other);
    }

    @Test
    void shouldRejectBlankModel() {
        assertThrows(IllegalArgumentException.class, () -> console.toBuilder().model(" ").build());
    }

    @Test
    void shouldRequirePlatformAndCondition() {
        assertThrows(NullPointerException.class, () -> console.toBuilder().platformId(null).build());
        assertThrows(NullPointerException.class, () -> console.toBuilder().condition(null).build());
    }
}
