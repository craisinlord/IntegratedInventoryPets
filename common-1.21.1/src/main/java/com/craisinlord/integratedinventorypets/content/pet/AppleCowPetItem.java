package com.craisinlord.integratedinventorypets.content.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class AppleCowPetItem extends IntegratedPetItem {
    private static final String COOLDOWN = IntegratedInventoryPets.MODID + ".snack_cooldown";
    private static final String EATING = IntegratedInventoryPets.MODID + ".snack_started";
    private static final int INTERRUPT_COOLDOWN = 100;
    private static final int SHOWER_COOLDOWN = 3600;

    public AppleCowPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, PetDefinition.create("foods/apple_cow"), foodSource);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.isAppleCowPetAvailable();
    }

    public void onEatingTick(Player player, ItemStack food) {
        if (!(player.level() instanceof ServerLevel level) || player.getHealth() >= player.getMaxHealth()) {
            return;
        }
        FoodProperties properties = food.get(DataComponents.FOOD);
        if (properties == null || !hasActivePet(player) || onCooldown(player)) {
            return;
        }
        int duration = Math.max(1, food.getUseDuration(player));
        float total = properties.nutrition() + properties.saturation();
        player.heal(total / duration);
        if (player.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.9, player.getZ(), 1, 0.3, 0.1, 0.3, 0.0);
        }
    }

    public void onEatingStarted(Player player, ItemStack food) {
        if (!food.has(DataComponents.FOOD) || !hasActivePet(player)) {
            return;
        }
        if (player.getPersistentData().getBoolean(EATING)) {
            player.getPersistentData().putLong(COOLDOWN, player.level().getGameTime() + INTERRUPT_COOLDOWN);
        }
        player.getPersistentData().putBoolean(EATING, true);
    }

    public void onEatingFinished(Player player, ItemStack food) {
        player.getPersistentData().remove(EATING);
        if (food.has(DataComponents.FOOD) && hasActivePet(player) && !onCooldown(player)) {
            spendEnergy(player, 1);
        }
    }

    private static boolean onCooldown(Player player) {
        return player.getPersistentData().getLong(COOLDOWN) > player.level().getGameTime();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isAvailable() || (isHungry(stack) && !player.isCreative())) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            AppleShower.start(serverLevel, player);
            consumeEnergy(stack, player);
        }
        player.getCooldowns().addCooldown(this, SHOWER_COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.integrated_inventory_pets.pet_apple_cow.shower").withStyle(ChatFormatting.GREEN));
    }
}
