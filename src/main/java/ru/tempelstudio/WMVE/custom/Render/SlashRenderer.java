package ru.tempelstudio.WMVE.custom.Render;

import com.mojang.blaze3d.vertex.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import ru.tempelstudio.WMVE.custom.particles.SlashMark;
import ru.tempelstudio.WMVE.custom.particles.SlashSequence;

import java.util.ArrayList;
import java.util.List;

public class SlashRenderer {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("wmve", "textures/misc/slash.png");

    private static final int FRAME_COUNT = 5;
    private static final int TICKS_PER_FRAME = 1;

    public static final List<SlashSequence> SEQUENCES = new ArrayList<>();

    public static void render(LevelRenderContext context) {
        PoseStack pose = context.poseStack();
        Vec3 cam = context.gameRenderer().mainCamera().position();

        List<SlashSequence> sequences = List.copyOf(SEQUENCES);

        context.submitNodeCollector().submitCustomGeometry(
                pose,
                RenderTypes.entityTranslucent(TEXTURE),
                (matrix, vc) -> {
                    for (SlashSequence sequence : sequences) {
                        List<SlashMark> marks = sequence.getMarks();

                        for (int i = 0; i < marks.size(); i++) {
                            SlashMark mark = marks.get(i);

                            int delay = marks.size() <= 1
                                    ? 0
                                    : i * 4 / (marks.size() - 1);

                            if (mark.age() < delay) {
                                continue;
                            }

                            // Выбор столбца: начало, середина, конец
                            int column;

                            if (i == 0) {
                                column = 0;
                            } else if (i == marks.size() - 1) {
                                column = 2;
                            } else {
                                column = 1;
                            }

                            // Выбор кадра анимации
                            int animationAge = mark.age() - delay;

                            int frame = Math.min(
                                    animationAge / TICKS_PER_FRAME,
                                    FRAME_COUNT - 1
                            );

                            float u1 = column / 3f;
                            float u0 = (column + 1) / 3f;

                            float v1 = frame / 5f;
                            float v0 = (frame + 1) / 5f;

                            float alpha = 1f - mark.age() / (float) mark.lifetime();

                            Vec3 normal = mark.face().getUnitVec3();

                            Vec3 p0 = mark.p0().subtract(cam);
                            Vec3 p1 = mark.p1().subtract(cam);
                            Vec3 p2 = mark.p2().subtract(cam);
                            Vec3 p3 = mark.p3().subtract(cam);

                            vertex(vc, matrix, p0, u0, v0, alpha, normal);
                            vertex(vc, matrix, p1, u0, v1, alpha, normal);
                            vertex(vc, matrix, p2, u1, v1, alpha, normal);
                            vertex(vc, matrix, p3, u1, v0, alpha, normal);
                        }
                    }
                }
        );
    }

    private static void vertex(
            VertexConsumer vc,
            PoseStack.Pose pose,
            Vec3 pos,
            float u,
            float v,
            float alpha,
            Vec3 normal
    ) {
        vc.addVertex(pose, (float) pos.x(), (float) pos.y(), (float) pos.z())
                .setColor(1f, 1f, 1f, alpha)
                .setUv(u, v)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(pose, (float) normal.x(), (float) normal.y(), (float) normal.z());
    }
    public static void tick() {
        for (SlashSequence sequence : SEQUENCES) {
            List<SlashMark> marks = sequence.getMarks();

            marks.replaceAll(mark -> new SlashMark(
                    mark.p0(),
                    mark.p1(),
                    mark.p2(),
                    mark.p3(),
                    mark.blockPos(),
                    mark.face(),
                    mark.age() + 1,
                    mark.lifetime(),
                    mark.progress()
            ));
            marks.removeIf(mark -> mark.age() >= mark.lifetime());
        }

        SEQUENCES.removeIf(sequence -> sequence.getMarks().isEmpty());
    }
}
