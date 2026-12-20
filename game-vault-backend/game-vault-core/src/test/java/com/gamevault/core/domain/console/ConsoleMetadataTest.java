package com.gamevault.core.domain.console;

import com.gamevault.core.domain.common.ItemRegion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ConsoleMetadataTest {

    private static final ItemRegion VALID_REGION = ItemRegion.PAL;

    @Test
    void shouldThrowExceptionWhenRegionIsNull() {
        assertThrows(
                NullPointerException.class,
                () -> new ConsoleMetadata(null, null, null, null)
        );
    }

    @ParameterizedTest
    @MethodSource("invalidVariants")
    void shouldThrowExceptionForInvalidVariant(String variant, String reason) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ConsoleMetadata(VALID_REGION, variant, null, null),
                reason
        );
    }

    private static Stream<Arguments> invalidVariants() {
        return Stream.of(
                Arguments.of("   ", "Blank variant"),
                Arguments.of("", "Empty variant")
        );
    }
}
