plugins {
    kotlin("jvm") version "2.5.0"
}

group = "net.maxurhino.coffee_engine"
version = "v1.0.0"

repositories {
    mavenCentral()
}

val gdxVersion = "1.14.2"
val lwjglVersion = "3.4.3"
val jomlVersion = "1.10.0"

dependencies {
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))

    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-freetype:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:$gdxVersion")

    implementation("org.joml:joml:$jomlVersion")
    implementation("org.joml:joml-primitives:$jomlVersion")

    runtimeOnly("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    runtimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:$gdxVersion:natives-desktop")
}
tasks.test {
    useJUnitPlatform()
}