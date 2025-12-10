# FISA-final 프로젝트 테스트 문서

## 개요

FISA-final 프로젝트는 Spring Boot 기반의 Java 애플리케이션으로, 사용자 로그인, 회원가입, 리포트 생성 등의 기능을 제공합니다. 이 문서는 프로젝트의 테스트 구조와 실행 방법을 설명합니다.

## 테스트 구조

### 테스트 디렉토리 구조

```
sample_app/
└── src/
    └── test/
        └── java/
            └── com/
                └── example/
                    └── demo/
                        ├── DemoApplicationTests.java          # 애플리케이션 컨텍스트 테스트
                        ├── api/
                        │   ├── ChatApiTest.java              # 챗봇 API 테스트 ⭐
                        │   └── ReportApiTest.java            # 리포트 API 테스트 ⭐
                        ├── controller/
                        │   └── LoginControllerTest.java       # 로그인 컨트롤러 테스트
                        └── service/
                            ├── LoginServiceTest.java          # 로그인 서비스 테스트
                            ├── SignupServiceTest.java         # 회원가입 서비스 테스트
                            ├── ReportGenerationServiceTest.java  # 리포트 생성 서비스 테스트 ⭐
                            └── LlmChatServiceTest.java        # LLM 챗봇 서비스 테스트 ⭐
```

## 테스트 프레임워크 및 도구

- **JUnit 5**: 테스트 프레임워크
- **Mockito**: Mock 객체 생성 및 검증
- **Spring Boot Test**: Spring 컨텍스트 테스트 지원
- **MockMvc**: 웹 계층 테스트 (컨트롤러)

## 테스트 실행 방법

### 전체 테스트 실행

```bash
cd sample_app
./gradlew test
```

### 특정 테스트 클래스 실행

```bash
./gradlew test --tests "com.example.demo.service.LoginServiceTest"
```

### 특정 테스트 메서드 실행

```bash
./gradlew test --tests "com.example.demo.service.LoginServiceTest.testLoginByUsername_WithLoanUser_ShouldReturnLoginResult"
```

### 테스트 리포트 확인

테스트 실행 후 리포트는 다음 경로에서 확인할 수 있습니다:

```
sample_app/build/reports/tests/test/index.html
```

## 테스트 상세 설명

### 1. DemoApplicationTests

**위치**: `src/test/java/com/example/demo/DemoApplicationTests.java`

**목적**: Spring Boot 애플리케이션 컨텍스트가 정상적으로 로드되는지 확인

**테스트 내용**:
- 애플리케이션 컨텍스트 로드 검증

**실행 예시**:
```bash
./gradlew test --tests "DemoApplicationTests"
```

### 2. LoginServiceTest

**위치**: `src/test/java/com/example/demo/service/LoginServiceTest.java`

**목적**: 로그인 서비스의 비즈니스 로직 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testLoginByUsername_WithLoanUser_ShouldReturnLoginResult` | loan_user 테이블을 통한 로그인 성공 |
| `testLoginByUsername_WithLoanUserButNoName_ShouldUseUserName` | loan_user에 이름이 없을 때 user의 이름 사용 |
| `testLoginByUsername_WithUserOnly_ShouldReturnLoginResult` | users 테이블 직접 조회 로그인 |
| `testLoginByUsername_WithNullUsername_ShouldReturnNull` | null 사용자명 처리 |
| `testLoginByUsername_WithEmptyUsername_ShouldReturnNull` | 빈 문자열 사용자명 처리 |
| `testLoginByUsername_WithWhitespace_ShouldTrim` | 공백 제거 처리 |
| `testLoginByUsername_UserNotFound_ShouldReturnNull` | 존재하지 않는 사용자 처리 |

**주요 검증 사항**:
- loan_user 테이블 우선 조회
- users 테이블 fallback 조회
- 이름 우선순위 (loan_user.name > user.name)
- null/빈 문자열 검증
- 공백 제거 처리

**실행 예시**:
```bash
./gradlew test --tests "LoginServiceTest"
```

### 3. SignupServiceTest

**위치**: `src/test/java/com/example/demo/service/SignupServiceTest.java`

**목적**: 회원가입 서비스의 비즈니스 로직 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testSignup_WithValidRequest_ShouldSaveLoanUser` | 정상 회원가입 처리 |
| `testSignup_WithLoanInterest_ShouldSaveLoanDetails` | 대출 정보 포함 회원가입 |
| `testSignup_WithExistingLoanUser_ShouldUpdate` | 기존 loan_user 업데이트 |
| `testSignup_WithNullEmail_ShouldThrowException` | null 이메일 검증 |
| `testSignup_WithEmptyEmail_ShouldThrowException` | 빈 이메일 검증 |
| `testSignup_WithNonExistentEmail_ShouldThrowException` | 존재하지 않는 이메일 검증 |
| `testSignup_WithInvalidJobType_ShouldSetNull` | 잘못된 직업 타입 처리 |
| `testSignup_WithInvalidLoanPurpose_ShouldSetNull` | 잘못된 대출 목적 처리 |
| `testSignup_WithoutLoanInterest_ShouldNotSaveLoanDetails` | 대출 관심 없을 때 처리 |

