import com.iamkaf.multiloader.support.MultiloaderProjectContext

plugins {
    id("com.iamkaf.multiloader.common")
}

val multiloader = MultiloaderProjectContext.of(project)
val catalog = multiloader.catalogFor()

dependencies {
    compileOnly(catalog.findLibrary("liteminer").get()) {
        isTransitive = false
    }

    testImplementation("org.junit.jupiter:junit-jupiter:6.1.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.0")
}

tasks.test {
    useJUnitPlatform()
}

multiloaderCommon {
    resourcesFrom("src/main/generated")
}
