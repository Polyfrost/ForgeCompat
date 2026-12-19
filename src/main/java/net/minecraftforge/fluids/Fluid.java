package net.minecraftforge.fluids;

import net.minecraft.world.level.block.Block;
import net.minecraft.locale.I18n;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

public class Fluid {
    protected final String fluidName;
    protected final ResourceLocation still;
    protected final ResourceLocation flowing;
    protected String unlocalizedName;
    protected Block block;
    protected int color = 0xFFFFFFFF;

    public Fluid(String fluidName, ResourceLocation still, ResourceLocation flowing) {
        this.fluidName = fluidName.toLowerCase(Locale.ENGLISH);
        this.unlocalizedName = fluidName;
        this.still = still;
        this.flowing = flowing;
    }

    public Fluid setBlock(Block block) {
        this.block = block;
        return this;
    }

    public Fluid setUnlocalizedName(String name) {
        this.unlocalizedName = name;
        return this;
    }

    public final String getName() {
        return fluidName;
    }

    public final Block getBlock() {
        return block;
    }

    public String getLocalizedName(FluidStack stack) {
        String key = getUnlocalizedName();
        return key == null ? "" : I18n.translate(key);
    }

    public String getUnlocalizedName() {
        return "fluid." + unlocalizedName;
    }

    public ResourceLocation getStill() {
        return still;
    }

    public ResourceLocation getFlowing() {
        return flowing;
    }

    public int getColor() {
        return color;
    }

    public int getColor(FluidStack stack) {
        return getColor();
    }

    public ResourceLocation getStill(FluidStack stack) {
        return getStill();
    }
}
