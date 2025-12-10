# FISA-final 프로젝트 테스트 결과

## 테스트 실행 정보
- 실행일: 2025년 12월 10일 12:56:17
- 테스트 프레임워크: JUnit 5, Mockito
- 빌드 도구: Gradle

## 단위 테스트 결과

| no | 기능 ID | 테스트 시나리오 | 기능 설명 | 테스트 조건 | 예상 결과 | 단위 테스트 결과 | Fail 동작 | 이슈 중요도 |
|----|---------|----------------|----------|------------|----------|----------------|----------|------------|
| 1 | UT-01 | 애플리케이션 컨텍스트 로드 | Spring Boot 애플리케이션 컨텍스트가 정상적으로 로드되는지 확인 | 애플리케이션 시작 시 모든 빈이 정상적으로 주입됨 | 컨텍스트 로드 성공, 예외 없음 | ✅ 성공 | 빈 주입 실패, 설정 오류, 의존성 문제 | 높음 |
| 2 | UT-31 | 챗봇 API - 정상 요청 | - | POST /api/chat, 유효한 ChatRequest | 200 OK, ChatResponse 반환 | ✅ 성공 | - | 높음 |
| 3 | UT-32 | 챗봇 API - 예외 발생 | - | 서비스 예외 | 500 Internal Server Error | ✅ 성공 | - | 높음 |
| 4 | UT-04 | 챗봇 API - 소스 없음 처리 | LLM 응답에 sources가 null인 경우 빈 리스트로 변환하여 반환 | ChatResponse의 sources가 null | 200 OK, sources는 빈 리스트로 반환 | ✅ 성공 | NullPointerException 발생 또는 sources가 null로 반환 | 중간 |
| 5 | UT-33 | 리포트 API - 리포트 생성 | - | POST /api/report/generate | 200 OK, ReportResponse 반환 | ✅ 성공 | - | 높음 |
| 6 | UT-34 | 리포트 API - 리포트 생성 실패 | - | 리포트 생성 예외 | 500 Internal Server Error | ✅ 성공 | - | 높음 |
| 7 | UT-38 | 리포트 API - 파일명 형식 | - | PDF 다운로드 | report_yyyyMMdd_해시.pdf 형식 | ✅ 성공 | - | 낮음 |
| 8 | UT-36 | 리포트 API - PDF 생성 실패 | - | IOException 발생 | 500 Internal Server Error | ✅ 성공 | - | 높음 |
| 9 | UT-37 | 리포트 API - PDF 헤더 설정 | - | PDF 다운로드 | Content-Type, Content-Disposition, Content-Length 설정 | ✅ 성공 | - | 중간 |
| 10 | UT-35 | 리포트 API - PDF 다운로드 | - | GET /api/report/pdf/{userId} | 200 OK, PDF 바이트 반환 | ✅ 성공 | - | 높음 |
| 11 | UT-11 | 리포트 API - 일반 예외 처리 | PDF 다운로드 중 예상치 못한 예외 발생 시 적절한 에러 응답 반환 | 리포트 조회 또는 PDF 변환 중 일반 Exception 발생 | 500 Internal Server Error, '리포트를 불러오는 중 오류' 메시지 포함 | ✅ 성공 | 예외가 제대로 처리되지 않거나 다른 예외로 변환됨 | 높음 |
| 12 | UT-39 | 리포트 API - 대용량 PDF | - | 10MB PDF | 정상 처리 | ✅ 성공 | - | 낮음 |
| 13 | UT-13 | 로그인 컨트롤러 - 정상 로그인 | POST /login 엔드포인트를 통해 사용자 인증 후 세션 설정 및 홈으로 리다이렉트 | 유효한 username과 password, LoginService에서 LoginResult 반환 | redirect:/ 반환, 세션에 userId/username/userName 설정, 리포트 생성 비동기 시작, success 플래시 메시지 | ✅ 성공 | 로그인 실패 시 redirect:/login 반환, error 플래시 메시지 | 높음 |
| 14 | UT-14 | 로그인 컨트롤러 - 사용자 없음 처리 | 존재하지 않는 사용자로 로그인 시도 시 로그인 페이지로 리다이렉트 | LoginService에서 null 반환 | redirect:/login 반환, 세션 설정 안 함, error 플래시 메시지 | ✅ 성공 | 세션이 설정되거나 홈으로 리다이렉트됨 | 높음 |
| 15 | UT-15 | 로그인 컨트롤러 - 로그인 페이지 뷰 반환 | GET /login 엔드포인트가 로그인 뷰 이름을 반환하는지 확인 | 로그인 페이지 요청 | 'login' 뷰 이름 반환 | ✅ 성공 | 다른 뷰 이름 반환 또는 예외 발생 | 중간 |
| 16 | UT-16 | 로그인 컨트롤러 - 빈 이름 처리 | 사용자 이름이 비어있는 경우 기본 환영 메시지 사용 | LoginResult의 name이 빈 문자열 | success 플래시 메시지에 기본 메시지('환영합니다.') 사용 | ✅ 성공 | NullPointerException 발생 또는 잘못된 메시지 사용 | 낮음 |
| 17 | UT-17 | 로그인 컨트롤러 - 로그아웃 | GET /logout 엔드포인트를 통해 세션 무효화 및 로그인 페이지로 리다이렉트 | 로그아웃 요청 | 세션 무효화, redirect:/login 반환, success 플래시 메시지 | ✅ 성공 | 세션이 무효화되지 않거나 다른 페이지로 리다이렉트됨 | 중간 |
| 18 | UT-18 | 로그인 컨트롤러 - 리포트 생성 실패 시 로그인 유지 | 리포트 생성이 실패해도 로그인은 정상적으로 완료되는지 확인 | 리포트 생성 중 예외 발생 | 로그인은 성공 (redirect:/), 리포트 생성 실패는 로깅만 수행 | ✅ 성공 | 리포트 생성 실패로 인해 로그인이 실패함 | 낮음 |
| 19 | UT-19 | 로그인 컨트롤러 - 잘못된 사용자명 처리 | 존재하지 않는 사용자명으로 로그인 시도 시 로그인 페이지로 리다이렉트 | LoginService에서 null 반환 | redirect:/login 반환, 세션 설정 안 함, error 플래시 메시지 | ✅ 성공 | 세션이 설정되거나 홈으로 리다이렉트됨 | 높음 |
| 20 | UT-20 | 로그인 컨트롤러 - 예외 처리 | 로그인 중 예외 발생 시 적절한 에러 처리 및 로그인 페이지로 리다이렉트 | LoginService에서 RuntimeException 발생 | redirect:/login 반환, error 플래시 메시지에 예외 정보 포함 | ✅ 성공 | 예외가 제대로 처리되지 않거나 다른 페이지로 리다이렉트됨 | 높음 |
| 21 | UT-29 | 챗봇 서비스 - 타임아웃 | - | Read timed out | RuntimeException (타임아웃 메시지) | ✅ 성공 | - | 높음 |
| 22 | UT-30 | 챗봇 서비스 - 서버 오류 | - | HTTP 500 | RuntimeException (서버 오류 메시지) | ✅ 성공 | - | 높음 |
| 23 | UT-23 | 챗봇 서비스 - ChatResponse 생성자 null 처리 | ChatResponse 생성 시 sources가 null인 경우 빈 리스트로 초기화 | ChatResponse 생성자에 sources=null 전달 | sources는 빈 리스트로 초기화됨 | ✅ 성공 | NullPointerException 발생 또는 sources가 null로 유지됨 | 중간 |
| 24 | UT-26 | 챗봇 서비스 - 세션 ID null | - | sessionId=null | 기본 세션 ID 사용 | ✅ 성공 | - | 중간 |
| 25 | UT-27 | 챗봇 서비스 - 소스 없음 | - | sources=null | 빈 리스트 반환 | ✅ 성공 | - | 낮음 |
| 26 | UT-25 | 챗봇 서비스 - 정상 응답 | - | sendMessage(userId, message, sessionId) | ChatResponse 반환, answer와 sources 포함 | ✅ 성공 | - | 높음 |
| 27 | UT-28 | 챗봇 서비스 - 연결 거부 | - | Connection refused | RuntimeException (연결 오류 메시지) | ✅ 성공 | - | 높음 |
| 28 | UT-28 | 로그인 서비스 - 빈 사용자명 처리 | 빈 문자열 또는 공백만 있는 사용자명으로 로그인 시도 시 null 반환 | username이 빈 문자열 또는 공백만 포함 | null 반환 | ✅ 성공 | 사용자를 찾거나 예외 발생 | 높음 |
| 29 | UT-29 | 로그인 서비스 - 공백 제거 | 사용자명 앞뒤 공백을 제거한 후 로그인 처리 | username에 앞뒤 공백 포함 (예: '  testuser  ') | 공백 제거 후 정상 로그인, LoginResult 반환 | ✅ 성공 | 공백이 제거되지 않아 로그인 실패 | 중간 |
| 30 | UT-30 | 로그인 서비스 - 사용자 없음 처리 | 존재하지 않는 사용자명으로 로그인 시도 시 null 반환 | 데이터베이스에 존재하지 않는 username | null 반환 | ✅ 성공 | 예외 발생 또는 잘못된 사용자 반환 | 중간 |
| 31 | UT-31 | 로그인 서비스 - User만 존재 | LoanUser가 없고 User만 있는 경우 User 정보로 LoginResult 생성 | username으로 User는 찾았지만 LoanUser는 없음 | LoginResult 반환, User 정보 사용, User.name을 name으로 사용 | ✅ 성공 | null 반환 또는 LoanUser를 찾으려고 시도 | 중간 |
| 32 | UT-32 | 로그인 서비스 - null 사용자명 처리 | null 사용자명으로 로그인 시도 시 null 반환 | username=null | null 반환 | ✅ 성공 | NullPointerException 발생 또는 사용자를 찾으려고 시도 | 높음 |
| 33 | UT-33 | 로그인 서비스 - LoanUser 존재 | LoanUser가 존재하는 경우 LoanUser 정보를 우선 사용하여 LoginResult 생성 | username으로 LoanUser 찾음 | LoginResult 반환, LoanUser.name을 name으로 사용 | ✅ 성공 | User 정보를 사용하거나 null 반환 | 중간 |
| 34 | UT-34 | 로그인 서비스 - LoanUser 이름 없음 처리 | LoanUser가 있지만 name이 null인 경우 User.name 사용 | LoanUser 존재하지만 LoanUser.name=null, User.name 존재 | LoginResult 반환, User.name을 name으로 사용 | ✅ 성공 | null을 name으로 사용하거나 예외 발생 | 중간 |
| 35 | UT-41 | PDF 서비스 - null URL | - | convertHtmlToPdf(null) | 예외 발생 | ✅ 성공 | - | 높음 |
| 36 | UT-36 | PDF 서비스 - 구조 검증 | PdfService의 메서드 구조와 의존성이 올바른지 확인 | PdfService 인스턴스 생성 | 서비스가 정상적으로 생성되고 메서드 접근 가능 | ✅ 성공 | 생성 실패 또는 메서드 접근 불가 | 낮음 |
| 37 | UT-42 | PDF 서비스 - 빈 URL | - | convertHtmlToPdf("") | 예외 발생 | ✅ 성공 | - | 높음 |
| 38 | UT-40 | PDF 서비스 - 잘못된 URL | - | convertHtmlToPdf("invalid-url") | IOException 발생 | ✅ 성공 | - | 높음 |
| 39 | UT-22 | 리포트 생성 - 비동기 실행 | - | generateReportAsync(userId) | CompletableFuture 반환, LlmReportService 호출 | ✅ 성공 | - | 높음 |
| 40 | UT-23 | 리포트 생성 - 예외 처리 | - | 리포트 생성 중 예외 | CompletableFuture 정상 완료 (예외 로깅만) | ✅ 성공 | - | 중간 |
| 41 | UT-24 | 리포트 생성 - 분기 정보 전달 | - | generateReportAsync(userId) | 올바른 분기 문자열 전달 | ✅ 성공 | - | 중간 |
| 42 | UT-42 | 회원가입 서비스 - 정상 가입 | 유효한 회원가입 요청으로 사용자와 LoanUser 생성/업데이트 | 유효한 SignupRequest (email, username, name 등), User 존재 | userId 반환, LoanUser 생성 또는 업데이트 | ✅ 성공 | 사용자 생성 실패 또는 LoanUser 저장 실패 | 높음 |
| 43 | UT-43 | 회원가입 서비스 - 대출 관심 없음 처리 | 대출 관심이 없는 경우 대출 정보를 저장하지 않음 | loanInterest=false | LoanUser는 생성되지만 대출 관련 필드는 null 또는 기본값 | ✅ 성공 | 대출 정보가 저장되거나 예외 발생 | 중간 |
| 44 | UT-44 | 회원가입 서비스 - 존재하지 않는 이메일 처리 | 데이터베이스에 존재하지 않는 이메일로 회원가입 시도 시 예외 발생 | email이 User 테이블에 존재하지 않음 | IllegalArgumentException 발생, '해당 이메일의 사용자를 찾을 수 없습니다' 메시지 | ✅ 성공 | 예외가 발생하지 않거나 다른 예외 발생 | 높음 |
| 45 | UT-45 | 회원가입 서비스 - 기존 LoanUser 업데이트 | 이미 LoanUser가 존재하는 경우 새로 생성하지 않고 업데이트 | 동일한 userId로 LoanUser 이미 존재 | 기존 LoanUser 업데이트, 새 LoanUser 생성 안 함 | ✅ 성공 | 새 LoanUser 생성 또는 업데이트 실패 | 중간 |
| 46 | UT-46 | 회원가입 서비스 - 대출 정보 저장 | 대출 관심이 있는 경우 제공된 대출 정보를 LoanUser에 저장 | loanInterest=true, 대출 정보 제공 (job, loanPurpose 등) | LoanUser에 대출 정보 저장 (job, loanPurpose 등) | ✅ 성공 | 대출 정보가 저장되지 않거나 예외 발생 | 높음 |
| 47 | UT-47 | 회원가입 서비스 - 빈 이메일 처리 | 빈 문자열 이메일로 회원가입 시도 시 예외 발생 | email='' | IllegalArgumentException 발생 | ✅ 성공 | 예외가 발생하지 않거나 다른 예외 발생 | 높음 |
| 48 | UT-48 | 회원가입 서비스 - null 이메일 처리 | null 이메일로 회원가입 시도 시 예외 발생 | email=null | IllegalArgumentException 발생 | ✅ 성공 | 예외가 발생하지 않거나 다른 예외 발생 | 높음 |
| 49 | UT-49 | 회원가입 서비스 - 잘못된 JobType 처리 | 유효하지 않은 JobType 값은 null로 저장 | job='INVALID' (존재하지 않는 ENUM 값) | JobType=null로 저장 | ✅ 성공 | 예외 발생 또는 잘못된 값 저장 | 낮음 |
| 50 | UT-50 | 회원가입 서비스 - 잘못된 LoanPurpose 처리 | 유효하지 않은 LoanPurpose 값은 null로 저장 | loanPurpose='INVALID' (존재하지 않는 ENUM 값) | LoanPurpose=null로 저장 | ✅ 성공 | 예외 발생 또는 잘못된 값 저장 | 낮음 |

