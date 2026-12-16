package ru.tempelstudio.WMVE.custom.particles;

import net.fabricmc.loader.impl.lib.sat4j.core.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import ru.tempelstudio.WMVE.custom.data.ClientState;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.ceil;

public final class ParticleMath {

    private ParticleMath() {}

    // Точка исходной траектории взмаха
    public static Vec3 swingPoint(ClientState state, double b) {
        double swing = state.swing;
        double angle = (b / swing) * (Math.PI / 4.0);

        double forward = Math.cos(angle) * swing;
        double side = Math.sin(angle) * swing;

        return new Vec3(
                state.playerCenterPos.x
                        + state.playerRotation.x * forward
                        + Math.cos(state.playerYaw) * side,
                state.playerCenterPos.y
                        + state.playerRotation.y * forward,
                state.playerCenterPos.z
                        + state.playerRotation.z * forward
                        + Math.sin(state.playerYaw) * side
        );
    }

    // Ширина марки
    public static float markSize(Vec3 point, Vec3 center) {
        return (float) ((3 + point.distanceTo(center)) * 0.02);
    }

    public static boolean samePlane(
            Vec3 a,
            Vec3 b,
            Direction face
    ) {
        double difference = switch (face.getAxis()) {
            case X -> Math.abs(a.x - b.x);
            case Y -> Math.abs(a.y - b.y);
            case Z -> Math.abs(a.z - b.z);
        };

        return difference < 1.0E-3;
    }

    // Рассчитывает четыре вершины каждого маленького четырёхугольника.
    // SlashMark здесь не создаётся: метод возвращает только координаты.
    public static List<Vec3[]> calculateMarkQuads(
            Vec3 from,
            Vec3 to,
            Direction face,
            float width,
            Vec3 startSide,
            Vec3 endSide
    ) {
        {
            List<Vec3[]> quads = new ArrayList<>();

            Vec3 line = to.subtract(from);
            double distance = line.length();

            if (distance < 1.0E-5) {
                return quads;
            }

            int count = Math.max(
                    1,
                    (int) ceil(distance / Math.max(0.01, width))
            );

            Vec3 normal = face.getUnitVec3();
            Vec3 baseSide = line.normalize().cross(normal);

            if (baseSide.lengthSqr() < 1.0E-8) {
                return quads;
            }

            baseSide = baseSide.normalize();

            Vec3 reference = startSide != null ? startSide : endSide;

            if (reference != null && baseSide.dot(reference) < 0) {
                baseSide = baseSide.scale(-1);
            }

            Vec3 side0 = startSide != null
                    ? startSide.normalize()
                    : baseSide;

            Vec3 side1 = endSide != null
                    ? endSide.normalize()
                    : baseSide;

            Vec3 offset = normal.scale(0.002);

            for (int n = 0; n < count; n++) {
                double t0 = (double) n / count;
                double t1 = (double) (n + 1) / count;

                Vec3 a = from.lerp(to, t0);
                Vec3 b = from.lerp(to, t1);

                Vec3 sideA = side0.lerp(side1, t0);
                Vec3 sideB = side0.lerp(side1, t1);

                if (sideA.lengthSqr() < 1.0E-8) {
                    sideA = baseSide;
                }

                if (sideB.lengthSqr() < 1.0E-8) {
                    sideB = baseSide;
                }

                sideA = sideA.normalize().scale(width * 0.5);
                sideB = sideB.normalize().scale(width * 0.5);

                Vec3 p0 = a.add(sideA).add(offset);
                Vec3 p1 = a.subtract(sideA).add(offset);
                Vec3 p2 = b.subtract(sideB).add(offset);
                Vec3 p3 = b.add(sideB).add(offset);

                quads.add(new Vec3[]{p0, p1, p2, p3});
            }

            return quads;
        }
    }

    // Геометрическая проверка конуса атаки
    public static boolean coneCheck(
            Vec3 look,
            Vec3 playerCenter,
            Vec3 targetCenter,
            double range
    ) {
        look = look.normalize();

        Vec3 worldUp = new Vec3(0, 1.5, 0);
        Vec3 right = worldUp.cross(look);

        if (right.lengthSqr() < 1.0E-6) {
            return false;
        }

        right = right.normalize();
        Vec3 up = look.cross(right).normalize();

        Vec3 target = targetCenter.subtract(playerCenter);

        if (Math.abs(target.dot(up)) > 1.5) {
            return false;
        }

        double forward = target.dot(look);
        double side = Math.abs(target.dot(right));

        if (forward < 0.0) {
            return false;
        }

        if (forward * forward + side * side > range * range) {
            return false;
        }

        return side <= forward;
    }
    public static Vec3 slashParticleSpawnPoint(
            ClientState state,
            double distance, boolean doSide
    ) {
        double swing = state.swing;
        double side = doSide ? Math.sin(3.14/16) * -swing : 0;
        side = 0; // Overworld WIP
        return new Vec3(
                state.playerCenterPos.x
                        + state.playerRotation.x * distance
                        + Math.cos(state.playerYaw) * side,

                state.playerCenterPos.y
                        + state.playerRotation.y * distance,

                state.playerCenterPos.z
                        + state.playerRotation.z * distance
                        + Math.sin(state.playerYaw) * side
        );
    }
    public static Vec3 findConncectionPoint (
            Vec3 from,
            Vec3 to
    ) {
        Vec3 point = from.lerp(to,0.5);
        Vec3 conPoint = new Vec3(
                (int) point.x,
                point.y,
                (int) point.z
        );

        return conPoint;
    }
}