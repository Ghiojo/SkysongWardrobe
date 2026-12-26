package org.skysongdev.skysongwardrobe.mannequin;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongwardrobe.SkysongWardrobe;
import org.skysongdev.skysongwardrobe.config.MannequinPoses;
import org.skysongdev.skysongwardrobe.config.MannequinPoses.Pose;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PoseButtonsTest {
    private final UUID mannequin = UUID.randomUUID();
    private final FakePoseBodies bodies = new FakePoseBodies();
    private MannequinPoses poses = new MannequinPoses("Standing still",
            List.of(new Pose("relaxed", "Relaxed"), new Pose("arms_out", "Arms out")));
    private PoseButtons buttons;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        SkysongWardrobe plugin = MockBukkit.load(SkysongWardrobe.class);
        buttons = new PoseButtons(mannequin, () -> poses, bodies, plugin.configuration()::messages);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private String name(int position) {
        return PlainTextComponentSerializer.plainText().serialize(buttons.itemAt(position).orElseThrow().displayName());
    }

    @Test
    void showsTheCurrentPoseBetweenTheSkysongArrows() {
        assertTrue(name(PoseButtons.NAME).contains("Pose: Standing still"), name(PoseButtons.NAME));
        assertEquals(Material.ARMOR_STAND, buttons.itemAt(PoseButtons.NAME).orElseThrow().getType());
        assertEquals(Material.PAPER, buttons.itemAt(PoseButtons.PREVIOUS).orElseThrow().getType());
        assertEquals(Material.PAPER, buttons.itemAt(PoseButtons.NEXT).orElseThrow().getType());
        // MockBukkit drops an item's model when it copies the meta, so the model is checked on its own.
        assertEquals(Optional.of(new NamespacedKey("skysong", "gui/left_arrow")), PoseButtons.modelAt(PoseButtons.PREVIOUS));
        assertEquals(Optional.of(new NamespacedKey("skysong", "gui/right_arrow")), PoseButtons.modelAt(PoseButtons.NEXT));
        assertTrue(PoseButtons.modelAt(PoseButtons.NAME).isEmpty());
        assertTrue(buttons.itemAt(0).isEmpty());
    }

    @Test
    void theArrowsStepThroughThePosesAndTheNameFollows() {
        assertTrue(buttons.click(PoseButtons.NEXT));
        assertEquals(Optional.of("relaxed"), bodies.pose(mannequin));
        assertTrue(name(PoseButtons.NAME).contains("Pose: Relaxed"));

        buttons.click(PoseButtons.NEXT);
        assertEquals(Optional.of("arms_out"), bodies.pose(mannequin));

        buttons.click(PoseButtons.NEXT);
        assertEquals(Optional.empty(), bodies.pose(mannequin));

        buttons.click(PoseButtons.PREVIOUS);
        assertEquals(Optional.of("arms_out"), bodies.pose(mannequin));
    }

    @Test
    void clickingTheNameChangesNothingButIsHandled() {
        assertTrue(buttons.click(PoseButtons.NAME));

        assertEquals(Optional.empty(), bodies.pose(mannequin));
        assertFalse(buttons.click(0));
    }

    @Test
    void withNoPosesTheButtonsAreHidden() {
        poses = MannequinPoses.none();

        assertTrue(buttons.itemAt(PoseButtons.NAME).isEmpty());
        assertTrue(buttons.itemAt(PoseButtons.NEXT).isEmpty());
        assertFalse(buttons.click(PoseButtons.NEXT));
    }
}
