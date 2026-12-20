package com.gamevault.core.domain.game;

import com.gamevault.core.domain.common.ItemCondition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameCopyTest {
    @Test
    void shouldRequirePhysicalCondition() {
        assertThrows(NullPointerException.class, () -> new PhysicalGameCopy(null, false, false));
        assertEquals(GameFormat.PHYSICAL, new PhysicalGameCopy(ItemCondition.GOOD, true, false).format());
    }

    @Test
    void shouldCompareDigitalCopiesByValue() {
        assertEquals(new DigitalGameCopy(), new DigitalGameCopy());
        assertEquals(GameFormat.DIGITAL, new DigitalGameCopy().format());
    }
}
