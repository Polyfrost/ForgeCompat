package org.polyfrost.forgecompat

import net.minecraft.world.entity.Entity
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType.methodType

object RavenHooks {
    private val TEXT: MethodHandle?
    private val SAFE_WALK: MethodHandle?
    private val SLOWDOWN: MethodHandle?
    private val KNOCKBACK: MethodHandle?
    private val PICK: MethodHandle?
    private val PRESENT: Boolean

    @Volatile
    private var ready = false

    init {
        val hooks = find("keystrokesmod.tweaker.ASMEventHandler", "getUnformattedTextForChat", "onEntityMove", "onLivingUpdate", "onAttackTargetEntityWithCurrentItem", "onTick")
            ?: find("keystrokesmod.tw.ev", "r", "edg", "sl", "sl2", "gmo")
        PRESENT = hooks != null
        TEXT = hooks?.get(0)
        SAFE_WALK = hooks?.get(1)
        SLOWDOWN = hooks?.get(2)
        KNOCKBACK = hooks?.get(3)
        PICK = hooks?.get(4)
    }

    @JvmStatic
    fun modsInitialized() {
        ready = PRESENT
    }

    @JvmStatic
    fun active(): Boolean = ready

    private fun find(owner: String, text: String, safeWalk: String, slowdown: String, knockback: String, pick: String): Array<MethodHandle>? {
        val handler = try {
            Class.forName(owner, false, RavenHooks::class.java.classLoader)
        } catch (_: ClassNotFoundException) {
            return null
        }
        val lookup = MethodHandles.publicLookup()
        val void = Void.TYPE
        val entity = Entity::class.java
        try {
            return arrayOf(
                lookup.findStatic(handler, text, methodType(String::class.java, String::class.java)),
                lookup.findStatic(handler, safeWalk, methodType(Boolean::class.javaPrimitiveType, entity)),
                lookup.findStatic(handler, slowdown, methodType(void)),
                lookup.findStatic(handler, knockback, methodType(void, entity)),
                lookup.findStatic(handler, pick, methodType(void)),
            )
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Unsupported Raven version, $owner is missing a hook", e)
        }
    }

    @JvmStatic
    fun text(text: String?): String? {
        if (!ready || TEXT == null) return text
        try {
            return TEXT.invokeExact(text) as String?
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic
    fun safeWalk(entity: Entity): Boolean {
        try {
            return SAFE_WALK != null && SAFE_WALK.invokeExact(entity) as Boolean
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic
    fun slowdown() {
        try {
            SLOWDOWN?.invokeExact()
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic
    fun knockback(target: Entity) {
        try {
            KNOCKBACK?.invokeExact(target)
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic
    fun pick() {
        try {
            PICK?.invokeExact()
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }
}
