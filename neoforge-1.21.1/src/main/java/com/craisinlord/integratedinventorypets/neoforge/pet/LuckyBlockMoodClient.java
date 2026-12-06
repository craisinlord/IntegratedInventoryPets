package com.craisinlord.integratedinventorypets.neoforge.pet;

import net.minecraft.client.Minecraft;

final class LuckyBlockMoodClient {
    private LuckyBlockMoodClient() {
    }

    static Integer luck() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return null;
        }
        return LuckyBlockPetItem.dailyLuck(minecraft.level, minecraft.player.getUUID());
    }
}
