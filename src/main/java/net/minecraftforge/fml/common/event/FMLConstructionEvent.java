package net.minecraftforge.fml.common.event;

import net.minecraftforge.fml.common.discovery.ASMDataTable;
import org.polyfrost.forgecompat.ForgeCompat;

public class FMLConstructionEvent extends FMLStateEvent {
    public ASMDataTable getASMHarvestedData() {
        return ForgeCompat.ASM_DATA;
    }
}
