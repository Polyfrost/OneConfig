package org.polyfrost.oneconfig.internal.compat.toggle

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.AnnotationNode
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodNode
import java.io.IOException

/**
 * The mixins in `mixin.compat.toggle` each mod's switch relies on, see ModGates
 *
 * They hook other mods by method name and were written against one build of each. A hook that finds
 * nothing is skipped by Mixin but one whose handler does not fit what it finds (static against
 * instance or the wrong return type) fails the whole target class, so those mixins are left out for
 * the build of the mod that is installed and the mod is then not given a switch
 *
 * Read by the mixin plugin before the game is up, so this has to stay clear of everything but ASM and the
 * Kotlin standard library
 */
object ToggleHooks {
    private val LOGGER = LogManager.getLogger("OneConfig/ModToggles")
    private const val MIXIN_PACKAGE = "org.polyfrost.oneconfig.internal.mixin."
    private const val PREFIX = "compat.toggle.Mixin_Toggle_"
    private const val MODIFY_RETURN_VALUE = "/injector/ModifyReturnValue;"

    /**
     * The key of the hooks every config saved by YACL relies on
     */
    const val YACL: String = "yacl"

    private val HOOKS = LinkedHashMap<String, MutableList<String>>()

    /**
     * Hooks that keep a mask from being written to disk, which have to be in place and not merely fit
     */
    private val GUARDS = setOf("YaclSave", "MidnightSave", "EffectTimerPlusSave", "ShulkerBoxTooltipSave")

    init {
        hook("appleskin", "AppleSkinHud", "AppleSkinTooltip")
        hook("betterhurtcam", "BetterHurtCam")
        hook("blur", "Blur", "BlurAnimation", "MidnightSave", "MidnightLoad")
        hook("bobby", "Bobby")
        hook("controlify", "Controlify")
        hook("detailabreconst", "DetailArmorBar", "DetailArmorBarDurability", "DetailArmorBarInventory", "DetailArmorBarRenderer")
        //? if >= 1.21.1 && < 1.21.10
        //hook("detailabreconst", "DetailArmorBarVanilla")
        hook("effecttimerplus", "EffectTimerPlusSave")
        hook("flashback", "Flashback")
        hook("gammautils", "GammaUtilsGamma", "GammaUtilsGammaManager", "GammaUtilsNightVision", "GammaUtilsNightVisionManager")
        hook("jade", "Jade", "JadeConfigGeneral")
        hook("lambdabettergrass", "LambdaBetterGrassLayer", "LambdaBetterGrassMode")
        hook("lambdynlights", "LambDynamicLights")
        hook("sciophobia", "Sciophobia")
        hook("shulkerboxtooltip", "ShulkerBoxTooltip", "ShulkerBoxTooltipJoin", "ShulkerBoxTooltipSave")
        hook("skinlayers3d", "SkinLayers", "SkinLayersHeads")
        //? if >= 1.21.1
        hook("skinlayers3d", "SkinLayersSkulls")
        hook("status-effect-bars", "StatusEffectBars")
        hook("tooltipscroll", "TooltipScroll")
        hook("viewmodel", "Viewmodel")
        //? if >= 1.21.1
        hook("waveycapes", "WaveyCapes")
        hook("wwaypoints", "WWaypoints", "WWaypointsToasts")
        hook(YACL, "YaclSave")
        hook("yacl-load", "YaclLoad")
        hook("zoomify", "Zoomify")
        //? if >= 1.21.1
        hook("zoomify", "ZoomifySpyglass")
    }

    private fun hook(gate: String, vararg mixins: String) {
        HOOKS.getOrPut(gate) { ArrayList() }.addAll(mixins)
    }

    /**
     * Every toggle mixin of this version, named the way the mixin plugin lists them
     */
    @JvmStatic
    fun mixins(): List<String> {
        return HOOKS.values.flatten().map { PREFIX + it }
    }

    @JvmStatic
    fun isToggleMixin(mixinClassName: String): Boolean = mixinClassName.contains(".compat.toggle.")

    @JvmStatic
    fun has(gate: String): Boolean = HOOKS.containsKey(gate)

    /**
     * Whether any hook of `gate` finds a method of the mod to go onto, without which a mod that
     * is only switched off by its hooks would keep running
     */
    @JvmStatic
    fun lands(gate: String): Boolean {
        for (name in HOOKS[gate].orEmpty()) {
            try {
                val mixin = readClass(MIXIN_PACKAGE + PREFIX + name) ?: continue
                for (targetName in targets(mixin)) {
                    val target = readClass(targetName)
                    if (target != null && hooksAnything(target, mixin)) return true
                }
            } catch (t: Throwable) {
                LOGGER.warn("could not check the toggle hook {}", name, t)
            }
        }
        return false
    }

    @Suppress("UNCHECKED_CAST") // ASM hands annotation values over untyped
    private fun hooksAnything(target: ClassNode, mixin: ClassNode): Boolean {
        for (handler in mixin.methods) {
            for (annotation in handler.visibleAnnotations.orEmpty()) {
                if (!isHook(annotation) || annotation.values == null) continue
                val at = annotation.values.indexOf("method")
                if (at < 0) continue
                for (spec in annotation.values[at + 1] as List<String>) {
                    if (declares(target, spec)) return true
                }
            }
        }
        return false
    }

    /**
     * Whether `mixinClassName` can go onto the build of `targetClassName` that is installed
     */
    @JvmStatic
    fun fits(targetClassName: String, mixinClassName: String): Boolean {
        try {
            val target = readClass(targetClassName)
            val mixin = readClass(mixinClassName)
            if (target == null || mixin == null) return true
            val problem = problem(target, mixin, false) ?: return true
            LOGGER.warn("Not applying {} to {}: {}", mixinClassName, targetClassName, problem)
            return false
        } catch (t: Throwable) {
            LOGGER.warn("could not check {} against {}, skipping it", mixinClassName, targetClassName, t)
            return false
        }
    }

