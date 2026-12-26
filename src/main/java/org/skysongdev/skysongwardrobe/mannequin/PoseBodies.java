package org.skysongdev.skysongwardrobe.mannequin;

import org.skysongdev.skysongwardrobe.config.MannequinPoses;

import java.util.Optional;
import java.util.UUID;

/**
 * The pose each mannequin entity stands in. Kept apart so the pose buttons can be tested without
 * real mannequins. Main thread only.
 */
public interface PoseBodies {
    /** The id of the mannequin's pose; empty when it stands still or isn't loaded. */
    Optional<String> pose(UUID id);

    /** Puts the mannequin in {@code pose}, or back to standing still when empty. */
    void setPose(UUID id, Optional<MannequinPoses.Pose> pose);
}
