package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.content.pet.IntegratedPetItem;
import com.craisinlord.integratedinventorypets.content.pet.PetDefinition;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public abstract class SkillPetItem extends IntegratedPetItem {
    private final int tooltipLines;

    protected SkillPetItem(Properties properties, String foodTag, PetFoodSource foodSource, int tooltipLines) {
        super(properties, PetDefinition.create(foodTag), foodSource);
        this.tooltipLines = tooltipLines;
    }

    protected abstract boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking);

    protected final boolean ready(Player player, String key) {
        return ready(player, key, true);
    }

    protected final boolean ready(Player player, String key, boolean announce) {
        return announce ? !PetRules.recharging(player, key) : PetRules.ready(player, key);
    }

    protected final void cooldown(Player player, String key, long ticks) {
        PetRules.start(player, key, player.isCreative() ? Math.min(ticks, 20L) : ticks);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isAvailable() || (isHungry(stack) && !player.isCreative())) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
            && useSkill(serverLevel, serverPlayer, stack, player.isShiftKeyDown())) {
            consumeEnergy(stack, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        String base = "tooltip." + BuiltInRegistries.ITEM.getKey(this).toLanguageKey() + ".";
        for (int line = 1; line <= tooltipLines; line++) {
            tooltip.add(Component.translatable(base + line).withStyle(ChatFormatting.GREEN));
        }
        extraTooltip(stack, tooltip);
    }

    protected void extraTooltip(ItemStack stack, List<Component> tooltip) {
    }
}
