package dev.astra;

import com.mojang.blaze3d.platform.InputConstants;
import dev.astra.ui.Hud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Astra implements ClientModInitializer {
    public static KeyMapping menu;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("astra", "main"));
        menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astra.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("astra", "bars"), (ctx, tracker) -> Hud.bars(ctx));
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("astra", "lowhp"), (ctx, tracker) -> Hud.lowHp(ctx));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astra", "hud"), (ctx, tracker) -> Hud.render(ctx, false));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (ctx, tracker) -> {
            if (Modules.on("crosshair")) Hud.crosshair(ctx);
            else original.render(ctx, tracker);
        });
        Particles.init();
        WorldRender.init();
        Features.init();
        DiscordRpc.start();
    }
}
