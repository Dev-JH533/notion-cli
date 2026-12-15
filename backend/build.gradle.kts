plugins {
	java
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
	// Spring 코드 스타일(탭 들여쓰기). check에 checkFormat이 포함된다. 고치기: ./gradlew format
	id("io.spring.javaformat") version "0.0.48"
}

group = "dev.notioncli"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("com.tngtech.archunit:archunit-junit5:1.5.1")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
	options.encoding = "UTF-8"
	options.compilerArgs.add("-Xlint:all")
}

tasks.withType<Test> {
	useJUnitPlatform()
	// ./gradlew test -Pgolden.update=true 로 golden 기대값을 다시 생성한다.
	systemProperty("golden.update", project.findProperty("golden.update") ?: "false")
	testLogging {
		events("failed")
		exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
		showStackTraces = false
		showCauses = false
	}
}
