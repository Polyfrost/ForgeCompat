package org.polyfrost.forgecompat

import net.minecraftforge.client.IRenderHandler

// injected into Dimension by the class tweaker; the defaults only satisfy javac, as DimensionMixin implements them
@JvmDefaultWithoutCompatibility
interface ForgeDimension {
    fun getSkyRenderer(): IRenderHandler? = throw UnsupportedOperationException()

    fun getCloudRenderer(): IRenderHandler? = throw UnsupportedOperationException()

    fun getWeatherRenderer(): IRenderHandler? = throw UnsupportedOperationException()
}
