package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.neoforge.pet.TremorzillaBeamPayload;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.TremorzillaBeamModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

final class TremorzillaBeamRenderer {
    private static final ResourceLocation INNER = texture("tremorzilla_beam_inner");
    private static final ResourceLocation OUTER = texture("tremorzilla_beam_outer");
    private static final ResourceLocation[] END = {texture("tremorzilla_beam_end_0"), texture("tremorzilla_beam_end_1"), texture("tremorzilla_beam_end_2")};
    private static final double RANGE = 32.0;
    private static final float WIDTH = 0.6F;
    private static TremorzillaBeamModel endModel;

    private TremorzillaBeamRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("alexscaves", "textures/entity/tremorzilla/" + name + ".png");
    }

    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || TremorzillaBeamPayload.active().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean glow = AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get();
        boolean drew = false;
        for (int id : TremorzillaBeamPayload.active()) {
            if (!(level.getEntity(id) instanceof Player player)) {
                continue;
            }
            float progress = TremorzillaBeamPayload.progress(id, level.getGameTime(), partialTick);
            if (progress <= 0.0F) {
                continue;
            }
            Vec3 start = start(mc, player, partialTick);
            Vec3 ray = end(level, player, partialTick).subtract(start);
            float length = (float) ray.length();
            if (length < 0.5F) {
                continue;
            }
            Vec3 direction = ray.normalize();
            float xRot = (float) Math.acos(direction.y);
            float yRot = (float) Math.atan2(direction.z, direction.x);
            float age = player.tickCount + partialTick;
            float width = progress * WIDTH;
            poseStack.pushPose();
            poseStack.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(((float) (Math.PI / 2) - yRot) * Mth.RAD_TO_DEG));
            poseStack.mulPose(Axis.XP.rotationDegrees(((float) (-Math.PI / 2) + xRot) * Mth.RAD_TO_DEG));
            poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
            beam(poseStack, buffers, age, width, length, true, false, glow);
            if (glow) {
                beam(poseStack, buffers, age, width, length, true, true, glow);
            }
            beam(poseStack, buffers, age, width, length, false, false, glow);
            poseStack.popPose();
            drew = true;
        }
        if (drew) {
            buffers.endBatch();
        }
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused() || TremorzillaBeamPayload.active().isEmpty()) {
            return;
        }
        ParticleOptions explosion = (ParticleOptions) ACParticleRegistry.TREMORZILLA_EXPLOSION.get();
        for (int id : TremorzillaBeamPayload.active()) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof Player player) || TremorzillaBeamPayload.progress(id, level.getGameTime(), 0.0F) <= 0.0F) {
                continue;
            }
            Vec3 end = end(level, player, 1.0F);
            Vec3 at = end.add((level.random.nextFloat() - 0.5F) * 1.5F, (level.random.nextFloat() - 0.5F) * 1.5F, (level.random.nextFloat() - 0.5F) * 1.5F);
            level.addAlwaysVisibleParticle(explosion, true, at.x, at.y, at.z, 0.0, 0.0, 0.0);
        }
    }

    private static Vec3 start(Minecraft mc, Player player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        if (player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            return eye.add(look.scale(1.4)).subtract(0.0, 0.45, 0.0);
        }
        return eye.add(look.scale(0.5)).subtract(0.0, 0.15, 0.0);
    }

    private static Vec3 end(ClientLevel level, Player player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 end = eye.add(player.getViewVector(partialTick).scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    private static void beam(PoseStack poseStack, MultiBufferSource source, float age, float width, float length, boolean inner, boolean glowPass,
                             boolean glow) {
        poseStack.pushPose();
        float endAlpha = 1.0F;
        int vertices;
        float speed;
        VertexConsumer consumer;
        if (inner) {
            vertices = 4;
            if (glow && glowPass) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
                consumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(INNER, true));
                endAlpha = 0.5F;
            } else {
                consumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(INNER, false));
            }
            speed = 0.5F;
        } else {
            vertices = 8;
            if (glow) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
            }
            consumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(OUTER, glow));
            width += 0.15F;
            speed = 1.0F;
            endAlpha = 0.0F;
        }
        float v = age * -0.25F * speed;
        float v1 = v + length * (inner ? 0.5F : 0.15F);
        float lastX = -width;
        float lastY = 0.0F;
        float lastU = 0.0F;
        Matrix4f matrix = poseStack.last().pose();
        for (int j = 0; j <= vertices; j++) {
            float x = Mth.cos((float) Math.PI + j * (float) (Math.PI * 2) / vertices) * width;
            float y = Mth.sin((float) Math.PI + j * (float) (Math.PI * 2) / vertices) * width;
            float u = j + 1.0F;
            vertex(consumer, matrix, lastX * 0.55F, lastY * 0.55F, 0.0F, 1.0F, lastU, v);
            vertex(consumer, matrix, lastX, lastY, length, endAlpha, lastU, v1);
            vertex(consumer, matrix, x, y, length, endAlpha, u, v1);
            vertex(consumer, matrix, x * 0.55F, y * 0.55F, 0.0F, 1.0F, u, v);
            lastX = x;
            lastY = y;
            lastU = u;
        }
        if (inner) {
            if (endModel == null) {
                endModel = new TremorzillaBeamModel();
            }
            ResourceLocation endTexture = END[(int) (age / 2.0F) % 3];
            if (glow && glowPass) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
            }
            VertexConsumer endConsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(endTexture, glow && glowPass));
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, length - width);
            poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(width, width, width);
            endModel.resetToDefaultPose();
            endModel.renderToBuffer(poseStack, endConsumer, 240, OverlayTexture.NO_OVERLAY, -1);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, float alpha, float u, float v) {
        consumer.addVertex(matrix, x, y, z)
            .setColor(1.0F, 1.0F, 1.0F, alpha)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(240)
            .setNormal(0.0F, -1.0F, 0.0F);
    }
}