    /**
     * What keeps the hooks of `gate` from all going onto the builds that are installed, the same way
     * [fits] decides it for each of them once its target is loaded
     *
     * @return null when nothing does
     */
    @JvmStatic
    fun problem(gate: String): String? {
        for (name in HOOKS[gate].orEmpty()) {
            val guard = GUARDS.contains(name)
            try {
                val mixin = readClass(MIXIN_PACKAGE + PREFIX + name) ?: return "$name is missing"
                var found = false
                for (targetName in targets(mixin)) {
                    val target = readClass(targetName) ?: continue
                    found = true
                    val problem = problem(target, mixin, guard)
                    if (problem != null) return "$name: $problem"
                }
                if (guard && !found) return "$name has nothing to go onto"
            } catch (t: Throwable) {
                LOGGER.warn("could not check the toggle hook {}", name, t)
                return "$name could not be checked"
            }
        }
        return null
    }

    @Suppress("UNCHECKED_CAST") // ASM hands annotation values over untyped
    private fun targets(mixin: ClassNode): List<String> {
        for (annotation in mixin.visibleAnnotations.orEmpty() + mixin.invisibleAnnotations.orEmpty()) {
            if (!annotation.desc.endsWith("/mixin/Mixin;") || annotation.values == null) continue
            val at = annotation.values.indexOf("targets")
            // a mixin into the game itself names its target by class and is none of a mod's business
            if (at >= 0) return annotation.values[at + 1] as List<String>
        }
        return emptyList()
    }

    /**
     * @param complete whether every handler also has to find something to hook
     */
    @Suppress("UNCHECKED_CAST") // ASM hands annotation values over untyped
    private fun problem(target: ClassNode, mixin: ClassNode, complete: Boolean): String? {
        for (handler in mixin.methods) {
            for (annotation in handler.visibleAnnotations.orEmpty()) {
                if (!isHook(annotation) || annotation.values == null) continue
                val at = annotation.values.indexOf("method")
                if (at < 0) continue
                val specs = annotation.values[at + 1] as List<String>
                var hooked = false
                for (spec in specs) {
                    val problem = hookProblem(target, handler, spec, annotation.desc.endsWith(MODIFY_RETURN_VALUE))
                    if (problem != null) return "$spec $problem"
                    hooked = hooked or declares(target, spec)
                }
                if (complete && !hooked) return specs.joinToString("/", postfix = " is not in this build")
            }
        }
        return null
    }

    private fun declares(target: ClassNode, spec: String): Boolean {
        val paren = spec.indexOf('(')
        val name = if (paren < 0) spec else spec.substring(0, paren)
        val desc = if (paren < 0) null else spec.substring(paren)
        return target.methods.any { it.name == name && (desc == null || it.desc == desc) }
    }

    private fun isHook(annotation: AnnotationNode): Boolean = annotation.desc.endsWith("/injection/Inject;") || annotation.desc.endsWith(MODIFY_RETURN_VALUE)

    private fun hookProblem(target: ClassNode, handler: MethodNode, spec: String, modifiesReturn: Boolean): String? {
        val paren = spec.indexOf('(')
        val name = if (paren < 0) spec else spec.substring(0, paren)
        val desc = if (paren < 0) null else spec.substring(paren)
        val handlerStatic = (handler.access and Opcodes.ACC_STATIC) != 0
        val returnable = handler.desc.contains("CallbackInfoReturnable;")
        val returned = returnedType(handler)

        for (method in target.methods) {
            if (method.name != name || (desc != null && method.desc != desc)) continue
            if (((method.access and Opcodes.ACC_STATIC) != 0) != handlerStatic) {
                return if (handlerStatic) "is not static in this build" else "is static in this build"
            }
            val type = Type.getReturnType(method.desc)
            if (modifiesReturn) {
                if (type != Type.getReturnType(handler.desc)) return "returns ${type.className} in this build"
            } else if (!returnable) {
                if (type.sort != Type.VOID) return "returns a value in this build"
            } else if (type.sort == Type.VOID) {
                return "returns nothing in this build"
            } else if (returned != null && returned != type.descriptor) {
                return "returns ${type.className} in this build"
            } else if (returned == null && type.sort != Type.OBJECT && type.sort != Type.ARRAY) {
                return "returns ${type.className} in this build"
            }
        }
        return null
    }

    /**
     * The primitive a handler's CallbackInfoReturnable is for or null when it is for an object
     */
    private fun returnedType(handler: MethodNode): String? {
        val signature = handler.signature ?: return null
        return when {
            signature.contains("CallbackInfoReturnable<Ljava/lang/Boolean;>") -> "Z"
            signature.contains("CallbackInfoReturnable<Ljava/lang/Float;>") -> "F"
            signature.contains("CallbackInfoReturnable<Ljava/lang/Integer;>") -> "I"
            signature.contains("CallbackInfoReturnable<Ljava/lang/Double;>") -> "D"
            signature.contains("CallbackInfoReturnable<Ljava/lang/Long;>") -> "J"
            else -> null
        }
    }

    @Throws(IOException::class)
    private fun readClass(className: String): ClassNode? {
        ToggleHooks::class.java.classLoader.getResourceAsStream(className.replace('.', '/') + ".class")?.use { stream ->
            val node = ClassNode()
            ClassReader(stream).accept(node, ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
            return node
        }
        return null
    }
}
