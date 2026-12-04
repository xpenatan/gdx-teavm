package examples

import org.gradle.api.Project
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register

class ExamplePlatform(private val project: Project, val family: String) {
    val catalog = ExampleCatalog(project)
    private val suite = catalog.suite
    private val examples = catalog.selected.filter { it.supports(family) }
    val upstream = catalog.upstream?.takeIf { examples.any { example -> example.upstream } }
    fun uses(feature: String) = examples.any { feature in it.runtimeFeatures }

    init {
        project.layout.buildDirectory.set(project.layout.projectDirectory.dir("build/${catalog.scopeFor(family)}"))
    }

    val sources = project.files(
        suite.tasks.named<GenerateExampleCatalog>("generateExampleCatalog").flatMap {
            catalog.requireSupport(family)
            it.destination.dir(family)
        }
    ).apply {
        if (family != "desktop") from(suite.file("platforms/teavm/java"))
        if (family == "web" || family == "glfw") from(suite.file("platforms/teavm/builder"))
        if (upstream != null) from(upstream.file("../platforms/web/builder/src/main/java/example/policy"))
    }

    val assets = project.files().apply {
        val focused = catalog.focused?.takeIf { it.supports(family) }
        when {
            focused == null || focused.assetPatterns == listOf("**") -> from(examples.distinctBy { it.upstream }.map(catalog::assetRoot))
            focused.assetPatterns.isNotEmpty() -> from(suite.tasks.named("stageExampleAssets"))
        }
    }

    val classpathAssets = if (uses("vis-ui")) listOf("com/kotcrab/vis/ui/skin/x1",
        "com/kotcrab/vis/ui/widget/color/internal", "com/kotcrab/vis/ui/i18n/ColorPicker.properties") else emptyList()

    val preservedClasses = buildList {
        add("com.badlogic.gdx.math.Vector2")
        for (library in listOf("gltf", "vis-ui")) {
            if (uses(library)) addAll(suite.file("$library-preserved-classes.txt").readLines())
        }
    }

    fun dist(target: String) = suite.layout.buildDirectory.dir("dist/$target/${catalog.scope}")

    fun manualBuilder(main: String, vararg actions: String) {
        val classpath = project.extensions.getByType<SourceSetContainer>().getByName("main").runtimeClasspath
        for (action in actions) {
            project.tasks.register<JavaExec>("suite_${family}_builder_$action") {
                group = "examples-teavm"
                description = "Use TeaBuilder to $action the $family example suite."
                this.classpath = classpath
                mainClass.set("com.github.xpenatan.gdx.teavm.examples.suite.$main")
                args(action, dist("manual/$family").get().asFile)
                dependsOn(assets)
                systemProperty("example.assets", assets.asPath)
                systemProperty("example.classpathAssets", classpathAssets.joinToString(","))
                systemProperty("example.preserve", preservedClasses.joinToString(","))
            }
        }
    }
}
