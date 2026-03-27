import org.jetbrains.changelog.Changelog
import org.jetbrains.grammarkit.tasks.GenerateLexerTask
import org.jetbrains.grammarkit.tasks.GenerateParserTask
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.RunIdeTask

val versionDetails: groovy.lang.Closure<com.palantir.gradle.gitversion.VersionDetails> by extra

plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.intellijPlatform)
    alias(libs.plugins.grammarKit)
    alias(libs.plugins.changelog)
    alias(libs.plugins.gitVersion)
    id("java")
}

group = providers.gradleProperty("pluginGroup").get()
val basePluginVersion = providers.gradleProperty("pluginVersion").get()
val gitDetails = versionDetails()
val semVerTagPattern = Regex("""\d+\.\d+\.\d+""")
version = if (gitDetails.isCleanTag && semVerTagPattern.matches(gitDetails.version)) {
    gitDetails.version
} else {
    "$basePluginVersion-dev.${gitDetails.gitHash}"
}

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

changelog {
    version = basePluginVersion
}

intellijPlatform {
    pluginConfiguration {
        id = "io.github.bc-lee.glsl"
        name = providers.gradleProperty("pluginName")
        version = project.provider { project.version.toString() }
        description = file("plugin-info/description.html").readText()

        val pluginChangelog = project.changelog
        changeNotes.set(providers.gradleProperty("pluginVersion").map { pluginVersion ->
            with(pluginChangelog) {
                renderItem(
                    (getOrNull(pluginVersion) ?: getUnreleased())
                        .withHeader(false)
                        .withEmptySections(false),
                    Changelog.OutputType.HTML,
                )
            }
        })

        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
        }

        vendor {
            name = "bc-lee"
            url = "https://github.com/bc-lee/glsl-plugin-idea"
        }
    }

    pluginVerification {
        ides {
            select {
                sinceBuild.set("251")
                untilBuild.set("251.*")
            }
        }
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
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
