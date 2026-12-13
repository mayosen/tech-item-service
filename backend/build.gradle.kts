plugins {
	kotlin("jvm") version "2.4.21"
	kotlin("plugin.spring") version "2.4.21"
	id("org.springframework.boot") version "4.1.2"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "ru.tis"
version = "0.0.1-SNAPSHOT"
description = "Information system for equipment maintenance"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenLocal()
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-jdbc")
	implementation("org.springframework.boot:spring-boot-starter-liquibase")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	runtimeOnly("org.postgresql:postgresql")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jdbc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-liquibase-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("io.mockk:mockk:1.13.13")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Вспомогательная задача: генерирует BCrypt-хэш пароля для ручного добавления пользователя.
// Запуск: ./gradlew generatePasswordHash --args="<пароль>"
tasks.register<JavaExec>("generatePasswordHash") {
	group = "utils"
	description = "Генерирует BCrypt-хэш пароля (для ручного добавления пользователя в БД)"
	classpath = sourceSets.main.get().runtimeClasspath
	mainClass.set("ru.tis.tools.PasswordHashGeneratorKt")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
}

// В проекте две main-функции (приложение и вспомогательный PasswordHashGenerator),
// поэтому main-класс Spring Boot приложения задаём явно.
tasks.bootJar {
	mainClass.set("ru.tis.TechItemServiceApplicationKt")
}

tasks.bootRun {
	mainClass.set("ru.tis.TechItemServiceApplicationKt")
}
