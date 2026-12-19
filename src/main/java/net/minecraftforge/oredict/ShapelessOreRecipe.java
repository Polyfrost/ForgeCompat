package net.minecraftforge.oredict;

import net.minecraft.crafting.recipe.Recipe;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;

public class ShapelessOreRecipe implements Recipe {
    protected ItemStack output;
    protected ArrayList<Object> input;

    @SuppressWarnings("NonApiType") // Forge API signature that Forge mods link against
    public ShapelessOreRecipe(ItemStack output, ArrayList<Object> input) {
        this.output = output;
        this.input = input;
    }

    @SuppressWarnings("NonApiType") // Forge API signature that Forge mods link against
    public ArrayList<Object> getInput() {
        return input;
    }

    @Override
    public boolean matches(CraftingInventory inventory, Level world) {
        return false;
    }

    @Override
    public ItemStack getResult(CraftingInventory inventory) {
        return output == null ? null : output.copy();
    }

    @Override
    public int size() {
        return 0;
    }

    @Override
    public ItemStack getResult() {
        return output;
    }

    @Override
    public ItemStack[] getRemainder(CraftingInventory inventory) {
        return new ItemStack[inventory.getContainerSize()];
    }
}
