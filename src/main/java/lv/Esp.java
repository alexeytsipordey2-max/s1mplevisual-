package lv;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Esp {
    private static final String[] SKULL = {
            "...#######...",
            ".###########.",
            "#############",
            "#############",
            "##...###...##",
            "##...###...##",
            "##...###...##",
            "######.######",
            ".####...####.",
            "..#########..",
            "..#.#.#.#.#..",
            "..#.#.#.#.#..",
            "...#######..."};

    public static void render(WorldRenderContext ctx) {
        LivingEntity e = Main.target;
        if (e == null) return;
        float delta = ctx.tickCounter().getTickDelta(false);
        Vec3d p = e.getLerpedPos(delta).subtract(ctx.camera().getPos());
        float t = (System.currentTimeMillis() % 1_000_000) / 1000f;
        float h = e.getHeight(), w = e.getWidth();
        MatrixStack ms = ctx.matrixStack();

        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        ms.push();
        ms.translate(p.x, p.y, p.z);

        if (Module.SKULL.on) {
            RenderSystem.defaultBlendFunc();
            billboard(ms, ctx, h + 0.75f);
            skull(ms.peek().getPositionMatrix(), e.getHealth(), Module.SKULL);
            ms.pop();
        }

        // свечение
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        if (Module.SOULS.on) souls(ms, ctx, t, h, w, Module.SOULS);
        if (Module.RING.on) ring(ms.peek().getPositionMatrix(), t, h, w, Module.RING);
        if (Module.RHOMB.on) {
            billboard(ms, ctx, h / 2);
            rhombus(ms, t, Module.RHOMB, false);
            ms.pop();
        }
        if (Module.ROUND.on) {
            billboard(ms, ctx, h / 2);
            rhombus(ms, t, Module.ROUND, true);
            ms.pop();
        }

        ms.pop();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void billboard(MatrixStack ms, WorldRenderContext ctx, float y) {
        ms.push();
        ms.translate(0, y, 0);
        ms.multiply(ctx.camera().getRotation());
    }

    private static BufferBuilder quads() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    private static void v(BufferBuilder b, Matrix4f m, float x, float y, float z, int color) {
        b.vertex(m, x, y, z).color(color);
    }

    private static void quad(BufferBuilder b, Matrix4f m, float x, float y, float s, int color) {
        v(b, m, x, y, 0, color);
        v(b, m, x + s, y, 0, color);
        v(b, m, x + s, y + s, 0, color);
        v(b, m, x, y + s, 0, color);
    }

    /** HP <= 15: трещины. HP <= 7: череп расколот на две половины. */
    private static void skull(Matrix4f m, float hp, Module mod) {
        float px = 0.045f * mod.scale;
        boolean cracked = hp <= 15, split = hp <= 7;
        int body = Glass.argb(235, Glass.mix(0xF0F0F0, mod.rgb(), 0.25f));
        int crack = 0xF0301418;
        BufferBuilder b = quads();
        for (int row = 0; row < 13; row++) {
            for (int col = 0; col < 13; col++) {
                if (SKULL[row].charAt(col) != '#') continue;
                int zig = 6 + ((row / 2) % 2 == 0 ? 0 : 1);
                float x = (col - 6.5f) * px, y = (6.5f - row) * px;
                int color = body;
                if (split) {
                    boolean left = col < zig;
                    x += (left ? -1.6f : 1.6f) * px;
                    y += (left ? -0.6f : 0.6f) * px;
                    if (col == zig || col == zig - 1) color = crack;
                } else if (cracked) {
                    boolean main = row < 5 && col == zig + 1;
                    boolean side = (row == 3 && col == 9) || (row == 2 && col == 4);
                    if (main || side) color = crack;
                }
                quad(b, m, x, y, px, color);
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    private static void souls(MatrixStack ms, WorldRenderContext ctx, float t, float h, float w, Module mod) {
        for (int soul = 0; soul < 3; soul++) {
            for (int i = 0; i < 24; i++) {
                float a = t * 2.5f - i * 0.09f + soul * 2.094f;
                float r = w * 0.9f + 0.15f;
                float y = h * 0.5f + (float) Math.sin(a * 1.3f + soul) * h * 0.35f;
                float size = 0.14f * mod.scale * (1 - i / 28f);
                ms.push();
                ms.translate(Math.cos(a) * r, y, Math.sin(a) * r);
                ms.multiply(ctx.camera().getRotation());
                Matrix4f m = ms.peek().getPositionMatrix();
                BufferBuilder b = quads();
                disc(b, m, size, Glass.argb(90 - i * 3, mod.rgb()));
                if (i == 0) disc(b, m, size * 0.45f, 0xE0FFFFFF);
                BufferRenderer.drawWithGlobalProgram(b.end());
                ms.pop();
            }
        }
    }

    private static void disc(BufferBuilder b, Matrix4f m, float r, int color) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, c = (i + 1) * Math.PI / 6;
            v(b, m, 0, 0, 0, color);
            v(b, m, (float) Math.cos(a) * r, (float) Math.sin(a) * r, 0, color & 0xFFFFFF);
            v(b, m, (float) Math.cos(c) * r, (float) Math.sin(c) * r, 0, color & 0xFFFFFF);
            v(b, m, 0, 0, 0, color);
        }
    }

    private static void ring(Matrix4f m, float t, float h, float w, Module mod) {
        float r = (w * 0.85f + 0.1f) * mod.scale;
        float y = (float) (Math.sin(t * 2.2) * 0.5 + 0.5) * h;
        float trail = (float) -Math.cos(t * 2.2) * 0.35f;
        int bright = Glass.argb(220, mod.rgb()), clear = Glass.argb(0, mod.rgb());
        BufferBuilder b = quads();
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI / 32, c = (i + 1) * Math.PI / 32;
            float x1 = (float) Math.cos(a) * r, z1 = (float) Math.sin(a) * r;
            float x2 = (float) Math.cos(c) * r, z2 = (float) Math.sin(c) * r;
            v(b, m, x1, y, z1, bright);
            v(b, m, x2, y, z2, bright);
            v(b, m, x2, y + trail, z2, clear);
            v(b, m, x1, y + trail, z1, clear);
            v(b, m, x1, y - 0.02f, z1, bright);
            v(b, m, x2, y - 0.02f, z2, bright);
            v(b, m, x2, y + 0.02f, z2, bright);
            v(b, m, x1, y + 0.02f, z1, bright);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    /** round = суперэллипс (скруглённый ромб), иначе острый. Крутится туда-обратно. */
    private static void rhombus(MatrixStack ms, float t, Module mod, boolean round) {
        float angle = (float) Math.sin(t * 1.4) * 270;
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(round ? -angle : angle));
        Matrix4f m = ms.peek().getPositionMatrix();
        float size = 0.6f * mod.scale;
        double power = round ? 1.4 : 2.0;
        BufferBuilder b = quads();
        for (int layer = 0; layer < 3; layer++) {
            float thick = 0.02f + layer * 0.035f;
            int color = Glass.argb(layer == 0 ? 240 : 70 / layer, mod.rgb());
            for (int i = 0; i < 80; i++) {
                double a = i * Math.PI / 40, c = (i + 1) * Math.PI / 40;
                edge(b, m, a, size - thick, power, color);
                edge(b, m, a, size + thick, power, color);
                edge(b, m, c, size + thick, power, color);
                edge(b, m, c, size - thick, power, color);
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    private static void edge(BufferBuilder b, Matrix4f m, double a, float r, double power, int color) {
        double c = Math.cos(a), s = Math.sin(a);
        // power = 2 даёт прямые стороны (|x| + |y| = r), меньшее значение округляет
        float x = (float) (Math.signum(c) * Math.pow(Math.abs(c), power)) * r;
        float y = (float) (Math.signum(s) * Math.pow(Math.abs(s), power)) * r;
        v(b, m, x, y, 0, color);
    }
}
