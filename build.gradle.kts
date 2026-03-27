import org.jetbrains.changelog.Changelog
import org.jetbrains.grammarkit.tasks.GenerateLexerTask
import org.jetbrains.grammarkit.tasks.GenerateParserTask
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.PatchPluginXmlTask
import org.jetbrains.intellij.platform.gradle.tasks.PublishPluginTask
import org.jetbrains.intellij.platform.gradle.tasks.RunIdeTask

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.6.0"
    id("org.jetbrains.grammarkit") version "2022.3.2.2"
    id("org.jetbrains.changelog") version "2.2.1"
    id("java")
}

group = "glsl.plugin"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2025.1")
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")
}

tasks.withType<JavaCompile> {
    sourceCompatibility = JavaVersion.VERSION_21.toString()
    targetCompatibility = JavaVersion.VERSION_21.toString()
}

tasks.named<RunIdeTask>("runIde") {
    maxHeapSize = "6g"
}

val generateParserTask = tasks.named<GenerateParserTask>("generateParser") {
    doFirst {
        delete("src/main/gen/psi")
    }
    sourceFile.set(file("grammar/GlslGrammar.bnf"))
    targetRootOutputDir.set(layout.projectDirectory.dir("src/main/gen"))
    pathToParser.set("_GlslParser.java")
    pathToPsiRoot.set("psi")
}

val generateHighlightLexerTask = tasks.register<GenerateLexerTask>("generateHighlightLexer") {
    sourceFile.set(file("grammar/GlslHighlightLexer.flex"))
    targetOutputDir.set(layout.projectDirectory.dir("src/main/gen/glsl"))
}

val generateLexerTask = tasks.register<GenerateLexerTask>("generateMainLexer") {
    sourceFile.set(file("grammar/GlslLexer.flex"))
    targetOutputDir.set(layout.projectDirectory.dir("src/main/gen/glsl"))
}

tasks.register("generateGrammarClean") {
    doFirst {
        delete("src/main/gen")
    }
    doLast {
        generateParserTask.get().exec()
        generateHighlightLexerTask.get().exec()
        generateLexerTask.get().exec()
    }
}

tasks.named<PatchPluginXmlTask>("patchPluginXml") {
    val descriptionHtml = file("plugin-info/description.html").readText()
    val pluginVersion = providers.gradleProperty("pluginVersion").get()
    val pluginChangelog = project.changelog
    changeNotes.set(provider {
        with(pluginChangelog) {
            renderItem(
                (getOrNull(pluginVersion) ?: getUnreleased())
                    .withHeader(false)
                    .withEmptySections(false),
                Changelog.OutputType.HTML,
            )
        }
    })
    pluginDescription.set(descriptionHtml)
    sinceBuild.set("223")
}

changelog {
    version = providers.gradleProperty("pluginVersion").get()
}

tasks.named<PublishPluginTask>("publishPlugin") {
    token.set(providers.environmentVariable("PUBLISH_TOKEN"))
}

sourceSets {
    main {
        java.srcDirs("src/main/gen")
    }
}

tasks.named("compileKotlin") {
    dependsOn(generateParserTask, generateHighlightLexerTask, generateLexerTask)
}

tasks.named("compileJava") {
    dependsOn(generateParserTask, generateHighlightLexerTask, generateLexerTask)
}
