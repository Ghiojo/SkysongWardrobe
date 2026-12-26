package org.skysongdev.skysongwardrobe.mannequin;

import org.skysongdev.skysongwardrobe.config.MannequinPoses;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Remembers poses in memory, as if every mannequin were loaded. */
public final class FakePoseBodies implements PoseBodies {
    private final Map<UUID, String> poses = new HashMap<>();

    @Override
    public Optional<String> pose(UUID id) {
        return Optional.ofNullable(poses.get(id));
    }

    @Override
    public void setPose(UUID id, Optional<MannequinPoses.Pose> pose) {
        pose.ifPresentOrElse(wanted -> poses.put(id, wanted.id()), () -> poses.remove(id));
    }
}
