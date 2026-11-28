package org.skysongdev.skysongwardrobe.api;

import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Objects;

/**
 * A base skin as Mojang hosts it, signed through MineSkin: what a player head (a
 * {@code PlayerProfile}'s {@code textures} property) needs to show it.
 *
 * @param value      the Base64 {@code textures} property value
 * @param signature  Mojang's signature of {@code value}
 * @param textureUrl where Mojang hosts the skin image, for libraries that take a URL
 * @param slim       whether it has three-pixel arms
 * @since 1.2.0
 */
public record SignedSkin(@NotNull String value, @NotNull String signature, @NotNull URI textureUrl, boolean slim) {
    public SignedSkin {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(signature, "signature");
        Objects.requireNonNull(textureUrl, "textureUrl");
    }
}
