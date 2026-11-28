package org.skysongdev.skysongwardrobe.api;

import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * A character's base skin.
 *
 * @param png   the 64x64 skin as PNG bytes
 * @param slim  whether it has three-pixel arms, as chosen when it was set
 * @param setAt when it was set
 * @since 1.1.0
 */
public record ProfileSkin(byte @NotNull [] png, boolean slim, @NotNull Instant setAt) {
    public ProfileSkin {
        png = Objects.requireNonNull(png, "png").clone();
        Objects.requireNonNull(setAt, "setAt");
    }

    @Override
    public byte @NotNull [] png() {
        return png.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProfileSkin skin && Arrays.equals(png, skin.png) && slim == skin.slim
                && setAt.equals(skin.setAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(png), slim, setAt);
    }

    @Override
    public String toString() {
        return "ProfileSkin[" + png.length + " bytes, " + (slim ? "slim" : "classic") + ", set " + setAt + "]";
    }
}
