import org.jetbrains.changelog.Changelog
import org.jetbrains.grammarkit.tasks.GenerateLexerTask
import org.jetbrains.grammarkit.tasks.GenerateParserTask
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.PatchPluginXmlTask
import org.jetbrains.intellij.platform.gradle.tasks.PublishPluginTask
import org.jetbrains.intellij.platform.gradle.tasks.RunIdeTask

plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.intellijPlatform)
    alias(libs.plugins.grammarKit)
    alias(libs.plugins.changelog)
    id("java")
}

group = "glsl.plugin"
group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

kotlin {
    jvmToolchain(21)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity(providers.gradleProperty("platformVersion"))
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation(libs.junit4)
    testImplementation(libs.opentest4j)
}

tasks.named<RunIdeTask>("runIde") {
    maxHeapSize = "6g"
}

val generateParserTask = tasks.named<GenerateParserTask>("generateParser") {
    sourceFile.set(file("grammar/GlslGrammar.bnf"))
    targetRootOutputDir.set(layout.buildDirectory.dir("generated/grammarkit/parser"))
    pathToParser.set("_GlslParser.java")
    pathToPsiRoot.set("psi")
    purgeOldFiles.set(true)
}

val generateHighlightLexerTask = tasks.register<GenerateLexerTask>("generateHighlightLexer") {
    sourceFile.set(file("grammar/GlslHighlightLexer.flex"))
    targetOutputDir.set(layout.buildDirectory.dir("generated/grammarkit/lexer/highlight/glsl"))
}

val generateLexerTask = tasks.register<GenerateLexerTask>("generateMainLexer") {
    sourceFile.set(file("grammar/GlslLexer.flex"))
    targetOutputDir.set(layout.buildDirectory.dir("generated/grammarkit/lexer/main/glsl"))
}

tasks.register("generateGrammarClean") {
    doFirst {
        delete(layout.buildDirectory.dir("generated/grammarkit"))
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
    sinceBuild.set(providers.gradleProperty("pluginSinceBuild"))
}

changelog {
    version = providers.gradleProperty("pluginVersion").get()
}

tasks.named<PublishPluginTask>("publishPlugin") {
    token.set(providers.environmentVariable("PUBLISH_TOKEN"))
}

intellijPlatform {
    pluginVerification {
        ides {
            select {
                sinceBuild.set("251")
                untilBuild.set("251.*")
            }
        }
    }
}

sourceSets {
    main {
        java.srcDir(layout.buildDirectory.dir("generated/grammarkit/parser"))
        java.srcDir(layout.buildDirectory.dir("generated/grammarkit/lexer/highlight"))
        java.srcDir(layout.buildDirectory.dir("generated/grammarkit/lexer/main"))
    }
}

tasks.named("compileKotlin") {
    dependsOn(generateParserTask, generateHighlightLexerTask, generateLexerTask)
}

tasks.named("compileJava") {
    dependsOn(generateParserTask, generateHighlightLexerTask, generateLexerTask)
}

tasks.wrapper {
    gradleVersion = providers.gradleProperty("gradleVersion").get()
}
