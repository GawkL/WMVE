package ru.tempelstudio.WMVE.custom.Events;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.tempelstudio.WMVE.custom.Render.SlashRenderer;
import ru.tempelstudio.WMVE.custom.Utils.EntityUtils;
import ru.tempelstudio.WMVE.custom.data.ClientState;
import ru.tempelstudio.WMVE.custom.particles.CustomParticles;
import ru.tempelstudio.WMVE.custom.particles.SlashMark;


public class GenParticle {

    public static void particlegen(Minecraft client, ClientState state) {
        if (client == null || client.player == null) return;
// Расчёт марок
        double i = state.swing;
        double angleStep = i / 10.0;

        BlockHitResult previous = null;
        float previousSize = 0;
        Vec3 previousSide = null;

        for (double b = -i; b <= i; b += angleStep) {
            double angle = (b / i) * (Math.PI / 4.0);
            double forward = Math.cos(angle) * i;
            double side = Math.sin(angle) * i;

            double x = state.playerCenterPos.x
                    + state.playerRotation.x * forward
                    + Math.cos(state.playerYaw) * side;

            double y = state.playerCenterPos.y
                    + state.playerRotation.y * forward;

            double z = state.playerCenterPos.z
                    + state.playerRotation.z * forward
                    + Math.sin(state.playerYaw) * side;

            BlockHitResult result = canHitThrough(
                    client,
                    new Vec3(x, y, z)
            );

            if (result.getType() != HitResult.Type.BLOCK) {
                continue;
            }

            Vec3 current = result.getLocation();
            Direction face = result.getDirection();

            float size = (float) (
                    (3 + current.distanceTo(state.playerCenterPos)) * 0.02
            );

            if (previous == null) {
                previous = result;
                previousSize = size;
                continue;
            }

            Vec3 previousPoint = previous.getLocation();
            Direction oldFace = previous.getDirection();
            float width = (previousSize + size) * 0.5f;

            if (oldFace == face) {
                int axis = axisIndex(face.getAxis());

                boolean samePlane = Math.abs(
                        coord(previousPoint, axis) - coord(current, axis)
                ) < 1.0E-3;

                Vec3 line = current.subtract(previousPoint);
                Vec3 endSide = null;

                if (line.lengthSqr() > 1.0E-8) {
                    endSide = line.normalize().cross(face.getUnitVec3());

                    if (endSide.lengthSqr() > 1.0E-8) {
                        endSide = endSide.normalize();

                        if (previousSide != null
                                && endSide.dot(previousSide) < 0) {
                            endSide = endSide.scale(-1);
                        }
                    } else {
                        endSide = null;
                    }
                }

                if (samePlane
                        && endSide != null
                        && hasSurfaceBetween(client, previousPoint, current, face)) {
                    addMarkSegment(
                            previousPoint,
                            current,
                            result.getBlockPos(),
                            face,
                            width,
                            previousSide,
                            endSide,
                            null,
                            null
                    );

                    previousSide = endSide;
                } else {
                    previousSide = null;
                }
            } else {
                // Смена грани: ищем общее ребро.
                Vec3 edge = findSharedEdgePoint(previous, result);

                if (edge != null) {
                    Vec3 oldNormal = oldFace.getUnitVec3();
                    Vec3 newNormal = face.getUnitVec3();

                    // Направление общего ребра двух граней
                    Vec3 edgeSide = oldNormal.cross(newNormal);

                    if (edgeSide.lengthSqr() > 1.0E-8) {
                        edgeSide = edgeSide.normalize();

                        // Согласуем порядок вершин с предыдущей полосой
                        Vec3 incomingSide = edge.subtract(previousPoint)
                                .normalize()
                                .cross(oldNormal);

                        if (edgeSide.dot(incomingSide) < 0) {
                            edgeSide = edgeSide.scale(-1);
                        }

                        // Единое смещение для обеих марок на стыке
                        Vec3 edgeOffset = oldNormal.add(newNormal).scale(0.001);

                        if (hasSurfaceBetween(client, previousPoint, edge, oldFace)) {
                            addMarkSegment(
                                    previousPoint,
                                    edge,
                                    previous.getBlockPos(),
                                    oldFace,
                                    width,
                                    previousSide,
                                    edgeSide,
                                    null,
                                    edgeOffset
                            );
                        }

                        if (hasSurfaceBetween(client, edge, current, face)) {
                            Vec3 outgoing = current.subtract(edge);
                            Vec3 outgoingSide = outgoing.normalize().cross(face.getUnitVec3());

                            if (outgoingSide.lengthSqr() > 1.0E-8) {
                                outgoingSide = outgoingSide.normalize();

                                if (outgoingSide.dot(edgeSide) < 0) {
                                    outgoingSide = outgoingSide.scale(-1);
                                }

                                addMarkSegment(
                                        edge,
                                        current,
                                        result.getBlockPos(),
                                        face,
                                        width,
                                        edgeSide,
                                        outgoingSide,
                                        edgeOffset,
                                        null
                                );

                                previousSide = outgoingSide;
                            } else {
                                previousSide = null;
                            }
                        }
                    }
                }
            }

            previous = result;
            previousSize = size;
        }
        i = state.swing / 2;
        // Расчёт места спавна партикла
        double x = state.playerCenterPos.x + state.playerRotation.x * i + Math.cos(state.playerYaw);
        double y = state.playerCenterPos.y + state.playerRotation.y * i;
        double z = state.playerCenterPos.z + state.playerRotation.z * i + Math.sin(state.playerYaw);
        BlockPos pos = new BlockPos((int) x, (int) Math.ceil(y), (int) z);
        // Ищем врагов
        AABB box = new AABB(pos).inflate(i+1);
        for (Entity entity : client.level.getEntitiesOfClass(Entity.class, box, e -> true)) {
            if (!EntityUtils.isAttackable(entity, client.player)) {
                continue;
            }
            if (canHitThrough(client,entity.getBoundingBox().getCenter()).getType() == HitResult.Type.BLOCK) {
                continue;
            }
            if  (!coneCheck(client.player, entity, state.swing)) {
                continue;
            }
            if (!state.attackedEntities.contains(entity)) { // маркер попадания по мобу (1 раз за удар)
                state.attackedEntities.add(entity);
                client.player.crit(entity);
            }
            if (!state.playedEnemySound) { // Делаем звук (не больше 1 раза за удар)
                client.player.playSound(SoundEvents.PLAYER_ATTACK_CRIT);
                state.playedEnemySound = true;
            }
        }
            //Партикл
            client.particleEngine.createParticle(CustomParticles.SWINGR_PARTICLE, x, y, z, 0, 0, 0).scale((float) state.swing);
    }
    private static BlockHitResult canHitThrough(Minecraft client, Vec3 target) {
        BlockHitResult result = client.level.clip(new ClipContext(
                client.player.getBoundingBox().getCenter(),
                target,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                client.player
        ));
        return result;
    }
    private static boolean coneCheck(Player player, Entity entity, double range) {
        Vec3 look = player.getHeadLookAngle().normalize();
        Vec3 worldUp = new Vec3(0, 1.5, 0);
        Vec3 right = worldUp.cross(look);
        if (right.lengthSqr() < 1.0E-6)
            return false;
        right = right.normalize();
        Vec3 up = look.cross(right).normalize();
        Vec3 target = entity.getBoundingBox().getCenter()
                .subtract(player.getBoundingBox().getCenter());
        double depth = target.dot(up);
        if (Math.abs(depth) > 1.5)
            return false;
        double forward = target.dot(look);
        double side = Math.abs(target.dot(right));
        if (forward < 0.0)
            return false;
        if (forward * forward + side * side > range * range)
            return false;
        double maxSide = forward;
        return side <= maxSide;
    }
    private static Vec3 findSharedEdgePoint(
            BlockHitResult previous,
            BlockHitResult current
    ) {
        Direction oldFace = previous.getDirection();
        Direction newFace = current.getDirection();

        int oldAxis = axisIndex(oldFace.getAxis());
        int newAxis = axisIndex(newFace.getAxis());

        if (oldAxis == newAxis) {
            return null;
        }

        int edgeAxis = 3 - oldAxis - newAxis;

        BlockPos oldPos = previous.getBlockPos();
        BlockPos newPos = current.getBlockPos();

        Vec3 oldPoint = previous.getLocation();
        Vec3 newPoint = current.getLocation();

        double oldPlane = coord(oldPoint, oldAxis);
        double newPlane = coord(newPoint, newAxis);

        if (!within(
                oldPlane,
                coord(newPos, oldAxis),
                coord(newPos, oldAxis) + 1
        )) {
            return null;
        }

        if (!within(
                newPlane,
                coord(oldPos, newAxis),
                coord(oldPos, newAxis) + 1
        )) {
            return null;
        }

        double low = Math.max(
                coord(oldPos, edgeAxis),
                coord(newPos, edgeAxis)
        );

        double high = Math.min(
                coord(oldPos, edgeAxis) + 1,
                coord(newPos, edgeAxis) + 1
        );

        if (high - low < 1.0E-4) {
            return null;
        }

        double target = (
                coord(oldPoint, edgeAxis)
                        + coord(newPoint, edgeAxis)
        ) * 0.5;

        double edgeCoord = Math.max(low, Math.min(high, target));

        double[] point = new double[3];
        point[oldAxis] = oldPlane;
        point[newAxis] = newPlane;
        point[edgeAxis] = edgeCoord;

        return new Vec3(point[0], point[1], point[2]);
    }

