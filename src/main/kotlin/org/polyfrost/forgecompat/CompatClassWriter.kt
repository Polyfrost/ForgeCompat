package org.polyfrost.forgecompat

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter

open class CompatClassWriter : ClassWriter {
    constructor(flags: Int) : super(flags)

    constructor(reader: ClassReader?, flags: Int) : super(reader, flags)

    override fun getCommonSuperClass(type1: String, type2: String): String = ForgeCompat.mappings().commonSuperClass(type1, type2)
}
