package org.skysongdev.skysongwardrobe.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * A character's base skin was set or cleared, by {@code /sw skin}, the API, or because its
 * SkysongStats profile was deleted. Fired on the main thread once the change is saved.
 *
 * @since 1.1.0
 */
public final class ProfileSkinChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final String profile;
    private final boolean cleared;

    /** Fired by SkysongWardrobe only. */
    @ApiStatus.Internal
    public ProfileSkinChangeEvent(@NotNull UUID player, @NotNull String profile, boolean cleared) {
        this.player = Objects.requireNonNull(player, "player");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.cleared = cleared;
    }

    /** The player whose character it is. */
    public @NotNull UUID getPlayer() {
        return player;
    }

    /** The character's profile name; {@code ""} for a player's only character without SkysongStats. */
    public @NotNull String getProfile() {
        return profile;
    }

    /** Whether the character went back to the player's own skin, rather than getting a new base skin. */
    public boolean isCleared() {
        return cleared;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
