package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class LeafyPetItem extends SkillPetItem {
    private static final String STORM = "leafy_storm";
    private static final String FAQ = "leafy_faq";
    private static final String GUARD = "leafy_guard";
    private static final int STORM_COOLDOWN = 60;
    private static final int FAQ_COOLDOWN = 600;
    private static final int GUARD_INTERVAL = 10;
    private static final int FAQ_ENTRIES = 17;
    private static final double FAQ_HEARD = 32.0;

    public LeafyPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/leafy", foodSource, 3);
    }

    @Override
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (player.isSpectator() || !ready(player, GUARD, false)) {
            return;
        }
        cooldown(player, GUARD, GUARD_INTERVAL);
        StarLeaves.guard(level, player);
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        String key = sneaking ? FAQ : STORM;
        if (!ready(player, key)) {
            return false;
        }
        if (sneaking) {
            StarLeaves.faq(level, player);
            askAboutFaq(level, player);
        } else {
            StarLeaves.storm(level, player);
        }
        cooldown(player, key, sneaking ? FAQ_COOLDOWN : STORM_COOLDOWN);
        return true;
    }

    private static void askAboutFaq(ServerLevel level, ServerPlayer player) {
        String entry = "message.integrated_inventory_pets.leafy.faq." + (1 + level.getRandom().nextInt(FAQ_ENTRIES));
        List<Component> lines = List.of(
            Component.translatable("message.integrated_inventory_pets.leafy.faq"),
            Component.translatable(entry + ".q").withStyle(ChatFormatting.GREEN),
            Component.translatable(entry + ".a").withStyle(ChatFormatting.GRAY));
        for (ServerPlayer nearby : level.players()) {
            if (nearby.distanceToSqr(player) <= FAQ_HEARD * FAQ_HEARD) {
                lines.forEach(nearby::sendSystemMessage);
            }
        }
    }
}
