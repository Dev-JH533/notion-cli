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
	// SVG → PNG 변환. Tistory가 SVG 업로드를 받지 않는다 (decisions/0005)
	implementation("com.github.weisj:jsvg:2.0.0")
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

// 실제 노션 페이지를 golden fixture로 저장한다. 사용법은 CLAUDE.md 참고.
tasks.register<JavaExec>("captureFixture") {
	group = "notion-cli"
	description = "노션 페이지를 src/test/resources/golden/<name>/input.json으로 저장한다"
	classpath = sourceSets["main"].runtimeClasspath
	mainClass = "dev.notioncli.devtools.FixtureCapture"
	workingDir = projectDir
	doFirst {
		val url = project.findProperty("url") ?: throw GradleException("-Purl=<노션 URL> 이 필요합니다")
		val caseName = project.findProperty("case") ?: throw GradleException("-Pcase=<케이스 이름> 이 필요합니다")
		args = listOfNotNull(
			url.toString(), caseName.toString(),
			"--mask-text".takeIf { project.findProperty("maskText") == "true" },
			"--force".takeIf { project.findProperty("force") == "true" })
	}
}
