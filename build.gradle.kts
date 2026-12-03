import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    kotlin("jvm") version "1.9.25" apply false
    kotlin("plugin.spring") version "1.9.25" apply false
    kotlin("plugin.jpa") version "1.9.25" apply false
    id("org.springframework.boot") version "3.3.5" apply false
    id("io.spring.dependency-management") version "1.1.6" apply false
}

// Configuración común para la librería "comun" y los 5 microservicios
subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
    apply(plugin = "io.spring.dependency-management")

    // Solo los microservicios son aplicaciones ejecutables (bootRun / bootJar)
    if (name.startsWith("ms-")) {
        apply(plugin = "org.springframework.boot")
    }

    group = "cl.arzobispado.redpatrimonial"
    version = "2.0.0"

    repositories {
        mavenCentral()
    }

    // Versiones de todas las librerías Spring alineadas con Spring Boot 3.3.5
    configure<DependencyManagementExtension> {
        imports { mavenBom(SpringBootPlugin.BOM_COORDINATES) }
    }

    configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Las entidades JPA deben ser "open" para que Hibernate pueda crear proxies
    configure<org.jetbrains.kotlin.allopen.gradle.AllOpenExtension> {
        annotation("jakarta.persistence.Entity")
        annotation("jakarta.persistence.MappedSuperclass")
        annotation("jakarta.persistence.Embeddable")
    }

    dependencies {
        "implementation"("org.springframework.boot:spring-boot-starter-web")
        "implementation"("org.springframework.boot:spring-boot-starter-data-jpa")
        "implementation"("org.springframework.boot:spring-boot-starter-validation")
        "implementation"("org.springframework.boot:spring-boot-starter-actuator")
        // Seguridad: Spring Security + validación de tokens JWT (HS256)
        "implementation"("org.springframework.boot:spring-boot-starter-security")
        "implementation"("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
        "implementation"("com.fasterxml.jackson.module:jackson-module-kotlin")
        "implementation"("org.jetbrains.kotlin:kotlin-reflect")
        // Documentación automática de la API: http://localhost:PUERTO/swagger-ui.html
        "implementation"("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")

        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testImplementation"("org.springframework.security:spring-security-test")
        "testImplementation"("org.jetbrains.kotlin:kotlin-test-junit5")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    if (name.startsWith("ms-")) {
        dependencies {
            "implementation"(project(":comun"))
            // Base de datos MySQL 8 (una base por microservicio)
            "runtimeOnly"("com.mysql:mysql-connector-j")
            // H2 en memoria solo para las pruebas automáticas
            "testRuntimeOnly"("com.h2database:h2")
        }
        // Nombre fijo del ejecutable (ms-usuarios.jar, ms-nodos.jar, ...) para los scripts de inicio
        tasks.withType<org.springframework.boot.gradle.tasks.bundling.BootJar> {
            archiveFileName.set("${project.name}.jar")
        }
    }

    tasks.withType<KotlinCompile> {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }
}