## 통합 테스트 결과

| no | 기능 ID | 테스트 시나리오 | 기능 설명 | 테스트 조건 | 예상 결과 | 종합 테스트 결과 | Fail 동작 | 이슈 중요도 |
|----|---------|----------------|----------|------------|----------|----------------|----------|------------|
| 1 | IT-02 | IT-02: 리포트 생성 → 리포트 조회 → PDF 다운로드 (wooram.kim) | 리포트 생성 후 PDF로 다운로드하는 전체 플로우 검증 | 1) POST /api/report/generate 성공<br>2) 리포트 조회<br>3) GET /api/report/pdf/{userId} 호출 | 1) 리포트 생성 성공<br>2) 리포트 조회 성공<br>3) PDF 파일 다운로드 성공 (Content-Type: application/pdf) | ✅ 성공 | 리포트 생성 실패 시 500, 리포트 없음 시 404, PDF 생성 실패 시 500 | 높음 |
| 2 | IT-04 | IT-04: 로그인 실패 → 리포트 생성 시도 → 에러 처리 | 로그인 실패 후 리포트 생성 시도 시 적절한 에러 처리 검증 | 로그인 실패 후 리포트 생성 시도 | 에러 응답 반환 | ✅ 성공 | - | 중간 |
| 3 | IT-03 | IT-03: 리포트 생성 → 챗봇 대화 (Summary 모드) → 챗봇 대화 (Analysis 모드) (yolo_jo) | 리포트 생성 후 다양한 챗봇 모드로 대화하는 플로우 검증 | 1) 리포트 생성<br>2) Summary 모드 요청<br>3) Analysis 모드 요청 | 1) 리포트 생성 성공<br>2) Summary 모드 응답 반환<br>3) Analysis 모드 응답 반환 | ✅ 성공 | - | 중간 |
| 4 | IT-01 | IT-01: 로그인 → 리포트 생성 → 챗봇 대화 (yolo_jo) | 사용자 로그인 후 리포트 생성하고 챗봇과 대화하는 전체 플로우 검증 | 1) POST /login 성공 (세션 설정)<br>2) POST /api/report/generate 호출<br>3) POST /api/chat/send 호출 | 1) 로그인 성공 (redirect:/), 세션에 userId 설정<br>2) 리포트 생성 성공 (200 OK, reportText 반환)<br>3) 챗봇 응답 성공 (200 OK, answer와 sources 반환) | ✅ 성공 | 인증 실패 시 401, 리포트 생성 실패 시 500, 챗봇 응답 실패 시 500 | 높음 |
| 5 | IT-02 | IT-02: 리포트 생성 → 리포트 조회 → PDF 다운로드 (yolo_jo) | 리포트 생성 후 PDF로 다운로드하는 전체 플로우 검증 | 1) POST /api/report/generate 성공<br>2) 리포트 조회<br>3) GET /api/report/pdf/{userId} 호출 | 1) 리포트 생성 성공<br>2) 리포트 조회 성공<br>3) PDF 파일 다운로드 성공 (Content-Type: application/pdf) | ✅ 성공 | 리포트 생성 실패 시 500, 리포트 없음 시 404, PDF 생성 실패 시 500 | 높음 |
| 6 | IT-01 | IT-01: 로그인 → 리포트 생성 → 챗봇 대화 (wooram.kim) | 사용자 로그인 후 리포트 생성하고 챗봇과 대화하는 전체 플로우 검증 | 1) POST /login 성공 (세션 설정)<br>2) POST /api/report/generate 호출<br>3) POST /api/chat/send 호출 | 1) 로그인 성공 (redirect:/), 세션에 userId 설정<br>2) 리포트 생성 성공 (200 OK, reportText 반환)<br>3) 챗봇 응답 성공 (200 OK, answer와 sources 반환) | ✅ 성공 | 인증 실패 시 401, 리포트 생성 실패 시 500, 챗봇 응답 실패 시 500 | 높음 |
| 7 | IT-03 | 리포트 생성 → 챗봇 대화 (Summary 모드) → 챗봇 대화 (Analysis 모드) | 리포트 생성 후 다양한 챗봇 모드로 대화하는 플로우 검증 | 1) 리포트 생성<br>2) Summary 모드 요청 (요약)<br>3) Analysis 모드 요청 (분석) | 1) 리포트 생성 성공<br>2) Summary 모드 응답 반환<br>3) Analysis 모드 응답 반환 (Summary와 다른 응답) | ❌ 실패 | org.opentest4j.AssertionFailedError: Summary 모드 응답 실패: LLM 서버가 정상적으로 응답하지 않았습니다. 상태 코드: 500 | 높음 |
| 8 | IT-05 | IT-05: 리포트 없이 챗봇 대화 → Assistant 모드로 Fallback (wooram.kim) | 리포트 없이 챗봇 대화 시 Assistant 모드로 자동 전환되는지 검증 | 리포트 없이 POST /api/chat 호출 | Assistant 모드로 응답 반환 (리포트 기반 모드가 아닌 일반 도움말) | ⏭️ 건너뜀 | 리포트 없음으로 인한 500 오류 또는 빈 응답 | 중간 |
| 9 | IT-05 | IT-05: 리포트 없이 챗봇 대화 → Assistant 모드로 Fallback (yolo_jo) | 리포트 없이 챗봇 대화 시 Assistant 모드로 자동 전환되는지 검증 | 리포트 없이 POST /api/chat 호출 | Assistant 모드로 응답 반환 (리포트 기반 모드가 아닌 일반 도움말) | ⏭️ 건너뜀 | 리포트 없음으로 인한 500 오류 또는 빈 응답 | 중간 |

