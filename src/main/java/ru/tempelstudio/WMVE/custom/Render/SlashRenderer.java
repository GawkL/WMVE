package ru.tempelstudio.WMVE.custom.Render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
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
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderTypes.entityTranslucent(TEXTURE));
        Vec3 cam = camera.position();

        pose.pushPose();

        for (SlashMark mark : MARKS) {
            Vec3 from = mark.from().subtract(cam);
            Vec3 to = mark.to().subtract(cam);

            Vec3 line = to.subtract(from);
            double length = line.length();
            if (length < 1.0E-5) continue;

            Vec3 direction = line.normalize();
            Vec3 normal = mark.face().getUnitVec3();

            Vec3 side = direction.cross(normal);
            if (side.lengthSqr() < 1.0E-6) continue;
            side = side.normalize().scale(mark.width() * 0.5);

            float alpha = 1f - mark.age() / (float)mark.lifetime();

            Matrix4f mat = pose.last().pose();

            vertex(vc, mat,
                    (float)(from.x + side.x),
                    (float)(from.y + side.y),
                    (float)(from.z + side.z),
                    0, 0, alpha);

            vertex(vc, mat,
                    (float)(from.x - side.x),
                    (float)(from.y - side.y),
                    (float)(from.z - side.z),
                    0, 1, alpha);

            vertex(vc, mat,
                    (float)(to.x - side.x),
                    (float)(to.y - side.y),
                    (float)(to.z - side.z),
                    1, 1, alpha);

            vertex(vc, mat,
                    (float)(to.x + side.x),
                    (float)(to.y + side.y),
                    (float)(to.z + side.z),
                    1, 0, alpha);
        }

        pose.popPose();
        buffers.endBatch(RenderTypes.entityTranslucent(TEXTURE));
    }

    private static void vertex(VertexConsumer vc, Matrix4f mat, float x, float y, float z, float u, float v, float alpha) {
        vc.addVertex(mat, x, y, z)
                .setColor(1f, 1f, 1f, alpha)
                .setUv(u, v)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0, 0, 1);
    }

    public static Quaternionf getSlashRotation(Vec3 cameraUp, Vec3 cameraLeft, Direction face) {
        Vec3 normal = face.getUnitVec3();

        Vec3 up = cameraUp.subtract(
                normal.scale(cameraUp.dot(normal))
        );

        if (up.lengthSqr() < 1.0E-6) {
            up = cameraLeft.subtract(
                    normal.scale(cameraLeft.dot(normal))
            );
        }

        up = up.normalize();

        Vec3 right = up.cross(normal).normalize();

        Matrix3f basis = new Matrix3f();

        basis.set(
                new Vector3f((float) right.x(), (float) right.y(), (float) right.z()),
                new Vector3f((float) up.x(), (float) up.y(), (float) up.z()),
                new Vector3f((float) normal.x(), (float) normal.y(), (float) normal.z())
        );

        return new Quaternionf().setFromNormalized(basis);
    }
    public static void tick() {
        MARKS.replaceAll(mark -> new SlashMark(
                mark.from(),
                mark.to(),
                mark.blockPos(),
                mark.face(),
                mark.width(),
                mark.age() + 1,
                mark.lifetime()
        ));

        MARKS.removeIf(mark -> mark.age() >= mark.lifetime());
    }
}