**주요 검증 사항**:
- 이메일 기반 사용자 검색
- loan_user 생성/업데이트
- 대출 정보 저장 (만원 단위 → 원 단위 변환)
- ENUM 값 검증 및 오류 처리
- 트랜잭션 처리

**실행 예시**:
```bash
./gradlew test --tests "SignupServiceTest"
```

### 4. LoginControllerTest

**위치**: `src/test/java/com/example/demo/controller/LoginControllerTest.java`

**목적**: 로그인 컨트롤러의 HTTP 요청/응답 처리 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testLoginPage_ShouldReturnLoginView` | 로그인 페이지 뷰 반환 |
| `testLogin_WithValidCredentials_ShouldRedirectToHome` | 정상 로그인 후 홈으로 리다이렉트 |
| `testLogin_WithInvalidUsername_ShouldRedirectToLogin` | 잘못된 사용자명 처리 |
| `testLogin_WithNullLoginResult_ShouldRedirectToLogin` | null 로그인 결과 처리 |
| `testLogin_WithException_ShouldRedirectToLogin` | 예외 발생 시 처리 |
| `testLogin_WithReportGenerationFailure_ShouldStillSucceed` | 리포트 생성 실패해도 로그인 성공 |
| `testLogout_ShouldInvalidateSession` | 로그아웃 시 세션 무효화 |
| `testLogin_WithEmptyName_ShouldUseDefaultMessage` | 이름이 없을 때 기본 메시지 사용 |

**주요 검증 사항**:
- HTTP 요청/응답 처리
- 세션 관리
- 리다이렉트 처리
- 플래시 속성 (Flash Attributes)
- 예외 처리
- 리포트 생성 비동기 처리

**실행 예시**:
```bash
./gradlew test --tests "LoginControllerTest"
```

### 5. ReportGenerationServiceTest

**위치**: `src/test/java/com/example/demo/service/ReportGenerationServiceTest.java`

**목적**: 리포트 생성 서비스의 비동기 처리 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testGenerateReportAsync_ShouldCallLlmReportService` | 비동기 리포트 생성 호출 검증 |
| `testGenerateReportAsync_WithException_ShouldNotThrow` | 예외 발생 시에도 정상 완료 |
| `testGenerateReportAsync_ShouldUseCorrectQuarter` | 올바른 분기 정보 전달 검증 |

**주요 검증 사항**:
- 비동기 리포트 생성 (`@Async`)
- `CompletableFuture` 처리
- 예외 발생 시에도 백그라운드 작업 완료
- LLM 리포트 서비스 호출

**실행 예시**:
```bash
./gradlew test --tests "ReportGenerationServiceTest"
```

### 6. LlmChatServiceTest

**위치**: `src/test/java/com/example/demo/service/LlmChatServiceTest.java`

