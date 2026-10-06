package ru.tempelstudio.WMVE.custom.particles;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public record SlashMark(
        Vec3 from,
        Vec3 to,
        BlockPos blockPos,
        Direction face,
        float width,
        int age,
        int lifetime
) {}
