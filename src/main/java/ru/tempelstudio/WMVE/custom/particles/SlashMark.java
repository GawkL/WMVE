package ru.tempelstudio.WMVE.custom.particles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public record SlashMark(
        Vec3 p0,
        Vec3 p1,
        Vec3 p2,
        Vec3 p3,
        BlockPos blockPos,
        Direction face,
        int age,
        int lifetime,
        double progress
) {}
