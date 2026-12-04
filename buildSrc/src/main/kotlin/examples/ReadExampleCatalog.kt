package examples

import groovy.json.JsonSlurper
import java.io.File
import javax.lang.model.SourceVersion
import org.gradle.api.GradleException

private typealias Fields = Map<*, *>

private val defaultFields = setOf("platforms", "coverage", "assets")
private val exampleFields = defaultFields + setOf("id", "class", "note", "runtimeFeatures")
private val platforms = setOf("web", "glfw", "desktop", "android", "ios", "lwjgl2")
private val coverageModes = setOf("manual", "check", "smoke")
private val idPart = Regex("[a-z0-9-]+")

fun readExampleCatalog(file: File, upstream: Boolean): List<Example> {
    val document = try {
        JsonSlurper().parse(file, "UTF-8")
    } catch (e: Exception) {
        throw GradleException("Could not read $file", e)
    }
    val root = fields(document, file.path, setOf("defaults", "groups"))
    val defaults = fields(root["defaults"], "$file defaults", defaultFields)
    require(defaults.keys.containsAll(defaultFields)) { "$file defaults must define platforms, coverage and assets" }
    val base = mapOf<Any?, Any?>("note" to "", "runtimeFeatures" to emptyList<String>()) + defaults
    val ids = mutableSetOf<String>()

    return root.array("groups", file.path).flatMapIndexed { index, value ->
        val at = "$file groups[$index]"
        val group = fields(value, at, setOf("id", "package", "examples"))
        val prefix = group.text("id", at)
        val packageName = group.text("package", at)
        require(idPart.matches(prefix) && SourceVersion.isName(packageName)) { "Invalid group ID or package at $at" }

        group.array("examples", at).mapIndexed { i, item ->
            val position = "$file $prefix.examples[$i]"
            val row = fields(item, position, exampleFields)
            val name = row.text("id", position)
            val id = "$prefix/$name"
            val context = "$file ($id)"
            require(idPart.matches(name)) { "Invalid example ID at $context" }
            require(ids.add(id)) { "Duplicate example ID at $context" }

            val entry = base + row
            val className = "$packageName.${row.text("class", context)}"
            val targets = entry.strings("platforms", context)
            val coverage = entry.text("coverage", context)
            require(SourceVersion.isName(className)) { "Invalid Java class '$className' at $context" }
            require(platforms.containsAll(targets)) { "Unknown platforms ${targets - platforms} at $context" }
            require(coverage in coverageModes) { "Unknown coverage '$coverage' at $context" }
            Example(id, className, targets, coverage, entry.text("note", context),
                entry.strings("assets", context), entry.strings("runtimeFeatures", context), upstream)
        }
    }
}

private fun fields(value: Any?, at: String, allowed: Set<String>): Fields {
    require(value is Map<*, *>) { "Expected an object at $at" }
    val unknown = value.keys - allowed
    require(unknown.isEmpty()) { "Unknown fields $unknown at $at" }
    return value
}

private fun Fields.text(key: String, at: String): String =
    this[key] as? String ?: error("Expected a string for '$key' at $at")

private fun Fields.array(key: String, at: String): List<*> =
    this[key] as? List<*> ?: error("Expected an array for '$key' at $at")

private fun Fields.strings(key: String, at: String) = array(key, at).map {
    require(it is String && it.isNotBlank()) { "Expected nonempty strings in '$key' at $at" }
    it
}
