import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("com.diffplug.spotless") version "8.12.0"
}

group = "dev.reddog"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.ADOPTIUM
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-security")

    constraints {
        // Spring Boot 4.2.0 manages 11.0.27, which predates the 11.0.29 security fixes.
        val tomcatVersion = "11.0.29"
        implementation("org.apache.tomcat.embed:tomcat-embed-core:$tomcatVersion")
        implementation("org.apache.tomcat.embed:tomcat-embed-el:$tomcatVersion")
        implementation("org.apache.tomcat.embed:tomcat-embed-websocket:$tomcatVersion")
    }

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

spotless {
    java {
        googleJavaFormat("2.0.0")
    }
}

tasks.test {
    useJUnitPlatform()
}

tasks.bootJar {
    archiveFileName = "todomanager.jar"
}

tasks.jar {
    enabled = false
}
