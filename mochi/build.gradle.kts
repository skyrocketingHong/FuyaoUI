plugins {
    alias(libs.plugins.library)
    alias(libs.plugins.compose)
}

// The 0.7.0 Android binary links against MaterialKolor 4. Rebuild its published
// sources against the same 6.x API as :ui, without a second colour runtime.
val upstream = libs.mochi.get().let { "${it.module}:${it.versionConstraint.requiredVersion}" }
// This adapter is tied to the reviewed source layout and third-party notices.
check(libs.versions.mochi.get() == "0.7.0") { "Review Mochi source compatibility and licenses before updating" }
val sourceArchive = configurations.create("sourceArchive") { isTransitive = false }
val resourceArchive = configurations.create("resourceArchive") { isTransitive = false }
dependencies {
    add(sourceArchive.name, "$upstream:sources@jar")
    add(resourceArchive.name, "$upstream@aar")
    api(platform(libs.bom))
    api(libs.foundation)
    api(libs.capsule)
    api(libs.immutable)
    implementation(libs.materialKolor)
    implementation(libs.graphicsShapes)
    implementation(libs.backdrop)
    implementation(libs.activity)
    testImplementation(libs.junit)
}

val generated = layout.buildDirectory.dir("generated/mochi")
val prepareMochi = tasks.register<Sync>("prepareMochi") {
    inputs.file(buildFile)
    from(sourceArchive.elements.map { zipTree(it.single().asFile) }) {
        into("kotlin")
        include("commonMain/**/*.kt", "androidMain/**/*.kt")
        // Omit the five liquid.refract.im files named in the notices. The host
        // supplies the glass renderer, so the corresponding engine glue is omitted too.
        exclude("**/MochiGlassGroup.kt", "**/GlPyramid.kt", "**/engine/LegacyFrosted.kt",
            "**/engine/LiquidShaders.kt", "**/engine/LiquidRecipe.kt", "**/engine/LiquidPress.kt",
            "**/engine/LiquidTracks.kt", "**/engine/LiquidUniforms.kt", "**/engine/LiquidNode.kt")
        // Keep the shader getter behind the same API boundary as its Android actual.
        filesMatching("**/MochiRuntimeShader.kt") {
            filter { line: String ->
                line.replace("scope.canDrawRuntimeShader() -> brush",
                    "android.os.Build.VERSION.SDK_INT >= 33 && scope.canDrawRuntimeShader() -> brush")
                    .replace("val brush: ShaderBrush", "@get:androidx.annotation.RequiresApi(33) val brush: ShaderBrush")
            }
        }
        filesMatching("**/PickerPlatform.android.kt") {
            filter { line: String ->
                line.replace("ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()",
                    "androidx.compose.ui.platform.LocalLocale.current.platformLocale")
            }
        }
        filesMatching(listOf("**/MochiChip.kt", "**/MochiList.kt")) {
            filter { line: String ->
                line.replace("ColorAnimatable(animHolder.lastContainer)", "remember(animHolder) { ColorAnimatable(animHolder.lastContainer) }")
                    .replace("ColorAnimatable(animHolder.lastContent)", "remember(animHolder) { ColorAnimatable(animHolder.lastContent) }")
                    .replace("Animatable(if (dividerHolder.initial) 1f else 0f)",
                        "remember(dividerHolder) { Animatable(if (dividerHolder.initial) 1f else 0f) }")
            }
        }
        // Compose 1.13 moved framework paint access to the Android extension.
        filesMatching(listOf("**/FlyTexture.android.kt", "**/ThemeRevealPlatform.android.kt")) {
            filter { line: String ->
                if (line == "package ui.feice.mochi.effect.content")
                    "$line\n\nimport androidx.compose.ui.graphics.nativePaint"
                else line.replace(".asFrameworkPaint()", ".nativePaint")
            }
        }
        filesMatching("**/MochiColorScheme.kt") {
            filter { line: String ->
                line.replace("import com.materialkolor.scheme.DynamicScheme",
                    "import com.materialkolor.dynamiccolor.DynamicScheme")
            }
        }
    }
    from(resourceArchive.elements.map { zipTree(it.single().asFile) }) {
        include("res/**", "proguard.txt")
    }
    into(generated)
    doLast {
        // Keep native solid fallback and adapt only fixed, host-approved overlay surfaces.
        fun adapt(path: String, edit: (String) -> String) {
            val file = destinationDir.resolve("kotlin/$path")
            val original = file.readText()
            val adjusted = edit(original)
            check(adjusted != original) { "Review upstream changes in $path" }
            file.writeText("// Modified by FuyaoUI for host-scoped materials and row presentation.\n$adjusted")
        }
        adapt("commonMain/ui/feice/mochi/list/MochiListRow.kt") { text ->
            // Mochi 0.7.0 has three title paths. Keep the native row weight on the two
            // inline paths and never attach the title modifier to supporting text.
            val title = Regex("""(?m)^([ \t]*)maxLines = 1,(?:\r?\n\1modifier = (Modifier\.weight\(1f, fill = false\)),)?""")
            val branches = title.findAll(text).toList()
            check(branches.size == 3 && branches.count { it.groups[2] != null } == 2) {
                "Review MochiListRow title layouts"
            }
            title.replace(text) { match ->
                val indent = match.groupValues[1]
                val anchor = "LocalRowTitleModifier.current"
                val modifier = match.groups[2]?.let { "${it.value}.then($anchor)" } ?: anchor
                "${indent}maxLines = LocalRowTitleLines.current,\n${indent}modifier = $modifier,"
            }.replace("maxLines = 2,", "maxLines = LocalRowSummaryLines.current,")
        }
        val glass = "commonMain/ui/feice/mochi/effect/glass"
        adapt("$glass/engine/GlassBody.kt") { text ->
            val start = text.indexOf("    if (MochiGraphics.level <")
            val end = text.indexOf("    if (!MochiGraphics.shaders")
            val outline = text.indexOf("private class FixedOutlineShape")
            val solid = text.substring(start, end)
            check(solid.count { it == '{' } > 0 && solid.split(".background(fallbackColor, shape)").size == 3)
            text.take(start).replace("LiquidMaxElements - 1", "11")
                .replace("import ui.feice.mochi.effect.glass.hasLiveSource",
                    "import ui.feice.mochi.effect.glass.hostOverlayMaterial") +
                solid.replace("if (MochiGraphics.level < MochiGraphicsLevel.High)", "run")
                    .replace(".background(fallbackColor, shape)",
                        ".hostOverlayMaterial(backdrop, glass, shape, fallbackColor, cornerRadiusPx != null)") +
                "}\ninternal fun MochiGlass.outlineReach(dark: Boolean, shortSide: Float = 44f): Dp = 0.dp\n" +
                text.substring(outline)
        }
        adapt("$glass/MochiBackdrop.kt") { text ->
            text.removeRange(text.indexOf("            val lw = pyrW shr i"),
                text.indexOf("        }\n        for (i in pyrMaxLod + 1..LiquidMaxLod)"))
                .replace("import ui.feice.mochi.effect.glass.engine.SharedLiquidShaders", "")
                .replace("import ui.feice.mochi.effect.glass.engine.LiquidMaxLod", "")
                .replace("LiquidMaxLod", "9")
        }
        adapt("androidMain/ui/feice/mochi/utils/gl/GlRenderer.kt") { text ->
            text.replace("cacheFloats = source == LIQUID_COMBINED_AGSL", "cacheFloats = false")
                .lineSequence().filterNot { "LIQUID_" in it }.joinToString("\n")
        }
    }
}
android {
    namespace = "ui.feice.mochi"
    buildFeatures.compose = true
    sourceSets.named("main") {
        kotlin.srcDir(generated.get().dir("kotlin").asFile)
        res.srcDir(generated.get().dir("res").asFile)
    }
    defaultConfig.consumerProguardFiles(generated.get().file("proguard.txt").asFile)
}
tasks.matching { it.name == "preBuild" || it.name == "sourceReleaseJar" }.configureEach { dependsOn(prepareMochi) }
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (name == "compileDebugKotlin" || name == "compileReleaseKotlin") {
        dependsOn(prepareMochi)
        // Compile the expect/actual source set as one unit when its inputs change.
        incremental = false
        compilerOptions.freeCompilerArgs.add("-Xmulti-platform")
        compilerOptions.freeCompilerArgs.add(generated.map { dir ->
            val sources = dir.dir("kotlin/commonMain").asFileTree.files + fileTree("src/main/kotlin").files
            "-Xcommon-sources=" + sources.sorted().joinToString(",") { it.absolutePath }
        })
    }
}
