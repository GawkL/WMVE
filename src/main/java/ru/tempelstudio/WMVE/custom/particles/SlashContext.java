package ru.tempelstudio.WMVE.custom.particles;

import net.minecraft.world.phys.Vec3;

public record SlashContext(
        Vec3 playerCenter,
        Vec3 playerRotation,
        double playerYaw,
        double swing
) {}
