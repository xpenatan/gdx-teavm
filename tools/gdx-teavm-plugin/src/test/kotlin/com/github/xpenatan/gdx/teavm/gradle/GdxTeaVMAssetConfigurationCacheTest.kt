package com.github.xpenatan.gdx.teavm.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GdxTeaVMAssetConfigurationCacheTest {
    @get:Rule
    val project = TemporaryFolder()

    @Test
    fun `web asset properties from a task output survive configuration cache reuse`() {
        project.newFile("settings.gradle").writeText("rootProject.name = 'asset-cache-test'")
        val resource = project.newFolder("src", "main", "resources").resolve("asset.txt")
        resource.writeText("first build")
        project.newFile("build.gradle").writeText(
            """
            plugins { id 'com.github.xpenatan.gdx-teavm' }

            gdxTeaVM {
                assets(tasks.named('processResources'))
                classpathAssets('bundled', 'icons')
                js {}
                wasm {}
            }

            tasks.register('checkAssets') {
                inputs.property('js', teavm.js.properties)
                inputs.property('wasm', teavm.wasmGC.properties)
                doLast { task ->
                    def js = task.inputs.properties.js
                    def wasm = task.inputs.properties.wasm
                    assert js['gdx.teavm.assets'] == wasm['gdx.teavm.assets']
                    assert js['gdx.teavm.classpathAssets'] == 'bundled,icons'
                    assert wasm['gdx.teavm.classpathAssets'] == 'bundled,icons'
                    println new File(js['gdx.teavm.assets'], 'asset.txt').text
                }
            }
            """.trimIndent()
        )

        val runner = GradleRunner.create()
            .withProjectDir(project.root)
            .withPluginClasspath()
            .withArguments("checkAssets", "--configuration-cache", "--configuration-cache-problems=fail", "--offline")

        val first = runner.build().output
        assertTrue(first, first.contains("Configuration cache entry stored"))
        assertTrue(first, first.contains("first build"))

        resource.writeText("updated asset")
        val second = runner.build().output
        assertTrue(second, second.contains("Configuration cache entry reused"))
        assertTrue(second, second.contains("updated asset"))
    }
}
