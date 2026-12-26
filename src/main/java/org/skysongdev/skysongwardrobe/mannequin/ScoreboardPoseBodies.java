package org.skysongdev.skysongwardrobe.mannequin;

import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.skysongdev.skysongwardrobe.config.MannequinPoses;

import java.util.Optional;
import java.util.UUID;

/**
 * Keeps a mannequin's pose as its team on the main scoreboard, one team per pose. A resource
 * pack can only tell entities apart by what every client is sent, and the team is; the server
 * saves it too, so the pose needs no storage of its own.
 */
public final class ScoreboardPoseBodies implements PoseBodies {
    private final Server server;

    public ScoreboardPoseBodies(Server server) {
        this.server = server;
    }

    @Override
    public Optional<String> pose(UUID id) {
        return poseTeam(id).map(team -> team.getName().substring(MannequinPoses.TEAM_PREFIX.length()));
    }

    @Override
    public void setPose(UUID id, Optional<MannequinPoses.Pose> pose) {
        Entity entity = server.getEntity(id);
        if (entity == null) {
            return;
        }
        poseTeam(id).ifPresent(team -> team.removeEntity(entity));
        pose.ifPresent(wanted -> {
            Scoreboard scoreboard = server.getScoreboardManager().getMainScoreboard();
            Team team = scoreboard.getTeam(wanted.team());
            (team == null ? scoreboard.registerNewTeam(wanted.team()) : team).addEntity(entity);
        });
    }

    /** The pose team the entity is in; a team of anything else's making is left alone. */
    private Optional<Team> poseTeam(UUID id) {
        Entity entity = server.getEntity(id);
        if (entity == null) {
            return Optional.empty();
        }
        Team team = server.getScoreboardManager().getMainScoreboard().getEntityTeam(entity);
        return team != null && team.getName().startsWith(MannequinPoses.TEAM_PREFIX) ? Optional.of(team) : Optional.empty();
    }
}
