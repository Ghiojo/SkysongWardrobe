package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.Test;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ProfileBaseSkinTest {
    private static final Instant SET = Instant.parse("2026-11-28T18:00:00Z");

    @Test
    void equalWhenTheBytesAreEqual() {
        ProfileBaseSkin one = new ProfileBaseSkin(new byte[]{1, 2, 3}, ArmModel.SLIM, SET);

        assertEquals(one, new ProfileBaseSkin(new byte[]{1, 2, 3}, ArmModel.SLIM, SET));
        assertEquals(one.hashCode(), new ProfileBaseSkin(new byte[]{1, 2, 3}, ArmModel.SLIM, SET).hashCode());
        assertNotEquals(one, new ProfileBaseSkin(new byte[]{1, 2, 4}, ArmModel.SLIM, SET));
        assertNotEquals(one, new ProfileBaseSkin(new byte[]{1, 2, 3}, ArmModel.CLASSIC, SET));
    }

    @Test
    void theBytesCantBeChangedFromOutside() {
        byte[] bytes = {1, 2, 3};
        ProfileBaseSkin skin = new ProfileBaseSkin(bytes, ArmModel.CLASSIC, SET);
        bytes[0] = 9;
        skin.png()[1] = 9;

        assertArrayEquals(new byte[]{1, 2, 3}, skin.png());
    }
}
