package dev.astra.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.astra.Features;
import dev.astra.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rescale: растягивает картинку мира под выбранное соотношение сторон. */
@Mixin(LevelRenderer.class)
public class AspectMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void astra$rescale(GraphicsResourceAllocator allocator, DeltaTracker tracker, boolean outline, Camera camera, Matrix4f view,
                               Matrix4f projection, Matrix4f cullProjection, GpuBufferSlice fog, Vector4f fogColor, boolean sky, CallbackInfo ci) {
        if (!Modules.on("aspect") || Modules.i("aspect", "mode") != 0) return;
        var w = Minecraft.getInstance().getWindow();
        if (w.getHeight() == 0) return;
        float k = (float) (((double) w.getWidth() / w.getHeight()) / Features.aspect());
        projection.m00(projection.m00() * k);
    }
}
