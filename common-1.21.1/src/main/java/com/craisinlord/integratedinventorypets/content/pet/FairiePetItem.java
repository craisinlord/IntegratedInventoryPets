package com.craisinlord.integratedinventorypets.content.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

public class FairiePetItem extends IntegratedPetItem {
    public static final TagKey<MobEffect> EXCLUDED = TagKey.create(Registries.MOB_EFFECT, IntegratedInventoryPets.id("fairie_excluded"));

    private static final String LAST_HIT = IntegratedInventoryPets.MODID + ".fairie_last_hit";
    private static final String GLAMOUR = IntegratedInventoryPets.MODID + ".glamour";
    private static final int GLAMOUR_TICKS = 100;
    private static final int GLAMOUR_COOLDOWN = 600;
    private static final float GLAMOUR_FLY_SPEED = 0.025F;

    public FairiePetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, PetDefinition.create("foods/fairie"), foodSource);
    }

    public void onProjectileHit(Player shooter, Entity projectile, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level) || target == shooter || !target.isAlive() || !hasActivePet(shooter)) {
            return;
        }
        String hit = projectile.getStringUUID() + "@" + level.getGameTime();
        if (hit.equals(target.getPersistentData().getString(LAST_HIT))) {
            return;
        }
        target.getPersistentData().putString(LAST_HIT, hit);
        List<Holder.Reference<MobEffect>> pool = level.registryAccess().registryOrThrow(Registries.MOB_EFFECT).holders()
            .filter(holder -> !holder.is(EXCLUDED))
            .toList();
        if (pool.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        Holder<MobEffect> effect = pool.get(random.nextInt(pool.size()));
        int amplifier = random.nextFloat() < 0.2F ? 1 : 0;
        if (effect.value().isInstantenous()) {
            effect.value().applyInstantenousEffect(projectile, shooter, target, amplifier, 1.0);
        } else {
            target.addEffect(new MobEffectInstance(effect, 100 + random.nextInt(101), amplifier), shooter);
        }
        level.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY(0.5), target.getZ(), 8,
            target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.0);
        spendEnergy(shooter, 1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isAvailable() || (isHungry(stack) && !player.isCreative())) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            startGlamour(serverLevel, player);
            consumeEnergy(stack, player);
        }
        player.getCooldowns().addCooldown(this, GLAMOUR_COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void startGlamour(ServerLevel level, Player player) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("end", level.getGameTime() + GLAMOUR_TICKS);
        if (!player.getAbilities().mayfly) {
            tag.putBoolean("granted", true);
            tag.putFloat("speed", player.getAbilities().getFlyingSpeed());
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.getAbilities().setFlyingSpeed(GLAMOUR_FLY_SPEED);
            player.onUpdateAbilities();
        }
        player.getPersistentData().put(GLAMOUR, tag);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, GLAMOUR_TICKS, 0, false, false, true));
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(1.0), player.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
    }

    public static void tickGlamour(Player player) {
        if (!(player.level() instanceof ServerLevel level) || !player.getPersistentData().contains(GLAMOUR)) {
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(GLAMOUR);
        if (level.getGameTime() < tag.getLong("end") && player.isAlive()) {
            if (player.tickCount % 5 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(0.5), player.getZ(), 1, 0.3, 0.3, 0.3, 0.0);
            }
            return;
        }
        player.getPersistentData().remove(GLAMOUR);
        if (tag.getBoolean("granted") && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.getAbilities().setFlyingSpeed(tag.contains("speed") ? tag.getFloat("speed") : 0.05F);
            player.onUpdateAbilities();
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, true));
        } else if (tag.getBoolean("granted")) {
            player.getAbilities().setFlyingSpeed(tag.contains("speed") ? tag.getFloat("speed") : 0.05F);
            player.onUpdateAbilities();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.integrated_inventory_pets.pet_fairie.glamour").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.ip.youtuber").withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("tooltip.ip.designedby").append(" LDShadowLady").withStyle(ChatFormatting.DARK_GRAY));
    }
}
