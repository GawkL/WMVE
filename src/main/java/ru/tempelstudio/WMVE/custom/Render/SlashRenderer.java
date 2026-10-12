package ru.tempelstudio.WMVE.custom.Render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import ru.tempelstudio.WMVE.custom.particles.SlashMark;

import java.util.ArrayList;
import java.util.List;

public class SlashRenderer {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("wmve", "textures/misc/slash.png");

    public static final List<SlashMark> MARKS = new ArrayList<>();

    public static void render(LevelRenderContext context) {
        PoseStack pose = context.poseStack();
        Camera camera = context.gameRenderer().getMainCamera();

        MultiBufferSource.BufferSource buffers =
                Minecraft.getInstance().renderBuffers().bufferSource();

        VertexConsumer vc = buffers.getBuffer(
                RenderTypes.entityTranslucent(TEXTURE)
        );

        Vec3 cam = camera.position();

        pose.pushPose();

        Matrix4f mat = pose.last().pose();

        for (SlashMark mark : MARKS) {
            Vec3 p0 = mark.p0().subtract(cam);
            Vec3 p1 = mark.p1().subtract(cam);
            Vec3 p2 = mark.p2().subtract(cam);
            Vec3 p3 = mark.p3().subtract(cam);

            float alpha = 1f - mark.age() / (float) mark.lifetime();

            Vec3 normal = mark.face().getUnitVec3();

            vertex(vc, mat, p0, 0, 0, alpha, normal);
            vertex(vc, mat, p1, 0, 1, alpha, normal);
            vertex(vc, mat, p2, 1, 1, alpha, normal);
            vertex(vc, mat, p3, 1, 0, alpha, normal);
        }

        pose.popPose();
        buffers.endBatch(RenderTypes.entityTranslucent(TEXTURE));
    }

    private static void vertex(
            VertexConsumer vc,
            Matrix4f mat,
            Vec3 p,
            float u,
            float v,
            float alpha,
            Vec3 normal
    ) {
        vc.addVertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .setColor(1f, 1f, 1f, alpha)
                .setUv(u, v)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(
                        (float) normal.x,
                        (float) normal.y,
                        (float) normal.z
                );
    }

    public static void tick() {
        MARKS.replaceAll(mark -> new SlashMark(
                mark.p0(),
                mark.p1(),
                mark.p2(),
                mark.p3(),
                mark.blockPos(),
                mark.face(),
                mark.age() + 1,
                mark.lifetime()
        ));

        MARKS.removeIf(mark -> mark.age() >= mark.lifetime());
    }
}
