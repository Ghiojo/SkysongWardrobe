package org.skysongdev.skysongwardrobe.baseskin;

import org.skysongdev.skysongwardrobe.render.ArmModel;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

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
