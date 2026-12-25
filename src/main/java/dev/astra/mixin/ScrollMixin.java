package dev.astra.mixin;

import dev.astra.Features;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Колёсико мыши меняет уровень Zoom, пока он зажат (хотбар при этом не листается). */
@Mixin(MouseHandler.class)
public class ScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void astra$scroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (Features.zoomScroll(yOffset)) ci.cancel();
    }
}
