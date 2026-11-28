package org.skysongdev.skysongwardrobe.baseskin;

import org.skysongdev.skysongwardrobe.render.ArmModel;
import org.skysongdev.skysongwardrobe.render.LegacySkin;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * The skin a character wears under their outfit instead of the player's own skin.
 *
 * @param png      the 64x64 skin as PNG bytes, as it was checked when it was set
 * @param armModel the arm model chosen when it was set, used for every render on it
 * @param setAt    when it was set
 */
public record ProfileBaseSkin(byte[] png, ArmModel armModel, Instant setAt) {
    public ProfileBaseSkin {
        Objects.requireNonNull(png, "png");
        Objects.requireNonNull(armModel, "armModel");
        Objects.requireNonNull(setAt, "setAt");
        png = png.clone();
    }

    @Override
    public byte[] png() {
        return png.clone();
    }

    /** The skin as a 64x64 image, empty when the bytes aren't a 64x64 or 64x32 PNG. */
    public Optional<BufferedImage> image() {
        try {
            return Optional.ofNullable(ImageIO.read(new ByteArrayInputStream(png))).flatMap(LegacySkin::toModern);
        } catch (IOException broken) {
            return Optional.empty();
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProfileBaseSkin skin && Arrays.equals(png, skin.png)
                && armModel == skin.armModel && setAt.equals(skin.setAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(png), armModel, setAt);
    }

    @Override
    public String toString() {
        return "ProfileBaseSkin[" + png.length + " bytes, " + armModel + ", set " + setAt + "]";
    }
}
