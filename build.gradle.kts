import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.testing.Test

plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

// The GTNH convention plugin normally takes the version from a git tag. This project is
// not tagged yet during P0, so use the gradle.properties version as the authoritative value.
project.ext.set("modVersion", project.version.toString())

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.withType<JavaExec>().configureEach {
    val forceSdlGpu = project.findProperty("forceSdlGpu") == "true"
    val forceDx = project.findProperty("forceDx") != "false"
    if (forceSdlGpu || forceDx) {
        jvmArgs("-Dangelica.sdlgpu.enable=true")
    }
    if (forceDx) {
        jvmArgs("-Dangelica.sdlgpu.driver=direct3d12")
    }
}
