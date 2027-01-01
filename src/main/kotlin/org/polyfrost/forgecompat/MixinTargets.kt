package org.polyfrost.forgecompat

import java.util.regex.Matcher
import java.util.regex.Pattern

internal object MixinTargets {
    private val DESC_CLASS = Pattern.compile("L([\\w/$]+);")
    private val SRG_NAME = Pattern.compile("\\b(?:func|field)_\\d+_[a-zA-Z]+_?\\b")
    private const val TYPE = "\\[*(?:[BCDFIJSZ]|L[\\w/$]+;)"
    private val SRG_REFERENCE = Pattern.compile("((?:L[\\w/$]+;)?(?:func|field)_\\d+_\\w+)([*+]|\\{[\\d,]*})?(\\((?:$TYPE)*\\)(?:V|$TYPE)|:$TYPE)?")
    private const val FORGE_DRAW_SCREEN = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V"
    private const val FORGE_FONT_COLOR = "Lnet/minecraft/client/gui/FontRenderer;setColor(FFFF)V"
    private const val FORGE_ITEM_STACK = "<init>(Lnet/minecraft/item/Item;IILnet/minecraft/nbt/NBTTagCompound;)V"

    fun map(target: String, mixin: String, mappings: Mappings): String = when {
        // the vanilla call stays in place so Fabric mixins can target it, see GameRendererMixin
        target == FORGE_DRAW_SCREEN -> "L${mappings.mcpToRuntime("net/minecraft/client/gui/GuiScreen")};${mappings.srgToRuntime("func_73863_a")}(IIF)V"

        target == FORGE_FONT_COLOR -> "L${mappings.mcpToRuntime("net/minecraft/client/renderer/GlStateManager")};${mappings.srgToRuntime("func_179131_c")}(FFFF)V"

        target == FORGE_ITEM_STACK -> "<init>(L${mappings.mcpToRuntime("net/minecraft/item/Item")};II)V"

        target !in mappings.refmapKeys && SRG_REFERENCE.matcher(target).matches() -> mapSrgReference(target, mixin, mappings)

        target.contains("net/minecraftforge/") || (target.contains("net/minecraft/") && target !in mappings.refmapKeys) -> mapMcpNames(target, mappings)

        else -> target
    }

    private fun mapSrgReference(target: String, mixin: String, mappings: Mappings): String {
        val reference = SRG_REFERENCE.matcher(target).apply { matches() }
        val quantifier = reference.group(2).orEmpty()
        val desc = reference.group(3).orEmpty()
        val mapped = mapMcpNames(mappings.mapReference(reference.group(1) + desc, mixin), mappings)
        val nameEnd = mapped.indexOfAny(charArrayOf('(', ':')).takeIf { it >= 0 } ?: mapped.length
        return mapped.substring(0, nameEnd) + quantifier + mapped.substring(nameEnd)
    }

    // targets on Forge-added members are left out of refmaps, so their MCP class names are mapped here
    private fun mapMcpNames(target: String, mappings: Mappings): String {
        val classes = DESC_CLASS.matcher(target).replaceAll { Matcher.quoteReplacement("L${mappings.mcpToRuntime(it.group(1)) ?: it.group(1)};") }
        return SRG_NAME.matcher(classes).replaceAll { Matcher.quoteReplacement(mappings.srgToRuntime(it.group()) ?: it.group()) }
    }
}