**목적**: LLM 챗봇 서비스의 HTTP 통신 및 응답 처리 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testSendMessage_WithValidResponse_ShouldReturnChatResponse` | 정상 응답 처리 |
| `testSendMessage_WithNullSessionId_ShouldUseDefault` | 세션 ID가 null일 때 기본값 사용 |
| `testSendMessage_WithEmptySources_ShouldReturnEmptyList` | 소스가 없을 때 빈 리스트 반환 |
| `testSendMessage_WithConnectionRefused_ShouldThrowException` | 연결 거부 예외 처리 |
| `testSendMessage_WithTimeout_ShouldThrowException` | 타임아웃 예외 처리 |
| `testSendMessage_WithServerError_ShouldThrowException` | 서버 오류 예외 처리 |
| `testChatResponse_Constructor_ShouldHandleNullSources` | null 소스 처리 |

**주요 검증 사항**:
- Python LLM 서비스와의 HTTP 통신
- RestTemplate 사용
- 응답 파싱 및 변환
- 예외 처리 (연결 오류, 타임아웃, 서버 오류)
- 세션 ID 기본값 처리

**실행 예시**:
```bash
./gradlew test --tests "LlmChatServiceTest"
```

### 7. ChatApiTest

**위치**: `src/test/java/com/example/demo/api/ChatApiTest.java`

**목적**: 챗봇 API 엔드포인트의 HTTP 요청/응답 처리 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testSendMessage_WithValidRequest_ShouldReturnOk` | 정상 요청 처리 |
| `testSendMessage_WithException_ShouldReturnInternalServerError` | 예외 발생 시 500 에러 반환 |
| `testSendMessage_WithNullSources_ShouldReturnEmptyList` | 소스가 null일 때 빈 리스트 반환 |

**주요 검증 사항**:
- REST API 엔드포인트 처리
- HTTP 상태 코드 검증
- 응답 DTO 변환
- 예외 처리 및 에러 응답

**실행 예시**:
```bash
./gradlew test --tests "ChatApiTest"
```

### 8. ReportApiTest

**위치**: `src/test/java/com/example/demo/api/ReportApiTest.java`

