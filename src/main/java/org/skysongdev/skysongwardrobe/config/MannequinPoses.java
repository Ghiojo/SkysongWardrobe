package org.skysongdev.skysongwardrobe.config;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The poses a mannequin can stand in, from config.yml, in menu order. A mannequin with no pose
 * stands still; that default sits before the first pose and after the last when stepping through.
 * How a pose looks is up to the resource pack, which picks its model by the pose's team.
 *
 * @param defaultName what the menu calls a mannequin with no pose
 */
public record MannequinPoses(String defaultName, List<Pose> poses) {
    /** Starts the scoreboard team of every pose; the resource pack matches on the whole name. */
    public static final String TEAM_PREFIX = "sw_pose_";
    static final String DEFAULT_NAME = "Standing still";
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

    /** One pose: the id its team is named after, and the name players see. */
    public record Pose(String id, String name) {
        public Pose {
            Objects.requireNonNull(name, "name");
            if (!isValidId(id)) {
                throw new IllegalArgumentException("Not a pose id: " + id);
            }
        }

        /** The scoreboard team a mannequin in this pose is in. */
        public String team() {
            return TEAM_PREFIX + id;
        }
    }

    public MannequinPoses {
        Objects.requireNonNull(defaultName, "defaultName");
        poses = List.copyOf(poses);
    }

    /** No poses beyond standing still, which hides the pose buttons. */
    public static MannequinPoses none() {
        return new MannequinPoses(DEFAULT_NAME, List.of());
    }

    /** Whether {@code id} can name a pose: lowercase letters, digits and underscores. */
    public static boolean isValidId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    /** Whether there is any pose to choose. */
    public boolean isEmpty() {
        return poses.isEmpty();
    }

    /** The name of the pose with this id; the default's for no pose or one config.yml no longer lists. */
    public String nameOf(Optional<String> id) {
        int index = indexOf(id);
        return index < 0 ? defaultName : poses.get(index).name();
    }

    /** The pose after {@code current}; empty for the default, which follows the last pose. */
    public Optional<Pose> next(Optional<String> current) {
        return at(indexOf(current) + 1);
    }

    /** The pose before {@code current}; empty for the default, which the last pose precedes. */
    public Optional<Pose> previous(Optional<String> current) {
        int index = indexOf(current);
        return at(index < 0 ? poses.size() - 1 : index - 1);
    }

    private Optional<Pose> at(int index) {
        return index >= 0 && index < poses.size() ? Optional.of(poses.get(index)) : Optional.empty();
    }

    private int indexOf(Optional<String> id) {
        for (int index = 0; index < poses.size(); index++) {
            if (id.isPresent() && poses.get(index).id().equals(id.get())) {
                return index;
            }
        }
        return -1;
    }
}
