package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.Pet;
import com.craisinlord.integratedinventorypets.neoforge.mixin.WolfModelAccessor;
import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class PetClient {
    private static final ResourceLocation SWIRL = ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");
    private static final ItemStack FIRE_CHARGE = new ItemStack(Items.FIRE_CHARGE);
    private static final Map<Pet, Integer> LINES = Map.ofEntries(
            Map.entry(Pet.BLAZE, 4),
            Map.entry(Pet.GHAST, 3),
            Map.entry(Pet.CREEPER, 5),
            Map.entry(Pet.SQUID, 5),
            Map.entry(Pet.PUFFERFISH, 3),
            Map.entry(Pet.IRON_GOLEM, 4),
            Map.entry(Pet.MAGMA_CUBE, 6),
            Map.entry(Pet.WOLF, 4),
            Map.entry(Pet.OCELOT, 4),
            Map.entry(Pet.CHEETAH, 4),
            Map.entry(Pet.SLIME, 3),
            Map.entry(Pet.SNOW_GOLEM, 3),
            Map.entry(Pet.DIRT, 4),
            Map.entry(Pet.COBBLESTONE, 4),
            Map.entry(Pet.PAC_MAN, 3),
            Map.entry(Pet.HEART, 3),
            Map.entry(Pet.SHIELD, 2),
            Map.entry(Pet.MOON, 2),
            Map.entry(Pet.BLACK_HOLE, 3));

    private PetClient() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener(PetClient::onAddLayers);
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(RenderPlayerEvent.Post.class, PetClient::onRenderPlayer);
        bus.addListener(EventPriority.LOWEST, true, ViewportEvent.RenderFog.class, PetClient::onFog);
        bus.addListener(RenderBlockScreenEffectEvent.class, PetClient::onScreenEffect);
        bus.addListener(EventPriority.LOW, ItemTooltipEvent.class, PetClient::onTooltip);
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            PetVisualPayload.forgetAll();
            com.craisinlord.integratedinventorypets.neoforge.pet.SonarPayload.forgetAll();
            com.craisinlord.integratedinventorypets.neoforge.pet.TremorzillaBeamPayload.forgetAll();
        });
        if (com.craisinlord.integratedinventorypets.compat.OptionalMods.hasGigeresque()) {
            com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque.GigeresqueClient.register(modBus);
        }
        if (com.craisinlord.integratedinventorypets.compat.OptionalMods.hasAlexsCaves()) {
            bus.addListener(net.neoforged.neoforge.client.event.RenderLevelStageEvent.class, TremorzillaBeamRenderer::onRenderLevel);
            bus.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, TremorzillaBeamRenderer::onClientTick);
        }
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new ChargedLayer(renderer, event.getEntityModels()));
            }
        }
        LivingEntityRenderer<Wolf, WolfModel<Wolf>> wolves = event.getRenderer(EntityType.WOLF);
        if (wolves != null) {
            wolves.addLayer(new WolfSwordLayer(wolves, event.getContext().getItemInHandRenderer()));
        }
    }

    private static void onRenderPlayer(RenderPlayerEvent.Post event) {
        if (!IntegratedInventoryPetsConfig.reworks()) return;
        Player player = event.getEntity();
        int charges = PetVisualPayload.blazeCharges(player.getId());
        if (charges <= 0) return;
        PoseStack pose = event.getPoseStack();
        float time = player.tickCount + event.getPartialTick();
        for (int i = 1; i <= charges; i++) {
            double angle = (time * 6.0 + i * 120.0) * Math.PI / 180.0;
            pose.pushPose();
            pose.translate(Math.cos(angle) * 0.9, 1.1 + Math.sin(time * 0.15 + i) * 0.08, Math.sin(angle) * 0.9);
            pose.mulPose(Axis.YP.rotationDegrees(time * 12.0F));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(FIRE_CHARGE, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, event.getMultiBufferSource(), player.level(), player.getId() + i);
            pose.popPose();
        }
    }

    private static boolean lavaView() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.isEyeInFluid(net.minecraft.tags.FluidTags.LAVA) && Pet.MAGMA_CUBE.active(player);
    }

    private static void onFog(ViewportEvent.RenderFog event) {
        if (!IntegratedInventoryPetsConfig.reworks()) return;
        if (event.getType() != FogType.LAVA || !lavaView()) return;
        event.setNearPlaneDistance(0.0F);
        event.setFarPlaneDistance(48.0F);
        event.setCanceled(true);
    }

    private static void onScreenEffect(RenderBlockScreenEffectEvent event) {
        if (!IntegratedInventoryPetsConfig.reworks()) return;
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && lavaView()) {
            event.setCanceled(true);
        }
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (!IntegratedInventoryPetsConfig.reworks()) return;
        Pet pet = Pet.of(event.getItemStack());
        if (pet == null || !LINES.containsKey(pet)) return;
        List<Component> tooltip = event.getToolTip();
        String food = I18n.get("tooltip.ip.favoritefood");
        String once = I18n.get("tooltip.ip.foodonetimeuse");
        int end = -1;
        for (int i = 1; i < tooltip.size(); i++) {
            String text = tooltip.get(i).getString();
            if (text.contains(food) || text.contains(once)) {
                end = i;
                break;
            }
        }
        if (end < 1) return;
        tooltip.subList(1, end).clear();
        String base = "tooltip.integrated_inventory_pets.pet." + pet.name().toLowerCase(java.util.Locale.ROOT) + ".";
        int count = LINES.get(pet);
        for (int i = count; i >= 1; i--) {
            tooltip.add(1, Component.translatable(base + i).withStyle(ChatFormatting.GREEN));
        }
    }

    private static final class ChargedLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private final HumanoidModel<AbstractClientPlayer> shell;

        private ChargedLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
            super(parent);
            this.shell = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!IntegratedInventoryPetsConfig.reworks() || !PetVisualPayload.charged(player.getId()) || player.isInvisible()) return;
            float time = player.tickCount + partialTick;
            getParentModel().copyPropertiesTo(shell);
            shell.setAllVisible(true);
            VertexConsumer consumer = buffers.getBuffer(RenderType.energySwirl(SWIRL, time * 0.01F % 1.0F, time * 0.01F % 1.0F));
            shell.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY, -8355712);
        }
    }

    private static final class WolfSwordLayer extends RenderLayer<Wolf, WolfModel<Wolf>> {
        private final ItemInHandRenderer items;

        private WolfSwordLayer(RenderLayerParent<Wolf, WolfModel<Wolf>> parent, ItemInHandRenderer items) {
            super(parent);
            this.items = items;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Wolf wolf, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack blade = wolf.getMainHandItem();
            if (!IntegratedInventoryPetsConfig.reworks() || blade.isEmpty() || !blade.is(UltimateWolf.sword()) || wolf.isBaby()) return;
            WolfModelAccessor model = (WolfModelAccessor) getParentModel();
            pose.pushPose();
            model.integratedInventoryPets$head().translateAndRotate(pose);
            model.integratedInventoryPets$realHead().translateAndRotate(pose);
            pose.translate(0.0625F, 0.17F, -0.26F);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            items.renderItem(wolf, blade, ItemDisplayContext.GROUND, false, pose, buffers, light);
            pose.popPose();
        }
    }
}
