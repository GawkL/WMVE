package ru.tempelstudio.WMVE.custom.Events;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import ru.tempelstudio.WMVE.custom.Debug.Debug;
import ru.tempelstudio.WMVE.custom.Render.SlashRenderer;
import ru.tempelstudio.WMVE.custom.particles.SlashSequence;
import ru.tempelstudio.WMVE.custom.Utils.EntityUtils;
import ru.tempelstudio.WMVE.custom.data.ClientState;
import ru.tempelstudio.WMVE.custom.particles.CustomParticles;
import ru.tempelstudio.WMVE.custom.particles.SlashMark;
import ru.tempelstudio.WMVE.custom.particles.ParticleMath;

public class GenParticle {

    public static void particlegen(Minecraft client, ClientState state) {
        if (client == null || client.level == null || client.player == null) {
            return;
        }

        double i = state.swing;

        if (i <= 0) {
            return;
        }

        // Расчёт марок на поверхности блоков
        double angleStep = i / 10.0;

        BlockHitResult previous = null;
        float previousSize = 0;
        Vec3 previousSide = null;

        SlashSequence sequence = new SlashSequence();

        for (double b = -i; b <= i; b += angleStep) {
            Vec3 target = ParticleMath.swingPoint(state, b);

            BlockHitResult result = canHitThrough(client, target);

            if (result.getType() != HitResult.Type.BLOCK) {
                continue;
            }

            Vec3 current = result.getLocation();
            Direction face = result.getDirection();

            float size = ParticleMath.markSize(
                    current,
                    state.playerCenterPos
            );

            if (previous == null) {
                previous = result;
                previousSize = size;
                continue;
            }

            Vec3 previousPoint = previous.getLocation();
            Direction oldFace = previous.getDirection();

            float width = (previousSize + size) * 1f;

            if (oldFace == face) {
                boolean samePlane = ParticleMath.samePlane(
                        previousPoint,
                        current,
                        face
                );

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
                        && Debug.doSlashMarksSpawn()
                        && hasSurfaceBetween(
                        client,
                        previousPoint,
                        current,
                        face
                )) {

                    addMarkSegment(
                            sequence,
                            previousPoint,
                            current,
                            result.getBlockPos(),
                            face,
                            width,
                            previousSide,
                            endSide
                    );

                    previousSide = endSide;
                } else {
                    previousSide = null;
                }
            } else {
                if (hasSurfaceBetween(client, previousPoint, current,face)) {
                    Vec3 connectionPoint = ParticleMath.findConncectionPoint(previousPoint,current);
                }
                // Начинаем новый участок на другой грани
                previousSide = null;
            }

            previous = result;
            previousSize = size;
        }
        if (!sequence.getMarks().isEmpty()) {
            SlashRenderer.SEQUENCES.add(sequence);
        }

        // Расчёт места спавна партикла
        i = state.swing / 2.0;

        Vec3 spawnPos = ParticleMath.slashParticleSpawnPoint(state, i, true);

        double x = spawnPos.x;
        double y = spawnPos.y;
        double z = spawnPos.z;

        BlockPos pos = new BlockPos(
                (int) x,
                (int) Math.ceil(y),
                (int) z
        );

        // Поиск атакуемых сущностей
        AABB box = new AABB(pos).inflate(i + 1);

        for (Entity entity : client.level.getEntitiesOfClass(
                Entity.class,
                box,
                e -> true
        )) {
            if (!EntityUtils.isAttackable(entity, client.player)) {
                continue;
            }

            if (canHitThrough(
                    client,
                    entity.getBoundingBox().getCenter()
            ).getType() == HitResult.Type.BLOCK) {
                continue;
            }

            if (!ParticleMath.coneCheck(
                    client.player.getHeadLookAngle(),
                    client.player.getBoundingBox().getCenter(),
                    entity.getBoundingBox().getCenter(),
                    state.swing
            )) {
                continue;
            }

            // Маркер попадания по мобу — один раз за удар
            if (!state.attackedEntities.contains(entity)) {
                state.attackedEntities.add(entity);
                client.player.crit(entity);
            }

            // Звук — не больше одного раза за удар
            if (!state.playedEnemySound) {
                client.player.playSound(SoundEvents.PLAYER_ATTACK_CRIT);
                state.playedEnemySound = true;
            }
        }

        // Создание партикла
        client.particleEngine.createParticle(
                CustomParticles.SWINGR_PARTICLE,
                x,
                y,
                z,
                0,
                0,
                0
        ).scale((float) state.swing);
    }

    //Проверяет, попадает ли луч в блок.
    private static BlockHitResult canHitThrough(
            Minecraft client,
            Vec3 target
    ) {
        Vec3 start = client.player.getBoundingBox().getCenter();

        return client.level.clip(new ClipContext(
                start,
                target,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                client.player
        ));
    }

    // Проверяет, есть ли непрерывная поверхность между двумя точками.
    private static boolean hasSurfaceBetween(
            Minecraft client,
            Vec3 from,
            Vec3 to,
            Direction face
    ) {
        Vec3 normal = face.getUnitVec3();
        double distance = from.distanceTo(to);

        int steps = Math.max(
                1,
                (int) Math.ceil(distance / 0.05)
        );

        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;

            Vec3 point = from.lerp(to, t)
                    .subtract(normal.scale(0.03));

            BlockPos pos = BlockPos.containing(point);

            if (!client.level.getBlockState(pos).isFaceSturdy(
                    client.level,
                    pos,
                    face
            )) {
                return false;
            }
        }

        return true;
    }

    /**
     * Создаёт марки на основе рассчитанной геометрии.
     * Геометрию четырёх вершин рассчитывает ParticleMath.
     */
    private static void addMarkSegment(
            SlashSequence sequence,
            Vec3 from,
            Vec3 to,
            BlockPos blockPos,
            Direction face,
            float width,
            Vec3 startSide,
            Vec3 endSide
    ) {

        for (Vec3[] quad : ParticleMath.calculateMarkQuads(
                from,
                to,
                face,
                width,
                startSide,
                endSide
        )) {
            sequence.add(new SlashMark(
                    quad[0],
                    quad[1],
                    quad[2],
                    quad[3],
                    blockPos,
                    face,
                    0,
                    640,
                    0
            ));
        }
    }
}