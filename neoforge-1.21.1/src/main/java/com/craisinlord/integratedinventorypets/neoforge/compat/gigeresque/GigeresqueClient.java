package com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque;

import mods.cybercat.gigeresque.client.entity.render.classic.ChestbursterEntityRenderer;
import mods.cybercat.gigeresque.client.entity.render.classic.FacehuggerEntityRenderer;
import mods.cybercat.gigeresque.common.entity.impl.classic.ChestbursterEntity;
import mods.cybercat.gigeresque.common.entity.impl.classic.FacehuggerEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class GigeresqueClient {
    private GigeresqueClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.<FacehuggerEntity>registerEntityRenderer(GigeresqueEntities.FACEHUGGER.get(), FacehuggerEntityRenderer::new);
            event.<ChestbursterEntity>registerEntityRenderer(GigeresqueEntities.CHESTBURSTER.get(), ChestbursterEntityRenderer::new);
        });
    }
}
