plugins { kotlin("jvm") }
kotlin { jvmToolchain(17) }
dependencies {
 implementation("org.tukaani:xz:1.12")
 testImplementation(kotlin("test-junit5"))
 testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }
