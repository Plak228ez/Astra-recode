package dev.astra.ui;

import dev.astra.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Базовый экран: тёмный фон и опрос мыши (нажатия ловятся через GLFW). */
public abstract class AstraScreen extends Screen {
    protected final long opened = System.currentTimeMillis();
    protected boolean clickL, clickR, heldL, heldR, prevL, prevR;

    protected AstraScreen(String title) {
        super(Component.literal(title));
        long w = Minecraft.getInstance().getWindow().handle();
        prevL = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        prevR = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
    }

    protected void poll() {
        long w = minecraft.getWindow().handle();
        boolean l = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        clickL = l && !prevL; clickR = r && !prevR; heldL = l; heldR = r; prevL = l; prevR = r;
    }

    protected Button btn(String label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).pos(x, y).size(w, 20).build());
    }

    protected float anim() {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 350f);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xF0090B10, 0xF0000000);
        g.fill(0, height - 2, (int) (width * anim()), height, Config.accent());
    }
}
