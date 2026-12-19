/*
 * Copyright (c) 2026 balugaq
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
import net.minecrell.pluginyml.bukkit.BukkitPluginDescription

plugins {
    java
    idea
    alias(libs.plugins.shadow)
    alias(libs.plugins.plugin.yml)
    alias(libs.plugins.run.paper)
}

group = project.properties["group"]!!

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
    // rebar 的传递依赖 invui 只在这个仓库发布
    maven("https://repo.xenondevs.xyz/releases") {
        name = "InvUI"
    }
    maven("https://jitpack.io") {
        name = "JitPack"
    }
    maven("https://repo.aikar.co/content/groups/aikar/") {
        name = "Aikar"
    }
}

dependencies {
    compileOnly(libs.paper.api)
    compileOnly(libs.rebar)
    // 出站封包拦截用 Netty（运行时由 Paper 提供，这里仅编译期）
    compileOnly(libs.netty.transport)
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    testCompileOnly(libs.lombok)
    testAnnotationProcessor(libs.lombok)
    compileOnly(libs.jspecify)

    // BigFraction 分数算术：内部推导用，需 shade 进产物
    implementation(libs.commons.math3)

    // ACF 注解驱动命令框架，shade + relocate 进产物
    implementation(libs.acf.paper)

    testImplementation(libs.paper.api)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // ACF 依赖参数名生成 Syntax 提示
    options.compilerArgs.add("-parameters")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    systemProperty("file.encoding", "UTF-8")
}

tasks.shadowJar {
    // commons-math3 relocate，避免与服务端其他插件冲突
    relocate("org.apache.commons.math3", "${project.group}.shaded.math3")

    // ACF 命令框架 shade/relocate，避免同服多插件类冲突
    relocate("co.aikar.commands", "${project.group}.rebaremc.libraries.acf.commands")
    relocate("co.aikar.locales", "${project.group}.rebaremc.libraries.acf.locales")

    exclude("META-INF/maven/**")
    exclude("META-INF/versions/**")
    // commons-math3 的资源文件不含代码，relocate 不覆盖，直接排除
    exclude("assets/org/apache/commons/math3/**")
    mergeServiceFiles()

    archiveBaseName = project.name
    archiveClassifier = null
}

bukkit {
    name = project.properties["name"] as String
    main = project.properties["main-class"] as String
    version = project.version.toString()
    apiVersion = "1.21"
    depend = listOf("Rebar")
    load = BukkitPluginDescription.PluginLoadOrder.STARTUP
}

tasks.runServer {
    downloadPlugins {
        github("pylonmc", "rebar", libs.versions.rebar.get(), "rebar-${libs.versions.rebar.get()}.jar")
    }
    maxHeapSize = "4G"
    minecraftVersion("26.3")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
