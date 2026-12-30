plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin { jvmToolchain(17) }

dependencies {
    // Android has its own org.json; the tests on a computer need this copy.
    compileOnly("org.json:json:20240303")
    testImplementation("org.json:json:20240303")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    // The catalogue test reads the real file from the app.
    systemProperty("assets", rootProject.file("app/src/main/assets").absolutePath)
}
