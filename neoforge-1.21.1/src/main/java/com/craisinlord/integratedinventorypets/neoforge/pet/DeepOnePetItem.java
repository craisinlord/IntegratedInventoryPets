package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

public class DeepOnePetItem extends SkillPetItem {
    private static final String TRADE = "deep_one_trade";
    private static final int TRADE_COOLDOWN = 40;
    private static final Set<String> DEEP_ONES = Set.of("deep_one", "deep_one_knight", "deep_one_mage");

    public DeepOnePetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/deep_one", foodSource, 3);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAlexsCaves();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.alexscaves";
    }

    @Override
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (level.getGameTime() % 20L != 0L || !player.isUnderWater()) {
            return;
        }
        Holder<MobEffect> deepsight = CavesAssets.effect("deepsight");
        if (deepsight == null) {
            return;
        }
        MobEffectInstance current = player.getEffect(deepsight);
        if (current == null || current.getDuration() < 220) {
            player.addEffect(new MobEffectInstance(deepsight, 300, 0, true, false, true));
        }
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, TRADE)) {
            return false;
        }
        Item price = sneaking ? Items.HEART_OF_THE_SEA : BuiltInRegistries.ITEM.get(CavesAssets.id("pearl"));
        int slot = find(player, price);
        if (slot < 0) {
            player.displayClientMessage(Component.translatable(sneaking ? "message.integrated_inventory_pets.deep_one.no_heart"
                : "message.integrated_inventory_pets.deep_one.no_pearl"), true);
            return false;
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
            CavesAssets.id(sneaking ? "gameplay/deep_one_mage_barter" : "gameplay/deep_one_knight_barter")));
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, player)
            .create(LootContextParamSets.PIGLIN_BARTER);
        if (!player.isCreative()) {
            player.getInventory().getItem(slot).shrink(1);
        }
        for (ItemStack reward : table.getRandomItems(params)) {
            if (!player.getInventory().add(reward)) {
                player.drop(reward, false);
            }
        }
        level.sendParticles(CavesAssets.particle("deep_one_magic", ParticleTypes.BUBBLE_POP), player.getX(), player.getY(1.0), player.getZ(), 20, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            CavesAssets.sound(sneaking ? "deep_one_mage_admire" : "deep_one_knight_admire", SoundEvents.DOLPHIN_PLAY), SoundSource.PLAYERS, 1.0F, 1.0F);
        cooldown(player, TRADE, TRADE_COOLDOWN);
        return true;
    }

    private static int find(Player player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return slot;
            }
        }
        return -1;
    }

    public static boolean isDeepOne(LivingEntity entity) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return OptionalMods.ALEXS_CAVES.equals(id.getNamespace()) && DEEP_ONES.contains(id.getPath());
    }

    public void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && isDeepOne(event.getEntity())
            && event.getEntity() instanceof Mob mob && mob.getLastHurtByMob() != player && hasActivePet(player)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }
}
