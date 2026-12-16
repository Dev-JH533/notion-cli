package dev.notioncli;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;

import dev.notioncli.convert.BlockRenderer;

/**
 * 패키지 경계와 백엔드 작성 관례. 경계의 이유는 docs/architecture.md, 관례의 이유는 docs/backend-conventions.md를
 * 본다.
 */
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
		.dependOnClassesThat(resideInAnyPackage("dev.notioncli.notion..", "dev.notioncli.image..")
			.and(not(assignableTo(RuntimeException.class))))
		.because("컨트롤러는 app 서비스를 거쳐야 한다. notion, image에서는 HTTP 응답으로 바꿀 예외 클래스만 참조한다");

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

	// ---- 백엔드 작성 관례 (docs/backend-conventions.md) ----

	@ArchTest
	static final ArchRule webAnnotationsOnlyInApi = classes().that()
		.areAnnotatedWith(RestController.class)
		.or()
		.areAnnotatedWith(Controller.class)
		.or()
		.areAnnotatedWith(RestControllerAdvice.class)
		.or()
		.areAnnotatedWith(ControllerAdvice.class)
		.should()
		.resideInAPackage("dev.notioncli.api..")
		.because("HTTP 입출력은 api 패키지에만 둔다");

	@ArchTest
	static final ArchRule exceptionHandlersOnlyInAdvice = methods().that()
		.areAnnotatedWith(ExceptionHandler.class)
		.should()
		.beDeclaredInClassesThat()
		.areAnnotatedWith(RestControllerAdvice.class)
		.because("예외 → HTTP 응답 변환은 @RestControllerAdvice 한 곳에서 한다. 컨트롤러마다 처리하지 않는다");

	@ArchTest
	static final ArchRule noResponseStatusException = noClasses().should()
		.dependOnClassesThat()
		.areAssignableTo(ResponseStatusException.class)
		.because("상태 코드는 서비스나 컨트롤러가 정하지 않는다. 도메인 예외를 던지고 ApiExceptionHandler가 상태 코드를 정한다");

	@ArchTest
	static final ArchRule exceptionsAreUnchecked = classes().that()
		.resideInAPackage("dev.notioncli..")
		.and()
		.areAssignableTo(Exception.class)
		.should()
		.beAssignableTo(RuntimeException.class)
		.because("프로젝트 예외는 RuntimeException을 상속하고 메시지는 사용자에게 보여 줄 한국어 문장으로 쓴다");

	@ArchTest
	static final ArchRule servicesOnlyInApp = classes().that()
		.areAnnotatedWith(Service.class)
		.should()
		.resideInAPackage("dev.notioncli.app..")
		.andShould()
		.haveSimpleNameEndingWith("Service")
		.because("@Service는 조회, 변환, 다운로드를 잇는 app 계층에만 쓴다. notion, image는 @Component를 쓴다");

	@ArchTest
	static final ArchRule noFieldInjection = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION
		.because("의존성은 생성자로 받는다. 테스트 대역은 package-private 생성자로 넣는다");

	@ArchTest
	static final ArchRule noImplSuffix = noClasses().should()
		.haveSimpleNameEndingWith("Impl")
		.because("구현이 하나뿐인 클래스에 인터페이스를 만들지 않는다");

	@ArchTest
	static final ArchRule renderersLiveInRendererPackage = classes().that()
		.implement(BlockRenderer.class)
		.should()
		.resideInAPackage("dev.notioncli.convert.renderer..")
		.andShould()
		.haveSimpleNameEndingWith("Renderer")
		.because("블록 유형 변환기는 convert.renderer에 <유형>Renderer 이름으로 둔다");

}