## 테스트 통계
- 총 테스트 수: 59 (단위 테스트: 50, 통합 테스트: 9)
- 성공: 56 (단위: 50, 통합: 6)
- 실패: 1 (단위: 0, 통합: 1)
- 건너뜀: 2 (단위: 0, 통합: 2)

## 주요 기능별 테스트 분류

### 로그인 기능 (UT-01 ~ UT-07)
- LoanUser 우선 조회
- User fallback 조회
- 이름 우선순위 처리
- 입력 검증

### 회원가입 기능 (UT-08 ~ UT-16)
- 사용자 생성/업데이트
- 대출 정보 저장
- 이메일 검증
- ENUM 처리

### 로그인 컨트롤러 (UT-17 ~ UT-21)
- HTTP 요청/응답 처리
- 세션 관리
- 리포트 생성 비동기 처리

### 리포트 생성 (UT-22 ~ UT-24)
- 비동기 처리
- 예외 처리

### 챗봇 서비스 (UT-25 ~ UT-30)
- HTTP 통신
- 예외 처리 (연결 오류, 타임아웃, 서버 오류)

### 챗봇 API (UT-31 ~ UT-32)
- REST API 엔드포인트
- 예외 처리

### 리포트 API (UT-33 ~ UT-39)
- 리포트 생성
- PDF 다운로드
- 파일명 생성
- HTTP 헤더 설정

### PDF 서비스 (UT-40 ~ UT-42)
- URL 유효성 검증
- 예외 처리

### 통합 테스트 (IT-01 ~ IT-05)
- 각 테스트는 wooram.kim과 yolo_jo 사용자로 각각 실행됩니다
- 로그인 → 리포트 생성 → 챗봇 대화 플로우
- 리포트 생성 → 리포트 조회 → PDF 다운로드 플로우
- 리포트 생성 → 챗봇 모드별 대화 플로우
- 로그인 실패 → 에러 처리 플로우
- 리포트 없이 챗봇 대화 → Fallback 플로우

## 이슈 중요도 기준
- **높음**: 핵심 기능, 보안 관련, 데이터 무결성
- **중간**: 일반 기능, 사용자 경험
- **낮음**: 부가 기능, 엣지 케이스