**목적**: 리포트 API 엔드포인트의 HTTP 요청/응답 처리 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testGenerateReport_WithValidRequest_ShouldReturnOk` | 리포트 생성 성공 |
| `testGenerateReport_WithException_ShouldReturnInternalServerError` | 리포트 생성 실패 시 에러 반환 |
| `testDownloadReportPdf_WithValidUserId_ShouldReturnPdf` | PDF 다운로드 성공 |
| `testDownloadReportPdf_WithIOException_ShouldReturnError` | PDF 생성 실패 시 에러 반환 |
| `testDownloadReportPdf_WithGeneralException_ShouldReturnError` | 일반 예외 처리 |
| `testDownloadReportPdf_ShouldSetCorrectHeaders` | HTTP 헤더 설정 검증 (Content-Type, Content-Disposition, Content-Length) |
| `testDownloadReportPdf_FileNameShouldContainDate` | 파일명에 날짜 포함 검증 |
| `testDownloadReportPdf_WithLargePdf_ShouldHandleCorrectly` | 대용량 PDF 처리 검증 |

**주요 검증 사항**:
- 리포트 생성 API 엔드포인트
- PDF 다운로드 API 엔드포인트
- HTTP 헤더 설정 (Content-Type, Content-Disposition, Content-Length)
- 파일명 생성 로직 (날짜 형식, 해시값 포함)
- 대용량 파일 처리
- 예외 처리

**실행 예시**:
```bash
./gradlew test --tests "ReportApiTest"
```

### 9. PdfServiceTest

**위치**: `src/test/java/com/example/demo/service/PdfServiceTest.java`

**목적**: PDF 서비스의 HTML → PDF 변환 로직 검증

**테스트 케이스**:

| 테스트 메서드 | 설명 |
|-------------|------|
| `testConvertHtmlToPdf_WithInvalidUrl_ShouldThrowIOException` | 잘못된 URL 처리 |
| `testConvertHtmlToPdf_WithNullUrl_ShouldThrowException` | null URL 처리 |
| `testConvertHtmlToPdf_WithEmptyUrl_ShouldThrowException` | 빈 URL 처리 |
| `testConvertHtmlToPdf_StructureValidation` | 메서드 구조 검증 |

**주요 검증 사항**:
- URL 유효성 검증
- 예외 처리 (IOException)
- 메서드 시그니처 검증

**참고**: 
- 실제 WebDriver를 사용하는 통합 테스트는 별도로 필요합니다.
- 단위 테스트는 예외 처리 및 메서드 호출 흐름을 검증합니다.
- 통합 테스트에서는 실제 HTML 페이지를 PDF로 변환하는 과정을 검증해야 합니다.

**실행 예시**:
```bash
./gradlew test --tests "PdfServiceTest"
```

## Mock 객체 사용

모든 테스트는 Mockito를 사용하여 외부 의존성을 격리합니다:

- **UserRepository**: 사용자 데이터 조회 Mock
- **LoanUserRepository**: 대출 사용자 데이터 조회 Mock
- **ReportGenerationService**: 리포트 생성 서비스 Mock
- **HttpSession**: HTTP 세션 Mock

## 테스트 커버리지

현재 테스트 커버리지는 다음 영역을 포함합니다:

- ✅ 서비스 계층 비즈니스 로직
  - 로그인 서비스
  - 회원가입 서비스
  - 리포트 생성 서비스 (비동기 처리)
  - LLM 챗봇 서비스
- ✅ 컨트롤러 계층 HTTP 처리
  - 로그인 컨트롤러
  - 챗봇 API
  - 리포트 API (생성 및 PDF 다운로드)
- ✅ 엣지 케이스 및 예외 처리
  - 네트워크 오류 (연결 거부, 타임아웃)
  - 서버 오류 처리
  - 데이터 검증 실패
- ✅ 데이터 검증 로직
  - 사용자명, 이메일 검증
  - 대출 정보 검증
- ✅ PDF 생성 기능
  - HTML → PDF 변환
  - 파일명 생성 (날짜, 해시값 포함)
  - HTTP 헤더 설정 (Content-Type, Content-Disposition, Content-Length)

## 테스트 실행 전 요구사항

1. **데이터베이스 설정**: 테스트용 데이터베이스 설정이 필요합니다 (현재는 실제 DB 연결)
2. **의존성 설치**: Gradle이 모든 의존성을 다운로드해야 합니다
3. **Java 버전**: Java 17 이상 필요

## CI/CD 통합

### GitHub Actions 예시

```yaml
name: Test

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Set up JDK 17
        uses: actions/setup-java@v2
        with:
          java-version: '17'
      - name: Run tests
        run: ./gradlew test
```

## 문제 해결

### 테스트 실행 실패 시

1. **의존성 문제**: `./gradlew clean build` 실행
2. **데이터베이스 연결 오류**: 테스트용 데이터베이스 설정 확인
3. **포트 충돌**: 다른 애플리케이션이 사용 중인 포트 확인

### 일반적인 오류

- **ClassNotFoundException**: 의존성 다운로드 문제
- **Connection refused**: 데이터베이스 연결 설정 확인
- **Test timeout**: 테스트 타임아웃 설정 조정

## 향후 개선 사항

- [ ] 통합 테스트 추가 (실제 데이터베이스 사용)
- [ ] 테스트 커버리지 리포트 자동 생성
- [ ] 성능 테스트 추가
- [ ] API 문서 기반 테스트 (Contract Testing)
- [ ] 테스트용 인메모리 데이터베이스 사용 (H2)

## 참고 자료

- [JUnit 5 공식 문서](https://junit.org/junit5/docs/current/user-guide/)
- [Mockito 공식 문서](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)
- [Spring Boot Testing 공식 문서](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.testing)

## 작성자 및 업데이트
- 작성자: [rainingcodes](https://github.com/RainingCodes)
- 작성일: 2025년 12월 9일
- 최종 업데이트: 2025년 12월 9일
