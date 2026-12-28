plugins { kotlin("jvm"); jacoco }
dependencies {
    implementation(project(":core"))
    testImplementation(kotlin("test"))
}
kotlin { jvmToolchain(17) }
tasks.test {
    useJUnitPlatform()
    testLogging { events("passed", "failed", "skipped") }
    finalizedBy(tasks.jacocoTestReport)
}
tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports { xml.required.set(true); html.required.set(true) }
}