    private static boolean hasSurfaceBetween(
            Minecraft client,
            Vec3 from,
            Vec3 to,
            Direction face
    ) {
        if (client.level == null) {
            return false;
        }

        double distance = from.distanceTo(to);
        int steps = Math.max(1, (int) Math.ceil(distance / 0.05));

        Vec3 normal = face.getUnitVec3();

        for (int n = 1; n < steps; n++) {
            Vec3 point = from.lerp(to, (double) n / steps);
            Vec3 inside = point.subtract(normal.scale(0.03));

            BlockPos pos = BlockPos.containing(
                    inside.x,
                    inside.y,
                    inside.z
            );

            if (!client.level.getBlockState(pos)
                    .isFaceSturdy(client.level, pos, face)) {
                return false;
            }
        }

        return true;
    }

    private static boolean within(
            double value,
            double min,
            double max
    ) {
        return value >= min - 1.0E-4
                && value <= max + 1.0E-4;
    }

    private static int axisIndex(Direction.Axis axis) {
        return switch (axis) {
            case X -> 0;
            case Y -> 1;
            case Z -> 2;
        };
    }

    private static double coord(BlockPos pos, int axis) {
        return switch (axis) {
            case 0 -> pos.getX();
            case 1 -> pos.getY();
            default -> pos.getZ();
        };
    }

