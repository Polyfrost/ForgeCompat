package net.minecraftforge.client;

import net.minecraft.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.render.model.block.BakedModel;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.resource.model.ModelTransformations;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

public class ForgeHooksClient {
    public static BakedModel handleCameraTransforms(BakedModel model, ModelTransformations.Type type) {
        model.getTransformations().apply(type);
        return model;
    }

    public static void orientBedCamera(BlockGetter world, BlockPos pos, BlockState state, Entity entity) {
        if (state.getBlock() instanceof BedBlock) {
            GlStateManager.rotatef(state.get(BedBlock.FACING).getIdHorizontal() * 90, 0.0F, 1.0F, 0.0F);
        }
    }

    public static void renderTileItem(Item item, int metadata) {
    }

    public static void drawScreen(Screen screen, int mouseX, int mouseY, float partialTicks) {
        screen.render(mouseX, mouseY, partialTicks);
    }

    public static boolean renderFirstPersonHand(LevelRenderer context, float partialTicks, int renderPass) {
        return MinecraftForge.EVENT_BUS.hasListeners(RenderHandEvent.class)
                && MinecraftForge.EVENT_BUS.post(new RenderHandEvent(context, partialTicks, renderPass));
    }

    public static void dispatchRenderLast(LevelRenderer context, float partialTicks) {
        if (MinecraftForge.EVENT_BUS.hasListeners(RenderWorldLastEvent.class))
            MinecraftForge.EVENT_BUS.post(new RenderWorldLastEvent(context, partialTicks));
    }

    public static void fillNormal(int[] faceData, Direction facing) {
        float x1 = Float.intBitsToFloat(faceData[3 * 7]) - Float.intBitsToFloat(faceData[7]);
        float y1 = Float.intBitsToFloat(faceData[3 * 7 + 1]) - Float.intBitsToFloat(faceData[7 + 1]);
        float z1 = Float.intBitsToFloat(faceData[3 * 7 + 2]) - Float.intBitsToFloat(faceData[7 + 2]);
        float x2 = Float.intBitsToFloat(faceData[2 * 7]) - Float.intBitsToFloat(faceData[0]);
        float y2 = Float.intBitsToFloat(faceData[2 * 7 + 1]) - Float.intBitsToFloat(faceData[1]);
        float z2 = Float.intBitsToFloat(faceData[2 * 7 + 2]) - Float.intBitsToFloat(faceData[2]);
        float nx = y2 * z1 - z2 * y1;
        float ny = z2 * x1 - x2 * z1;
        float nz = x2 * y1 - y2 * x1;
        float scale = (float) (1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz));
        int x = ((byte) (nx * scale * 127)) & 0xFF;
        int y = ((byte) (ny * scale * 127)) & 0xFF;
        int z = ((byte) (nz * scale * 127)) & 0xFF;
        for (int i = 0; i < 4; i++) {
            faceData[i * 7 + 6] = x | (y << 0x08) | (z << 0x10);
        }
    }
}
