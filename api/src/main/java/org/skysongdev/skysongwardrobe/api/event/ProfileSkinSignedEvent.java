package org.skysongdev.skysongwardrobe.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.skysongdev.skysongwardrobe.api.SignedSkin;

import java.util.Objects;
import java.util.UUID;

/**
 * A character's base skin was signed, so player heads can show it: refresh the heads you
 * already show. Fired on the main thread after the upload, or when an earlier upload of the
 * same image was found. A base skin is signed as soon as it is set.
 *
 * @since 1.2.0
 */
public final class ProfileSkinSignedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final String profile;
    private final SignedSkin skin;

    /** Fired by SkysongWardrobe only. */
    @ApiStatus.Internal
    public ProfileSkinSignedEvent(@NotNull UUID player, @NotNull String profile, @NotNull SignedSkin skin) {
        this.player = Objects.requireNonNull(player, "player");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.skin = Objects.requireNonNull(skin, "skin");
    }

    /** The player whose character it is. */
    public @NotNull UUID getPlayer() {
        return player;
    }

    /** The character's profile name; {@code ""} for a player's only character without SkysongStats. */
    public @NotNull String getProfile() {
        return profile;
    }

    /** The signed base skin. */
    public @NotNull SignedSkin getSkin() {
        return skin;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /** The handlers of this event, as every Bukkit event needs. */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
