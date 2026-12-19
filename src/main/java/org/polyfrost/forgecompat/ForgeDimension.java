package org.polyfrost.forgecompat;

import net.minecraftforge.client.IRenderHandler;

// injected into Dimension by the class tweaker; the defaults only satisfy javac, as DimensionMixin implements them
public interface ForgeDimension {
    default IRenderHandler getSkyRenderer() {
        throw new UnsupportedOperationException();
    }

    default IRenderHandler getCloudRenderer() {
        throw new UnsupportedOperationException();
    }

    default IRenderHandler getWeatherRenderer() {
        throw new UnsupportedOperationException();
    }
}