    private static double coord(Vec3 pos, int axis) {
        return switch (axis) {
            case 0 -> pos.x;
            case 1 -> pos.y;
            default -> pos.z;
        };
    }
    private static void addMarkSegment(
            Vec3 from,
            Vec3 to,
            BlockPos blockPos,
            Direction face,
            float width,
            Vec3 startSide,
            Vec3 endSide,
            Vec3 startOffset,
            Vec3 endOffset
    ) {
        Vec3 line = to.subtract(from);
        double distance = line.length();

        if (distance < 1.0E-5) {
            return;
        }

        int count = Math.max(
                1,
                (int) Math.ceil(distance / Math.max(0.01, width))
        );

        Vec3 normal = face.getUnitVec3();

        Vec3 baseSide = line.normalize().cross(normal);

        if (baseSide.lengthSqr() < 1.0E-8) {
            return;
        }

        baseSide = baseSide.normalize();

        // Согласуем локальное направление с заданной стороной стыка.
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

        Vec3 offset0 = startOffset != null
                ? startOffset
                : normal.scale(0.002);

        Vec3 offset1 = endOffset != null
                ? endOffset
                : normal.scale(0.002);

        for (int n = 0; n < count; n++) {
            double t0 = (double) n / count;
            double t1 = (double) (n + 1) / count;

            Vec3 a = from.lerp(to, t0);
            Vec3 b = from.lerp(to, t1);

            Vec3 sideA = side0.lerp(side1, t0);

            if (sideA.lengthSqr() < 1.0E-8) {
                sideA = baseSide;
            }

            sideA = sideA.normalize().scale(width * 0.5);

            Vec3 sideB = side0.lerp(side1, t1);

            if (sideB.lengthSqr() < 1.0E-8) {
                sideB = baseSide;
            }

            sideB = sideB.normalize().scale(width * 0.5);

            Vec3 offA = offset0.lerp(offset1, t0);
            Vec3 offB = offset0.lerp(offset1, t1);

            Vec3 p0 = a.add(sideA).add(offA);
            Vec3 p1 = a.subtract(sideA).add(offA);
            Vec3 p2 = b.subtract(sideB).add(offB);
            Vec3 p3 = b.add(sideB).add(offB);

            SlashRenderer.MARKS.add(new SlashMark(
                    p0,
                    p1,
                    p2,
                    p3,
                    blockPos,
                    face,
                    0,
                    8000
            ));
        }
    }
}
