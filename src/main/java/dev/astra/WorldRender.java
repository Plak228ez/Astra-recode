package dev.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

/** Block Overlay и HitBox Customizer: свои цвета, заливка, контур и эффекты. */
public class WorldRender {
    public static void init() {
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, state) -> !Modules.on("blockoverlay"));
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(WorldRender::render);
    }

    /** Цвет вершины с учётом эффекта: 1 пульс, 2 радуга, 3 градиент по высоте, 4 волна. */
    private static int vertexColor(int effect, int rgb, int alphaPct, double yFrac, double x, double z) {
        double t = System.currentTimeMillis() / 1000.0;
        double alpha = alphaPct / 100.0;
        int col = rgb & 0xFFFFFF;
        switch (effect) {
            case 1 -> alpha *= 0.55 + 0.45 * Math.sin(t * 3);
            case 2 -> col = java.awt.Color.HSBtoRGB((float) ((t * 0.25) % 1.0), 0.6f, 1f) & 0xFFFFFF;
            case 3 -> col = java.awt.Color.HSBtoRGB((float) ((t * 0.15 + yFrac * 0.35) % 1.0), 0.6f, 1f) & 0xFFFFFF;
            case 4 -> alpha *= 0.5 + 0.5 * Math.sin(t * 4 + (x + z) * 3);
            default -> { }
        }
        int a = (int) Math.max(0, Math.min(255, alpha * 255));
        return (a << 24) | col;
    }

    private static void box(PoseStack pose, VertexConsumer vc, AABB b, int effect, int rgb, int alphaPct) {
        Matrix4f m = pose.last().pose();
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ, x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
        float[][] v = {
                {x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
                {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1},
                {x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1},
                {x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0},
                {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1},
                {x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}};
        double h = Math.max(1e-6, b.maxY - b.minY);
        for (float[] p : v) vc.addVertex(m, p[0], p[1], p[2]).setColor(vertexColor(effect, rgb, alphaPct, (p[1] - b.minY) / h, p[0], p[2]));
    }

    private static void edges(PoseStack pose, VertexConsumer vc, AABB b, double t, int effect, int rgb) {
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        int e = effect == 3 ? 2 : effect;
        for (double y : ys) for (double z : zs) box(pose, vc, new AABB(b.minX - t, y - t, z - t, b.maxX + t, y + t, z + t), e, rgb, 100);
        for (double x : xs) for (double z : zs) box(pose, vc, new AABB(x - t, b.minY - t, z - t, x + t, b.maxY + t, z + t), e, rgb, 100);
        for (double x : xs) for (double y : ys) box(pose, vc, new AABB(x - t, y - t, b.minZ - t, x + t, y + t, b.maxZ + t), e, rgb, 100);
    }

    private static void draw(PoseStack pose, VertexConsumer vc, AABB b, String id) {
        int rgb = Config.color(id), effect = Modules.i(id, "effect");
        if (Modules.b(id, "fill")) box(pose, vc, b, effect, rgb, Modules.i(id, "alpha"));
        if (Modules.b(id, "outline")) edges(pose, vc, b.inflate(0.0005), Modules.i(id, "line") * 0.004, effect, rgb);
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        boolean block = Modules.on("blockoverlay"), hit = Modules.on("hitbox");
        if (!block && !hit) return;
        Vec3 cam = ctx.worldState().cameraRenderState.pos;
        PoseStack pose = ctx.matrices();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer vc = ctx.consumers().getBuffer(RenderTypes.debugFilledBox());
        if (block && mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bhr.getBlockPos();
            VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
            if (!shape.isEmpty()) draw(pose, vc, shape.bounds().move(pos).inflate(0.006), "blockoverlay");
        }
        if (hit) {
            float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            boolean playersOnly = Modules.b("hitbox", "players");
            for (Entity e : mc.level.getEntities((Entity) null, mc.player.getBoundingBox().inflate(64), x -> true)) {
                if (e == mc.player || (playersOnly && !(e instanceof Player))) continue;
                Vec3 d = e.getPosition(pt).subtract(e.position());
                draw(pose, vc, e.getBoundingBox().move(d), "hitbox");
            }
        }
        pose.popPose();
    }
}
