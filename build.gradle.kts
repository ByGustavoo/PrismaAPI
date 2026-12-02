import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

plugins {
    java
    id("jacoco")
    id("org.springframework.boot") version "4.1.1"
    id("io.spring.dependency-management") version "1.1.7"
}

fun saidaDoGit(vararg argumentos: String): String? =
    runCatching {
        providers.exec {
            commandLine("git", *argumentos)
            isIgnoreExitValue = true
        }.standardOutput.asText.get().trim()
    }.getOrNull()?.ifBlank { null }

val versaoDaEsteira: String? = providers.gradleProperty("versao").orNull
val ultimaTag: String? =
    if (versaoDaEsteira == null) {
        saidaDoGit("tag", "--list", "v[0-9]*.[0-9]*.[0-9]*", "--sort=-v:refname")?.lineSequence()?.firstOrNull()
    } else {
        null
    }

version = versaoDaEsteira ?: ultimaTag?.removePrefix("v") ?: "1.0.1"
group = "br.com.prismaapi"

val instanteDoBuild: Instant = ultimaTag
    ?.let { saidaDoGit("log", "-1", "--format=%cI", it) }
    ?.let { OffsetDateTime.parse(it).toInstant() }
    ?: Instant.now().truncatedTo(ChronoUnit.SECONDS)

springBoot {
    buildInfo {
        properties {
            time.set(instanteDoBuild.toString())
            additional.put("data", DateTimeFormatter.ofPattern("dd/MM/uuuu - HH:mm:ss").withZone(ZoneId.of("America/Sao_Paulo")).format(instanteDoBuild))
        }
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

tasks.named<Jar>("jar") {
    enabled = false
}

configurations.configureEach {
    exclude(group = "ch.qos.logback", module = "logback-classic")
    exclude(group = "org.springframework.boot", module = "spring-boot-starter-logging")
}

dependencies {

    // Spring Boot
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")

    // Redis
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")

    // MapStruct
    implementation("org.mapstruct:mapstruct:1.6.3")
    annotationProcessor("org.mapstruct:mapstruct-processor:1.6.3")
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")

    // Banco de dados
    runtimeOnly("org.postgresql:postgresql")
    implementation("org.flywaydb:flyway-database-postgresql")

    // Lombok
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    // Logging
    implementation("org.springframework.boot:spring-boot-starter-log4j2")

    // Swagger
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.1.0")

    // Testes
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")

}

tasks.named<JavaExec>("bootRun") {
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
}

tasks.withType<Test> {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.named<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.test)

    reports {
        html.required.set(true)
    }

    classDirectories.setFrom(
        files(
            classDirectories.files.map {
                fileTree(it) {
                    exclude(
                        "**/config/**",
                        "**/enums/**",
                        "**/model/**",
                        "**/exceptions/**",
                        "**/PrismaAPIApplication.class"
                    )
                }
            }
        )
    )
}