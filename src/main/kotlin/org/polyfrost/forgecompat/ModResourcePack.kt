package org.polyfrost.forgecompat

import net.minecraft.client.resource.pack.ZippedResourcePack
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream

class ModResourcePack(file: File) : ZippedResourcePack(file) {
    override fun openResource(name: String): InputStream {
        if (name == META && !super.hasResource(META)) {
            return ByteArrayInputStream("""{"pack":{"description":"Forge mod resources","pack_format":1}}""".toByteArray())
        }
        return super.openResource(name)
    }

    override fun hasResource(name: String): Boolean = name == META || super.hasResource(name)

    private companion object {
        const val META = "pack.mcmeta"
    }
}
