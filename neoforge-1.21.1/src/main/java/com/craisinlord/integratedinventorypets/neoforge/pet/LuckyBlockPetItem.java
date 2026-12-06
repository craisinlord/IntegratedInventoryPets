package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.LuckyBlockCompat;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;

public class LuckyBlockPetItem extends SkillPetItem {
    private static final String OPEN = "lucky_block_open";
    private static final int OPEN_COOLDOWN = 2400;
    private static final int MAX_LUCK = 100;
    private static final int LUCK_STEP = 5;

    public LuckyBlockPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/lucky_block", foodSource, 1);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasLuckyBlock();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.lucky";
    }

    public static int dailyLuck(Level level, UUID player) {
        long day = Math.floorDiv(level.getDayTime(), 24000L);
        long mixed = (day * 0x9E3779B97F4A7C15L) ^ player.getMostSignificantBits() ^ player.getLeastSignificantBits();
        mixed ^= mixed >>> 31;
        mixed *= 0xBF58476D1CE4E5B9L;
        mixed ^= mixed >>> 29;
        int size = (int) Math.floorMod(mixed >>> 1, (long) (MAX_LUCK / LUCK_STEP + 1)) * LUCK_STEP;
        return (mixed & 1L) == 0L ? size : -size;
    }

    @Override
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (level.getGameTime() % 20L != 0L) {
            return;
        }
        int luck = dailyLuck(level, player.getUUID());
        Holder<MobEffect> wanted = luck >= 0 ? MobEffects.LUCK : MobEffects.UNLUCK;
        player.removeEffect(luck >= 0 ? MobEffects.UNLUCK : MobEffects.LUCK);
        if (luck == 0) {
            player.removeEffect(MobEffects.LUCK);
            return;
        }
        int amplifier = Math.abs(luck) / LUCK_STEP - 1;
        MobEffectInstance current = player.getEffect(wanted);
        if (current == null || current.getAmplifier() != amplifier || current.getDuration() < 40) {
            player.removeEffect(wanted);
            player.addEffect(new MobEffectInstance(wanted, 60, amplifier, true, false, true));
        }
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, OPEN)) {
            return false;
        }
        if (!LuckyBlockCompat.open(level, player, 0)) {
            return false;
        }
        cooldown(player, OPEN, OPEN_COOLDOWN);
        return true;
    }

    @Override
    protected void extraTooltip(ItemStack stack, List<Component> tooltip) {
        if (FMLEnvironment.dist.isClient()) {
            Integer luck = LuckyBlockMoodClient.luck();
            if (luck != null) {
                String key = luck > 0 ? "lucky" : luck < 0 ? "unlucky" : "neutral";
                ChatFormatting color = luck > 0 ? ChatFormatting.GOLD : luck < 0 ? ChatFormatting.DARK_PURPLE : ChatFormatting.GRAY;
                tooltip.add(Component.translatable("tooltip.integrated_inventory_pets.pet_lucky_block.mood." + key, (luck > 0 ? "+" : "") + luck).withStyle(color));
            }
        }
    }
}
