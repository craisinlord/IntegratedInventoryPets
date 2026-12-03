package com.craisinlord.integratedinventorypets.neoforge.mixin;

import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WolfModel.class)
public interface WolfModelAccessor {
    @Accessor("head")
    ModelPart integratedInventoryPets$head();

    @Accessor("realHead")
    ModelPart integratedInventoryPets$realHead();
}
