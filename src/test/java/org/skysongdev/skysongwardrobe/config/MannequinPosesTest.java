package org.skysongdev.skysongwardrobe.config;

import org.junit.jupiter.api.Test;
import org.skysongdev.skysongwardrobe.config.MannequinPoses.Pose;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MannequinPosesTest {
    private static final Pose RELAXED = new Pose("relaxed", "Relaxed");
    private static final Pose WAVE = new Pose("wave_left", "Waving");
    private final MannequinPoses poses = new MannequinPoses("Standing still", List.of(RELAXED, WAVE));

    @Test
    void aPoseTeamIsNamedAfterItsId() {
        assertEquals("sw_pose_wave_left", WAVE.team());
    }

    @Test
    void anIdOnlyUsesLowercaseLettersDigitsAndUnderscores() {
        assertTrue(MannequinPoses.isValidId("arms_out2"));
        assertFalse(MannequinPoses.isValidId("Arms Out"));
        assertFalse(MannequinPoses.isValidId(""));
        assertThrows(IllegalArgumentException.class, () -> new Pose("arms-out", "Arms out"));
    }

    @Test
    void nextStepsFromStandingStillThroughEveryPoseAndBack() {
        assertEquals(Optional.of(RELAXED), poses.next(Optional.empty()));
        assertEquals(Optional.of(WAVE), poses.next(Optional.of("relaxed")));
        assertEquals(Optional.empty(), poses.next(Optional.of("wave_left")));
    }

    @Test
    void previousStepsTheOtherWay() {
        assertEquals(Optional.of(WAVE), poses.previous(Optional.empty()));
        assertEquals(Optional.of(RELAXED), poses.previous(Optional.of("wave_left")));
        assertEquals(Optional.empty(), poses.previous(Optional.of("relaxed")));
    }

    @Test
    void aPoseTheConfigNoLongerListsCountsAsStandingStill() {
        assertEquals("Standing still", poses.nameOf(Optional.of("gone")));
        assertEquals(Optional.of(RELAXED), poses.next(Optional.of("gone")));
        assertEquals("Waving", poses.nameOf(Optional.of("wave_left")));
        assertEquals("Standing still", poses.nameOf(Optional.empty()));
    }

    @Test
    void withNoPosesThereIsNothingToStepTo() {
        assertTrue(MannequinPoses.none().isEmpty());
        assertEquals(Optional.empty(), MannequinPoses.none().next(Optional.empty()));
        assertEquals(Optional.empty(), MannequinPoses.none().previous(Optional.empty()));
    }
}
