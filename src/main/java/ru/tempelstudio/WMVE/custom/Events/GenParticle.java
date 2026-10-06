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

import static ru.tempelstudio.WMVE.custom.Render.SlashRenderer.MARKS;
import static ru.tempelstudio.WMVE.custom.Render.SlashRenderer.getSlashRotation;

public class GenParticle {

    public static void particlegen(Minecraft client, ClientState state) {
        if (client == null || client.player == null) return;
// Расчёт марок
        double i = state.swing;
        BlockHitResult previous = null;
        float previousSize = 0;

        for (double b = -state.swing; b <= state.swing; b += state.swing / 10) {
            double angle = (b / state.swing) * (Math.PI / 4.0);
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

            BlockHitResult result = canHitThrough(client, new Vec3(x, y, z));
            if (result.getType() != HitResult.Type.BLOCK) continue;

            Vec3 current = result.getLocation();
            Direction face = result.getDirection();

            float size = (float)((3 + current.distanceTo(state.playerCenterPos)) * 0.02f);

            if (previous == null) {
                previous = result;
                previousSize = size;
                continue;
            }

            Vec3 from = previous.getLocation();
            Direction oldFace = previous.getDirection();

            if (oldFace == face) {
                Vec3 dir = current.subtract(from);
                double distance = dir.length();

                if (distance > 1.0E-5) {
                    dir = dir.normalize();

                    double spacing = Math.max(0.01, (previousSize + size) * 0.5);
                    int count = Math.max(1, (int)Math.ceil(distance / spacing));

                    for (int n = 0; n < count; n++) {
                        double t0 = (double)n / count;
                        double t1 = (double)(n + 1) / count;

                        Vec3 a = from.lerp(current, t0);
                        Vec3 c = from.lerp(current, t1);

                        Vec3 normalOffset = Vec3.atLowerCornerOf(face.getUnitVec3i())
                                .scale(0.002 + 0.00001 * (SlashRenderer.MARKS.size() + 1));

                        a = a.add(normalOffset);
                        c = c.add(normalOffset);

                        SlashRenderer.MARKS.add(new SlashMark(
                                a,
                                c,
                                result.getBlockPos(),
                                face,
                                size,
                                0,
                                80
                        ));
                    }
                }
            } else if (oldFace.getAxis() != face.getAxis()
                    && previous.getBlockPos().equals(result.getBlockPos())) {

                BlockPos bp = previous.getBlockPos();

                double minX = bp.getX();
                double minY = bp.getY();
                double minZ = bp.getZ();

                double maxX = minX + 1;
                double maxY = minY + 1;
                double maxZ = minZ + 1;

                double ex = (from.x + current.x) * 0.5;
                double ey = (from.y + current.y) * 0.5;
                double ez = (from.z + current.z) * 0.5;

                double oldPlane = switch (oldFace) {
                    case WEST -> minX;
                    case EAST -> maxX;
                    case DOWN -> minY;
                    case UP -> maxY;
                    case NORTH -> minZ;
                    case SOUTH -> maxZ;
                };

                double newPlane = switch (face) {
                    case WEST -> minX;
                    case EAST -> maxX;
                    case DOWN -> minY;
                    case UP -> maxY;
                    case NORTH -> minZ;
                    case SOUTH -> maxZ;
                };

                if (oldFace.getAxis() == Direction.Axis.X) ex = oldPlane;
                if (oldFace.getAxis() == Direction.Axis.Y) ey = oldPlane;
                if (oldFace.getAxis() == Direction.Axis.Z) ez = oldPlane;

                if (face.getAxis() == Direction.Axis.X) ex = newPlane;
                if (face.getAxis() == Direction.Axis.Y) ey = newPlane;
                if (face.getAxis() == Direction.Axis.Z) ez = newPlane;

                if (oldFace.getAxis() == Direction.Axis.X || face.getAxis() == Direction.Axis.X)
                    ex = Mth.clamp(ex, minX, maxX);

                if (oldFace.getAxis() == Direction.Axis.Y || face.getAxis() == Direction.Axis.Y)
                    ey = Mth.clamp(ey, minY, maxY);

                if (oldFace.getAxis() == Direction.Axis.Z || face.getAxis() == Direction.Axis.Z)
                    ez = Mth.clamp(ez, minZ, maxZ);

                Vec3 edge = new Vec3(ex, ey, ez);

                Vec3 oldOffset = Vec3.atLowerCornerOf(oldFace.getUnitVec3i())
                        .scale(0.002 + 0.0001 * (SlashRenderer.MARKS.size() + 1));

                Vec3 newOffset = Vec3.atLowerCornerOf(face.getUnitVec3i())
                        .scale(0.002 + 0.0001 * (SlashRenderer.MARKS.size() + 1));

                Vec3 oldEnd = edge.add(oldOffset);
                Vec3 newStart = edge.add(newOffset);

                double oldLength = from.distanceTo(oldEnd);
                double newLength = newStart.distanceTo(current);

                if (oldLength > 1.0E-5) {
                    SlashRenderer.MARKS.add(new SlashMark(
                            from.add(oldOffset),
                            oldEnd,
                            previous.getBlockPos(),
                            oldFace,
                            previousSize,
                            0,
                            80
                    ));
                }

                if (newLength > 1.0E-5) {
                    SlashRenderer.MARKS.add(new SlashMark(
                            newStart,
                            current.add(newOffset),
                            result.getBlockPos(),
                            face,
                            size,
                            0,
                            80
                    ));
                }
            } else {
                Vec3 offset = Vec3.atLowerCornerOf(face.getUnitVec3i())
                        .scale(0.002 + 0.0001 * (SlashRenderer.MARKS.size() + 1));

                SlashRenderer.MARKS.add(new SlashMark(
                        current.add(offset),
                        current.add(offset),
                        result.getBlockPos(),
                        face,
                        size,
                        0,
                        80
                ));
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

}
