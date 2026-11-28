package org.skysongdev.skysongwardrobe.api;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

/**
 * Base skins: the skin a player's character wears under its outfit instead of the player's own
 * skin, the same ones {@code /sw skin} manages. With SkysongStats a character is one of the
 * player's profiles, named exactly as SkysongStats names it; without SkysongStats every player
 * has one character, {@link #PERSONAL}. A character with no base skin wears the player's own
 * skin. A change to the character the player is playing renders them at once; any other renders
 * when they switch to it. Reading an offline player's base skins reads them from storage first.
 * Main thread only.
 *
 * @since 1.1.0
 */
@ApiStatus.NonExtendable
public interface ProfileSkins {
    /** The profile name of a player's only character when SkysongStats isn't installed. */
    String PERSONAL = "";

    /** The profile name of the character an online player is playing now, empty while they are offline. */
    @NotNull Optional<String> activeProfile(@NotNull UUID player);

    /** The base skin of a player's profile, empty when it wears the player's own skin. */
    @NotNull Optional<ProfileSkin> get(@NotNull UUID player, @NotNull String profile);

    /**
     * Makes {@code png} the base skin of a player's profile, replacing the one it had.
     *
     * @param png  a 64x64 (or old 64x32) PNG skin
     * @param slim whether the skin has three-pixel arms
     * @return {@link SkinChangeResult#CHANGED}, or {@link SkinChangeResult#NOT_A_SKIN} when {@code png}
     *         isn't a skin, and nothing changed
     */
    @NotNull SkinChangeResult set(@NotNull UUID player, @NotNull String profile, byte @NotNull [] png, boolean slim);

    /**
     * Takes a player's profile back to their own skin.
     *
     * @return {@link SkinChangeResult#CHANGED}, or {@link SkinChangeResult#NOTHING_TO_CLEAR} when it had no base skin
     */
    @NotNull SkinChangeResult clear(@NotNull UUID player, @NotNull String profile);
}
