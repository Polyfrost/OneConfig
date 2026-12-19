package org.polyfrost.oneconfig.relocator

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSDeclaration
import org.polyfrost.oneconfig.relocator.SourceFileHelper.replacePatterns
import java.io.OutputStream
import kotlin.io.path.Path
import kotlin.io.path.extension
import kotlin.io.path.readText


/**
 * The relocator for Kotlin source files.
 */
internal class KspRelocator : SymbolProcessorProvider, SymbolProcessor {
    var hasRun = false
    lateinit var logger: KSPLogger
    lateinit var environment: SymbolProcessorEnvironment
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
        this.environment = environment
        logger = environment.logger
        return this
    }

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (hasRun) return emptyList()
        hasRun = true
        Locations.relocations.forEach { (annotation, relocations) ->
            val symbols = resolver.getSymbolsWithAnnotation(checkNotNull(annotation.qualifiedName))
                .filterIsInstance<KSDeclaration>().toList()
            val sources = symbols.mapNotNull { it.containingFile }
            // copies reference each other by their relocated names, so each one depends on every annotated file
            // aggregating also makes incremental KSP hand us all of those files again rather than only the dirty ones
            val dependencies = Dependencies(true, *sources.toTypedArray())
            val files = mutableMapOf<String, MutableList<Relocation>>()
            symbols.forEach { symbol ->
                val location = Path((symbol.location as FileLocation).filePath)
                val content = location.readText()
                val sourcePackage = relocations.sourcePackage

                val originName = symbol.simpleName.asString()
                relocations.targets.filter { target ->
                    target.test(environment.options["relocator.mcVersion"])
                }.forEach { (target, targetPackage) ->
                    val newName = originName + "_" + target
                    val packageName = symbol.packageName.asString()
                    val meow = environment.codeGenerator.createNewFile(
                        dependencies,
                        packageName.replace(".", "/"),
                        newName,
                        location.extension
                    )
                    val list = files.getOrDefault(target, mutableListOf())
                    list.add(
                        Relocation(
                            meow,
                            content.relocatePackage(sourcePackage, targetPackage),
                            newName,
                            originName
                        )
                    )
                    files.put(target, list)
                }

            }
            files.entries.forEach { (target, files) ->
                files.forEach { (stream, content) ->
                    var content =
                        content.replace("@${annotation.simpleName}", "@Generated(\"@${annotation.simpleName}\")")
                            .replace(checkNotNull(annotation.qualifiedName), "javax.annotation.processing.Generated")
                    files.forEach { (_, _, name, origin) ->
                        content = content.replace(origin, name)
                    }
                    stream.use { it.write(content.replacePatterns(target).toByteArray()) }
                }
            }
        }

        return emptyList()
    }

    data class Relocation(val output: OutputStream, val content: String, val name: String, val originalName: String)
}
