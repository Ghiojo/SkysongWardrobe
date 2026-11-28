package org.skysongdev.skysongwardrobe.baseskin;

import org.junit.jupiter.api.Test;
import org.skysongdev.skysongwardrobe.render.ArmModel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void decodesSkinImagesAndTurnsLegacyOnesModern() throws IOException {
        assertEquals(64, new ProfileBaseSkin(png(64, 64), ArmModel.CLASSIC, SET).image().orElseThrow().getHeight());
        assertEquals(64, new ProfileBaseSkin(png(64, 32), ArmModel.CLASSIC, SET).image().orElseThrow().getHeight());
    }

    @Test
    void bytesThatArentASkinHaveNoImage() throws IOException {
        assertTrue(new ProfileBaseSkin(new byte[]{1, 2, 3}, ArmModel.CLASSIC, SET).image().isEmpty());
        assertTrue(new ProfileBaseSkin(png(32, 32), ArmModel.CLASSIC, SET).image().isEmpty());
    }

    private static byte[] png(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }
}
