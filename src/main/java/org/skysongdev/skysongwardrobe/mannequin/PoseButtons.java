package org.skysongdev.skysongwardrobe.mannequin;

import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongwardrobe.config.MannequinPoses;
import org.skysongdev.skysongwardrobe.config.Messages;
import org.skysongdev.skysongwardrobe.wardrobe.MenuAddon;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The pose buttons of one mannequin's menu, under its equipment slots: the current pose's name
 * with an arrow on each side that steps to the previous or next pose at once. Hidden while
 * config.yml lists no poses.
 */
public final class PoseButtons implements MenuAddon {
    /**
     * The menu positions, side by side in the bottom row. The left arrow sits one column outside
     * the two kept for mannequins, so a wardrobe.yml slot placed there shows instead of it.
     */
    public static final int PREVIOUS = 51;
    public static final int NAME = 52;
    public static final int NEXT = 53;

    private final UUID mannequin;
    private final Supplier<MannequinPoses> poses;
    private final PoseBodies bodies;
    private final Supplier<Messages> messages;

    /** @param poses and {@code messages} are looked up on every use, so a reload shows at once */
    public PoseButtons(UUID mannequin, Supplier<MannequinPoses> poses, PoseBodies bodies, Supplier<Messages> messages) {
        this.mannequin = mannequin;
        this.poses = poses;
        this.bodies = bodies;
        this.messages = messages;
    }

    @Override
    public Optional<ItemStack> itemAt(int position) {
        if (poses.get().isEmpty()) {
            return Optional.empty();
        }
        return switch (position) {
            case NAME -> Optional.of(button(Material.ARMOR_STAND, position, "mannequin.pose.current",
                    Map.of("pose", poses.get().nameOf(bodies.pose(mannequin)))));
            case PREVIOUS -> Optional.of(button(Material.PAPER, position, "mannequin.pose.previous", Map.of()));
            case NEXT -> Optional.of(button(Material.PAPER, position, "mannequin.pose.next", Map.of()));
            default -> Optional.empty();
        };
    }

    /** The resource pack model of the button at a menu position; empty for a plain item. */
    static Optional<NamespacedKey> modelAt(int position) {
        return switch (position) {
            case PREVIOUS -> Optional.of(new NamespacedKey("skysong", "gui/left_arrow"));
            case NEXT -> Optional.of(new NamespacedKey("skysong", "gui/right_arrow"));
            default -> Optional.empty();
        };
    }

    @Override
    public boolean click(int position) {
        if (poses.get().isEmpty() || (position != NAME && position != PREVIOUS && position != NEXT)) {
            return false;
        }
        Optional<String> current = bodies.pose(mannequin);
        if (position == PREVIOUS) {
            bodies.setPose(mannequin, poses.get().previous(current));
        } else if (position == NEXT) {
            bodies.setPose(mannequin, poses.get().next(current));
        }
        return true;
    }

    private ItemStack button(Material material, int position, String nameKey, Map<String, String> placeholders) {
        ItemStack button = new ItemStack(material);
        button.editMeta(meta -> {
            meta.displayName(messages.get().get(nameKey, placeholders).decoration(TextDecoration.ITALIC, false));
            modelAt(position).ifPresent(meta::setItemModel);
        });
        return button;
    }
}
