package org.polyfrost.forgecompat

import net.fabricmc.loader.api.MappingResolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy

class MixinTargetsTest {
    @Test
    fun `srg names are mapped without a refmap`() {
        assertEquals("m_63866511(IFJ)V", map("func_175068_a(IFJ)V"))
        assertEquals("f_28396371:L$PLAYER;", map("field_71439_g:Lnet/minecraft/client/entity/EntityPlayerSP;"))
        assertEquals("m_77852500*(L$BLOCK_POS;)V", map("func_180495_p*(Lnet/minecraft/util/BlockPos;)V"))
        assertEquals("m_63866511*", map("func_175068_a*"))
        assertEquals("m_63866511{1,2}(IFJ)V", map(" func_175068_a{1, 2} (IFJ)V "))
    }

    @Test
    fun `a srg name shared by several methods is mapped for the class it belongs to`() {
        assertEquals("m_64176336(L$PACKET_LISTENER;)V", map("func_148833_a(Lnet/minecraft/network/play/INetHandlerPlayClient;)V"))
        assertEquals(
            "L$LIVING_RENDERER;m_91367739(L$LIVING_ENTITY;DDDFF)V",
            map("Lnet/minecraft/client/renderer/entity/RendererLivingEntity;func_76986_a(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V"),
        )
        assertEquals("m_64176336*(L$PACKET_LISTENER;)V", map("func_148833_a*(Lnet/minecraft/network/play/INetHandlerPlayClient;)V"))
    }

    @Test
    fun `a shared srg name without a descriptor is mapped for the class it belongs to`() {
        assertEquals("m_64176336*", map("func_148833_a*"))
        assertEquals("L$VELOCITY_PACKET;m_64176336", map("Lnet/minecraft/network/play/server/S12PacketEntityVelocity;func_148833_a"))
        assertEquals("m_64176336", map(MAPPINGS.toInt.mapValue("func_148833_a") as String))
    }

    @Test
    fun `a MixinExtras expression is not read as a target`() {
        assertEquals("func_999999999_example(1)", map("func_999999999_example(1)"))
    }

    @Test
    fun `targets in the refmap are left for the refmap`() {
        val target = "func_71407_l()V"
        MAPPINGS.refmapKeys.add(target)
        assertEquals(target, map(target))
        assertEquals(" func_71407_l ()V ", map(" func_71407_l ()V "))
    }

    private fun map(target: String) = MixinTargets.map(target, MIXIN, MAPPINGS)

    private companion object {
        const val MIXIN = "mod/VelocityMixin"
        const val PLAYER = "net/minecraft/unmapped/C_57778754"
        const val BLOCK_POS = "net/minecraft/unmapped/C_32594356"
        const val PACKET_LISTENER = "net/minecraft/unmapped/C_23730550"
        val VELOCITY_PACKET get() = MAPPINGS.mcpToRuntime("net/minecraft/network/play/server/S12PacketEntityVelocity")
        const val LIVING_RENDERER = "net/minecraft/unmapped/C_71252617"
        const val LIVING_ENTITY = "net/minecraft/unmapped/C_74425583"

        val MAPPINGS = Mappings(
            Proxy.newProxyInstance(MappingResolver::class.java.classLoader, arrayOf(MappingResolver::class.java)) { _, _, _ -> "intermediary" } as MappingResolver,
        ).apply { mixinTargets[MIXIN] = "net/minecraft/network/play/server/S12PacketEntityVelocity" }
    }
}
