package org.skysongdev.skysongwardrobe.mannequin;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Zombie;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.skysongdev.skysongwardrobe.config.MannequinPoses.Pose;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreboardPoseBodiesTest {
    private static final Pose RELAXED = new Pose("relaxed", "Relaxed");
    private static final Pose CHEER = new Pose("cheer", "Arms raised");
    private Scoreboard scoreboard;
    private Entity entity;
    private ScoreboardPoseBodies bodies;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        WorldMock world = server.addSimpleWorld("world");
        // MockBukkit can't spawn mannequins; any entity joins a team the same way.
        entity = world.spawn(world.getSpawnLocation(), Zombie.class);
        scoreboard = server.getScoreboardManager().getMainScoreboard();
        bodies = new ScoreboardPoseBodies(server);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aPoseIsTheEntitysTeam() {
        bodies.setPose(entity.getUniqueId(), Optional.of(RELAXED));

        assertEquals("sw_pose_relaxed", scoreboard.getEntityTeam(entity).getName());
        assertEquals(Optional.of("relaxed"), bodies.pose(entity.getUniqueId()));
    }

    @Test
    void changingPoseLeavesTheOldTeam() {
        bodies.setPose(entity.getUniqueId(), Optional.of(RELAXED));
        bodies.setPose(entity.getUniqueId(), Optional.of(CHEER));

        assertEquals(Optional.of("cheer"), bodies.pose(entity.getUniqueId()));
        assertFalse(scoreboard.getTeam("sw_pose_relaxed").hasEntity(entity));
    }

    @Test
    void standingStillIsNoTeamAtAll() {
        bodies.setPose(entity.getUniqueId(), Optional.of(RELAXED));
        bodies.setPose(entity.getUniqueId(), Optional.empty());

        assertNull(scoreboard.getEntityTeam(entity));
        assertTrue(bodies.pose(entity.getUniqueId()).isEmpty());
    }

    @Test
    void anotherPluginsTeamIsNotAPoseAndIsLeftAlone() {
        scoreboard.registerNewTeam("guards").addEntity(entity);

        assertTrue(bodies.pose(entity.getUniqueId()).isEmpty());
        bodies.setPose(entity.getUniqueId(), Optional.empty());

        assertEquals("guards", scoreboard.getEntityTeam(entity).getName());
    }

    @Test
    void anUnloadedMannequinHasNoPoseAndIgnoresChanges() {
        UUID unloaded = UUID.randomUUID();

        bodies.setPose(unloaded, Optional.of(RELAXED));

        assertTrue(bodies.pose(unloaded).isEmpty());
        assertNull(scoreboard.getTeam("sw_pose_relaxed"));
    }
}
