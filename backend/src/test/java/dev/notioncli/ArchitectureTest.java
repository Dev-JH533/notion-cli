package dev.notioncli;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

import dev.notioncli.image.ImageDownloader;
import dev.notioncli.notion.BlockTreeLoader;
import dev.notioncli.notion.NotionClient;

/** 패키지 경계 규칙. 이유는 docs/architecture.md를 본다. */
@AnalyzeClasses(packages = "dev.notioncli", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	@ArchTest
	static final ArchRule convertIsPure = noClasses().that()
		.resideInAPackage("..convert..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("org.springframework..", "dev.notioncli.api..", "dev.notioncli.app..")
		.because("변환기는 Spring 없이 golden 테스트로 검증할 수 있어야 한다");

	@ArchTest
	static final ArchRule convertUsesOnlyNotionModel = noClasses().that()
		.resideInAPackage("..convert..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("dev.notioncli.notion")
		.because("변환기는 Notion API 호출 코드가 아니라 notion.model만 알아야 한다");

	@ArchTest
	static final ArchRule notionDoesNotKnowConvert = noClasses().that()
		.resideInAPackage("..notion..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("dev.notioncli.convert..", "dev.notioncli.api..", "dev.notioncli.app..");

	@ArchTest
	static final ArchRule apiGoesThroughApp = noClasses().that()
		.resideInAPackage("..api..")
		.should()
		.dependOnClassesThat()
		.belongToAnyOf(NotionClient.class, BlockTreeLoader.class, ImageDownloader.class)
		.because("컨트롤러는 app 서비스를 거쳐야 한다");

	@ArchTest
	static final ArchRule imageKnowsNoOtherPackage = noClasses().that()
		.resideInAPackage("..image..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("dev.notioncli.convert..", "dev.notioncli.notion..", "dev.notioncli.api..",
				"dev.notioncli.app..")
		.because("이미지 다운로드와 zip 작성은 URL과 바이트만 다루고, 조회와 변환을 잇는 일은 app이 한다");

	@ArchTest
	static final ArchRule devtoolsIsNotUsedByApp = noClasses().that()
		.resideOutsideOfPackage("..devtools..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("..devtools..")
		.because("devtools는 개발용 명령이며 애플리케이션 코드가 쓰면 안 된다");

}
