package org.skysongdev.skysongwardrobe.citizens;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.MobType;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongwardrobe.npc.NpcSkins;
import org.skysongdev.skysongwardrobe.render.PlayerSkins;
import org.skysongdev.skysongwardrobe.render.SignedTexture;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.StreamSupport;

/**
 * NPC skins through Citizens' {@link SkinTrait}. A spawned NPC's skin is read off its player
 * profile, which also holds skins Citizens fetched by name; a despawned one's off the trait.
 * Armour is read off Citizens' {@link Equipment} trait, which follows the spawned body.
 */
final class CitizensNpcSkins implements NpcSkins {
    /** Citizens caches skins by this name, so each texture gets its own. */
    private static final String SKIN_NAME_PREFIX = "skysongwardrobe-";
    private static final List<Equipment.EquipmentSlot> ARMOR = List.of(Equipment.EquipmentSlot.HELMET,
            Equipment.EquipmentSlot.CHESTPLATE, Equipment.EquipmentSlot.LEGGINGS, Equipment.EquipmentSlot.BOOTS);

    private final Supplier<NPCRegistry> registry;

    CitizensNpcSkins(Supplier<NPCRegistry> registry) {
        this.registry = registry;
    }

    @Override
    public boolean isDressable(UUID id) {
        return npc(id).map(npc -> npc.getOrAddTrait(MobType.class).getType() == EntityType.PLAYER).orElse(false);
    }

    @Override
    public Optional<SignedTexture> current(UUID id) {
        return npc(id).flatMap(npc -> npc.isSpawned() && npc.getEntity() instanceof Player body
                ? PlayerSkins.current(body).or(() -> fromTrait(npc))
                : fromTrait(npc));
    }

    @Override
    public void apply(UUID id, SignedTexture texture) {
        npc(id).ifPresent(npc -> npc.getOrAddTrait(SkinTrait.class)
                .setSkinPersistent(skinName(texture), texture.signature(), texture.value()));
    }

    @Override
    public Map<EquipmentSlot, ItemStack> armor(UUID id) {
        Map<EquipmentSlot, ItemStack> armor = new EnumMap<>(EquipmentSlot.class);
        Equipment equipment = npc(id).map(npc -> npc.getTraitNullable(Equipment.class)).orElse(null);
        if (equipment == null) {
            return armor;
        }
        for (Equipment.EquipmentSlot slot : ARMOR) {
            ItemStack item = equipment.get(slot);
            if (item != null && !item.isEmpty()) {
                armor.put(slot.toBukkit(), item.clone());
            }
        }
        return armor;
    }

    @Override
    public List<UUID> spawned() {
        return StreamSupport.stream(registry.get().spliterator(), false)
                .filter(NPC::isSpawned)
                .filter(npc -> npc.getOrAddTrait(MobType.class).getType() == EntityType.PLAYER)
                .map(NPC::getUniqueId)
                .toList();
    }

    static String skinName(SignedTexture texture) {
        return SKIN_NAME_PREFIX + Integer.toHexString(texture.value().hashCode());
    }

    private Optional<NPC> npc(UUID id) {
        return Optional.ofNullable(registry.get().getByUniqueId(id));
    }

    private static Optional<SignedTexture> fromTrait(NPC npc) {
        SkinTrait skin = npc.getTraitNullable(SkinTrait.class);
        if (skin == null || skin.getTexture() == null || skin.getSignature() == null) {
            return Optional.empty();
        }
        return Optional.of(new SignedTexture(skin.getTexture(), skin.getSignature()));
    }
}
