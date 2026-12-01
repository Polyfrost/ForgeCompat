package net.minecraftforge.client.model.pipeline;

import net.minecraft.client.render.model.block.BakedQuad;
import net.minecraft.client.render.vertex.BufferBuilder;

public class LightUtil {
    public static void renderQuadColor(BufferBuilder buffer, BakedQuad quad, int color) {
        buffer.vertices(quad.getVertices());
        buffer.setQuadColor(color);
        if (buffer.getFormat().hasNormal()) putQuadNormal(buffer, quad.getVertices());
    }

    private static void putQuadNormal(BufferBuilder buffer, int[] data) {
        int stride = data.length / 4;
        float x0 = Float.intBitsToFloat(data[0]), y0 = Float.intBitsToFloat(data[1]), z0 = Float.intBitsToFloat(data[2]);
        float ax = Float.intBitsToFloat(data[stride * 2]) - x0;
        float ay = Float.intBitsToFloat(data[stride * 2 + 1]) - y0;
        float az = Float.intBitsToFloat(data[stride * 2 + 2]) - z0;
        float bx = Float.intBitsToFloat(data[stride * 3]) - Float.intBitsToFloat(data[stride]);
        float by = Float.intBitsToFloat(data[stride * 3 + 1]) - Float.intBitsToFloat(data[stride + 1]);
        float bz = Float.intBitsToFloat(data[stride * 3 + 2]) - Float.intBitsToFloat(data[stride + 2]);
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length == 0) return;
        buffer.postNormal(nx / length, ny / length, nz / length);
    }
}
