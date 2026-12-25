package dev.astra;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.client.particle.EndRodParticle;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Собственные частицы ASTRA со своими текстурами (звёзды, сердца, снежинки, искры, круги). */
public class Particles {
    public static final String[] NAMES = {"star", "heart", "snow", "spark", "circle"};
    public static final SimpleParticleType[] TYPES = new SimpleParticleType[NAMES.length];

    public static void init() {
        for (int i = 0; i < NAMES.length; i++) {
            TYPES[i] = FabricParticleTypes.simple();
            Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("astra", NAMES[i]), TYPES[i]);
            ParticleFactoryRegistry.getInstance().register(TYPES[i], EndRodParticle.Provider::new);
        }
    }
}
