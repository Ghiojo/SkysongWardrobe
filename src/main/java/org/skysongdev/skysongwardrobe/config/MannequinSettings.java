package org.skysongdev.skysongwardrobe.config;

import java.util.List;
import java.util.Objects;

/**
 * The mannequin part of config.yml, already checked. Built by {@link SettingsParser}.
 *
 * @param permissions holding any one of these lets a player place mannequins, and use and break
 *                    their own; the {@code .other} variant reaches everyone's
 * @param perPlayer   the most mannequins one player may have placed, 0 for no limit
 * @param perChunk    the most mannequins one chunk may hold, 0 for no limit
 * @param poses       the poses the mannequin menu offers
 */
public record MannequinSettings(List<String> permissions, int perPlayer, int perChunk, MannequinPoses poses) {
    public MannequinSettings {
        permissions = List.copyOf(permissions);
        Objects.requireNonNull(poses, "poses");
    }

    /** Whether {@code placed} more mannequins would still be within a limit; 0 means none. */
    public static boolean withinLimit(int limit, int placed) {
        return limit == 0 || placed < limit;
    }
}
