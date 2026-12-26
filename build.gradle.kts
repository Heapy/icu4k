plugins {
    kotlin("multiplatform") version "2.5.0"
}

group = "io.github.heapy"
version = "0.1.0-SNAPSHOT"

kotlin {
    jvm()
    js() {
        nodejs {
            testTask {
                // A single Unicode conversion matrix can exceed 50s on a busy host.
                useMocha { timeout = "120s" }
            }
        }
    }
    linuxX64()
    macosArm64()
    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest.dependencies {
            implementation("com.ibm.icu:icu4j:78.3")
            implementation("com.ibm.icu:icu4j-charset:78.3")
        }
    }
}
