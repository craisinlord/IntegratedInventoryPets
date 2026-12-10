package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

public class EasterBunnyPetItem extends SkillPetItem {
    public static final String SPAWNER_TAG = IntegratedInventoryPets.MODID + ".from_spawner";
    private static final String LAY = "easter_bunny_lay";
    private static final int LAY_COOLDOWN = 12000;
    private static final float HUNT_CHANCE = 0.05F;
    private static final TagKey<Item> BLACKLIST = TagKey.create(Registries.ITEM,
        ModAssets.id(OptionalMods.ANTARCHY, "easter_bunny_spawn_egg_blacklist"));
    private static final int[] COLORS = {0xF7A1C4, 0xA1D8F7, 0xF7E9A1, 0xB5F7A1, 0xD3A1F7};

    public EasterBunnyPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/easter_bunny", foodSource, 1);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAntarchy();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.antarchy_only";
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, LAY)) {
            return false;
        }
        List<Item> eggs = BuiltInRegistries.ITEM.stream().filter(item -> item instanceof SpawnEggItem egg && allowed(egg)).toList();
        if (eggs.isEmpty()) {
            return false;
        }
        ItemStack egg = new ItemStack(eggs.get(player.getRandom().nextInt(eggs.size())));
        if (!player.getInventory().add(egg)) {
            player.drop(egg, false);
        }
        celebrate(level, player);
        cooldown(player, LAY, LAY_COOLDOWN);
        return true;
    }

    private static boolean allowed(SpawnEggItem egg) {
        EntityType<?> type = egg.getType(new ItemStack(egg));
        return !new ItemStack(egg).is(BLACKLIST) && !type.is(Tags.EntityTypes.BOSSES);
    }

    public static void markSpawner(Entity entity, MobSpawnType spawnType) {
        if (spawnType == MobSpawnType.SPAWNER || spawnType == MobSpawnType.TRIAL_SPAWNER) {
            entity.addTag(SPAWNER_TAG);
        }
    }

    public static ItemEntity hunt(ServerLevel level, LivingEntity victim) {
        if (victim instanceof Player || PetRules.isBoss(victim) || victim.getTags().contains(SPAWNER_TAG)
            || victim.getRandom().nextFloat() >= HUNT_CHANCE) {
            return null;
        }
        SpawnEggItem egg = SpawnEggItem.byId(victim.getType());
        if (egg == null || !allowed(egg)) {
            return null;
        }
        celebrate(level, victim);
        return new ItemEntity(level, victim.getX(), victim.getY(0.5), victim.getZ(), new ItemStack(egg));
    }

    private static void celebrate(ServerLevel level, Entity at) {
        RandomSource random = level.getRandom();
        for (int color : COLORS) {
            Vector3f rgb = new Vector3f(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
            level.sendParticles(new DustParticleOptions(rgb, 1.2F), at.getX(), at.getY(0.6), at.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
        }
        level.playSound(null, at.getX(), at.getY(), at.getZ(), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 1.0F,
            0.95F + random.nextFloat() * 0.1F);
    }
}
