# FISA 프로젝트 통합

FISA-final (Java/Spring Boot)과 LLM (Python/FastAPI) 프로젝트가 통합되었습니다.

## 🎯 통합 개요

이 통합을 통해 Java Spring Boot 애플리케이션에서 Python FastAPI 서비스의 AI 리포트 생성 및 챗봇 기능을 사용할 수 있습니다.

## 📂 프로젝트 구조

```
git/
├── fisa/
│   └── FISA-final/          # Java/Spring Boot 애플리케이션
│       └── sample_app/
│           └── src/main/java/com/example/demo/
│               ├── service/
│               │   ├── LlmReportService.java      # Python 서비스 호출 클라이언트
│               │   └── LlmChatService.java        # 챗봇 서비스 호출 클라이언트
│               ├── api/
│               │   ├── ReportApi.java             # 리포트 생성 REST API
│               │   └── ChatApi.java               # 챗봇 REST API
│               └── controller/
│                   └── PageController.java        # 리포트/챗봇 페이지 컨트롤러
│
└── LLM/                 # Python/FastAPI 서비스 (루트 레벨)
    ├── app/
    │   ├── main.py                            # FastAPI 메인 서비스
    │   ├── api/
    │   │   └── wooram_chat.py                 # 챗봇 API 엔드포인트
    │   ├── crud/
    │   │   └── report.py                      # 리포트 CRUD 작업
    │   └── pipelines/
    │       ├── line1_predict.py               # 신용 예측 파이프라인
    │       ├── line2_compare.py               # 데이터 비교 파이프라인
    │       ├── line3_report_draft.py          # 리포트 초안 생성
    │       └── line4_report.py                # 최종 HTML 리포트 생성
    └── scripts/
        └── start_service.sh                   # 서비스 자동 실행 스크립트
```

## 🚀 빠른 시작

### 1. Python 서비스 실행

#### 방법 1: 자동 실행 스크립트 사용 (권장)

```bash
cd LLM
./start_service.sh
```

스크립트가 다음을 자동으로 처리합니다:
- Ollama 설치 및 서비스 확인
- 필요한 LLM 모델 자동 다운로드
- 가상환경 생성
- 패키지 설치
- 서비스 실행

#### 방법 2: 수동 실행

```bash
cd LLM
python3 -m venv .venv
source .venv/bin/activate  # Linux/Mac
pip install -r requirements.txt
python app/dummy_stats.py  # 최초 1회만 실행
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

### 2. Java 애플리케이션 실행

```bash
cd FISA-final/sample_app
./gradlew bootRun
```

### 3. 데이터베이스 설정

회원가입 및 로그인 기능을 사용하려면 데이터베이스 테이블을 생성해야 합니다:

```bash
# MySQL에 접속하여 schema.sql 실행
mysql -u [아이디] -p [DB명] < sample_app/src/main/resources/schema.sql
```

또는 MySQL 클라이언트에서 직접 실행:

```sql
-- users 테이블 (이미 존재할 수 있음)
CREATE TABLE IF NOT EXISTS users (...);

-- loan_user 테이블 생성
CREATE TABLE IF NOT EXISTS loan_user (...);
```

### 4. 접속

- Java 애플리케이션: http://localhost:8080
- Python 서비스: http://localhost:8000
- 홈 페이지: http://localhost:8080
- 회원가입: http://localhost:8080/signup
- 로그인: http://localhost:8080/login
- 리포트 페이지: http://localhost:8080/report
  - 로그인 후 세션의 user_id로 자동 조회
  - 리포트 페이지에서 floating 챗봇 버튼 클릭 시 사이드바 챗봇 열림
  - 페이지 로드 시 말풍선 툴팁이 자동으로 표시되어 사용자 유도
- 챗봇 페이지 (별도): http://localhost:8080/chatbot?userId={userId}

## 📡 주요 기능

### Java 애플리케이션

- **회원가입/로그인**: 사용자 인증 및 세션 관리
  - 회원가입: 이메일로 users 테이블에서 user_id 조회 후 loan_user 테이블에 저장
  - 로그인: loan_user 테이블의 loginId로 조회 (비밀번호 검증 없음, 아이디만 확인)
  - 로그인 성공 시 리포트 페이지로 자동 리다이렉트
  - 세션 기반 로그인 상태 유지 (모든 페이지에서 자동 적용)
- **AI 리포트**: Python 서비스를 통한 AI 리포트 생성 및 표시
  - 로그인한 사용자의 user_id로 자동 조회
  - 리포트 페이지에 통합된 floating 챗봇 버튼
  - 페이지 로드 시 자동 표시되는 말풍선 툴팁으로 사용자 유도
  - 오른쪽에서 슬라이드되는 사이드바 챗봇 패널
  - 리포트를 보면서 바로 질문할 수 있는 통합 UX
- **PDF 다운로드**: 리포트를 PDF 형식으로 다운로드
  - 리포트 페이지 하단에 PDF 다운로드 버튼 제공
  - Selenium WebDriver를 사용한 HTML 렌더링 및 스크린샷 캡처
  - 탭별 콘텐츠를 각각 PDF 페이지로 변환 (다중 페이지 PDF)
  - Chart.js 그래프 및 워드클라우드 등 동적 콘텐츠 정확한 렌더링
  - 파일명 형식: `report_yyyyMMdd_해시.pdf` (예: `report_20251205_a1b2c3d4.pdf`)
- **챗봇**: 리포트와 관련된 질문에 답변하는 AI 챗봇
  - 리포트 페이지에 통합된 floating 버튼으로 접근
  - 별도 챗봇 페이지도 제공 (`/chatbot?userId={userId}`)

### Python 서비스

- **신용 예측**: ML 모델을 통한 신용도 예측
- **데이터 비교**: 예측 결과와 과거 데이터 비교
- **리포트 생성**: LLM을 활용한 자연어 리포트 생성
- **챗봇 상담**: 생성된 리포트를 기반으로 한 Q&A 기능
  - 리포트 컨텍스트를 활용한 맞춤형 답변
  - 대화 히스토리 자동 저장 및 관리
  - 응답 정리 기능 (`<think>` 태그 등 제거)
- **리포트 캐싱**: 생성된 리포트 재사용으로 성능 최적화

## 🔗 통합 API

### Java 애플리케이션 API

#### 리포트 생성 (JSON)
```bash
POST http://localhost:8080/api/report/generate
Content-Type: application/json

{
  "userId": "1",
  "quarter": "2025Q2"
}
```

#### 리포트 페이지 조회
```
GET http://localhost:8080/report
```
- 로그인한 사용자의 세션에서 user_id를 가져와 자동 조회
- 세션에 user_id가 없으면 로그인 페이지로 리다이렉트
- Python 서비스에서 리포트 HTML을 가져와서 표시

#### 회원가입
```
GET http://localhost:8080/signup
POST http://localhost:8080/signup
```
- 이메일로 users 테이블에서 user_id 조회
- loan_user 테이블에 대출 정보 저장

#### 로그인
```
GET http://localhost:8080/login
POST http://localhost:8080/login
```
- loan_user 테이블의 loginId로 사용자 조회
- 세션에 userId, username, userName 저장
- 로그인 후 메인 페이지로 리다이렉트

#### 로그아웃
```
GET http://localhost:8080/logout
```
- 세션 무효화 후 로그인 페이지로 리다이렉트

#### 챗봇 페이지 조회
```
GET http://localhost:8080/chatbot?userId={userId}
```
- 예: `http://localhost:8080/chatbot?userId=1`
- 별도 챗봇 UI 페이지 표시
- **참고**: 리포트 페이지(`/report/{userId}`)에서 floating 버튼을 통해 통합 챗봇 사용 권장

#### 리포트 PDF 다운로드
```
GET http://localhost:8080/api/report/pdf/{userId}
```
- 예: `http://localhost:8080/api/report/pdf/1`
- 리포트를 PDF 형식으로 다운로드
- Selenium WebDriver를 사용하여 HTML을 렌더링하고 스크린샷을 PDF로 변환
- 탭별 콘텐츠를 각각 PDF 페이지로 생성 (다중 페이지 PDF)
- 파일명: `report_yyyyMMdd_해시.pdf` 형식

#### 챗봇 메시지 전송
```bash
POST http://localhost:8080/api/chat/send
Content-Type: application/json

{
  "userId": "1",
  "message": "리포트 요약해줘",
  "sessionId": "session_123"
}
```

### Python 서비스 API

#### 리포트 생성 (JSON)
```bash
POST http://localhost:8000/v1/generate_report
Content-Type: application/json

{
  "customer_id": "1",
  "quarter": "2025Q2"
}
```

#### 리포트 HTML 조회
```
GET http://localhost:8000/report/view/{customer_id}
```
- 예: `http://localhost:8000/report/view/1`
- 리포트가 없으면 자동 생성 후 반환
- 기존 리포트가 있으면 재사용

#### 챗봇 메시지 전송
```bash
POST http://localhost:8000/v1/chat
Content-Type: application/json

{
  "customer_id": "1",
  "message": "리포트 요약해줘",
  "session_id": "session_123"
}
```
- `customer_id`로 최신 리포트 자동 조회
- 리포트 컨텍스트를 활용한 답변 생성
- 대화 히스토리 자동 저장

#### 헬스체크
```
GET http://localhost:8000/health
```
- 서비스 상태 확인 (LLM, 모델, 통계 데이터 로드 상태)

## ⚙️ 설정

### Java 애플리케이션 설정

`FISA-final/sample_app/src/main/resources/application.properties`:

#### LLM 서비스 설정
```properties
llm.service.url=http://localhost:8000
# LLM 서비스 타임아웃 설정 (밀리초)
llm.service.timeout.connect=10000
llm.service.timeout.read=200000
```

- `connect`: 연결 타임아웃 (10초)
- `read`: 읽기 타임아웃 (200초) - LLM 리포트 생성에 시간이 걸릴 수 있으므로 충분히 설정

#### MySQL 데이터베이스 설정
```properties
# MySQL 설정
# 드라이버 클래스명은 Spring Boot가 자동으로 감지합니다 (mysql-connector-j가 클래스패스에 있으면)

# DB Source URL
spring.datasource.url=jdbc:mysql://[DB IP]:3306/[DB명]?useSSL=false&useUnicode=true&serverTimezone=Asia/Seoul

# DB username
spring.datasource.username=[아이디]

# DB password
spring.datasource.password=[비밀번호]

# JPA 설정
spring.jpa.show-sql=true
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.format_sql=true
```

**주의사항:**
- `application.properties` 파일에서 설정 값 끝의 공백을 제거해야 합니다 (공백이 있으면 사용자명이 `'[아이디] '`로 읽혀 인증 오류가 발생할 수 있습니다)
- MySQL 드라이버는 `build.gradle`에 `com.mysql:mysql-connector-j` 의존성으로 자동 포함됩니다
- Spring Boot가 자동으로 드라이버를 감지하므로 `spring.datasource.driver-class-name` 설정은 불필요합니다

## 📚 상세 문서

자세한 통합 가이드는 [INTEGRATION.md](./INTEGRATION.md)를 참조하세요.

## 🐳 Docker 배포

### Docker Compose로 실행

```bash
cd FISA-final/sample_app
docker-compose up -d
```

### 개별 Docker 명령어

```bash
cd FISA-final/sample_app
docker build -t fisa-spring-app:latest .
docker run -d --name fisa-spring-app -p 8080:8080 fisa-spring-app:latest
```

자세한 Docker 배포 가이드는 [sample_app/README_DOCKER.md](./sample_app/README_DOCKER.md)를 참조하세요.

## 🛠️ 개발 환경

- Java 17+
- Python 3.8+
- Spring Boot 3.5.7
- FastAPI
- Gradle
- MySQL 8.0+ (데이터베이스)
- Spring Data JPA / Hibernate (ORM)
- Selenium WebDriver (PDF 생성용)
- Chrome/Chromium (headless 모드)
- Apache PDFBox (PDF 생성)
- Docker 20.10+ (선택사항)

## 📝 변경 사항

### Python 서비스

#### LLM/app/main.py
- `report_chain` 별칭 추가
- `/v1/generate_report` 엔드포인트가 dict 형태 요청을 받도록 수정
- `/report/view/{customer_id}` 엔드포인트 추가 (HTML 리포트 조회)
  - 리포트가 없으면 자동 생성
  - 기존 리포트가 있으면 재사용
  - `customer_id`에서 `user_id` 자동 추출 (예: "1" → 123)
- `/health` 엔드포인트 추가 (헬스체크)
- `/favicon.ico`, `/robots.txt` 엔드포인트 추가 (404 방지)
- HTML 태그 처리 개선 (LLM이 HTML을 반환하는 경우 그대로 렌더링)
- 타임아웃 설정 최적화 (180초)
- 상세 로깅 추가 (요청/응답 시간, 리포트 길이 등)

#### LLM/app/api/wooram_chat.py
- `/v1/chat` 엔드포인트 추가 (Java 서비스용 챗봇 API)
  - `customer_id` 기반으로 최신 리포트 자동 조회
  - 리포트 기반 컨텍스트로 챗봇 응답 생성
  - 대화 히스토리 자동 저장
- `clean_llm_response()` 함수 추가: LLM 응답에서 `<think>`, `<reasoning>` 태그 및 불필요한 메시지 제거
- 프롬프트 개선: 사고 과정 태그 포함 금지 지시 추가

#### LLM/app/crud/report.py
- `get_latest_report_by_user_id()` 함수 추가: `user_id`로 최신 리포트 조회
- `create_report()` 함수 개선: 존재하지 않는 `user_id`에 대해 자동으로 사용자 생성 (외래키 제약조건 해결)

#### LLM/app/pipelines/line2_compare.py
- `get_group_stats_for_user()` 함수 개선: pandas Series/DataFrame 반환 타입 처리 개선

### Java 애플리케이션

#### 데이터베이스 연동
- MySQL 데이터베이스 연동 설정 추가
  - `build.gradle`에 `spring-boot-starter-data-jpa` 및 `mysql-connector-j` 의존성 추가
  - `application.properties`에 MySQL 연결 정보 설정
  - Spring Boot가 자동으로 드라이버를 감지하도록 설정
  - `bootRun` 태스크 클래스패스 설정 추가 (런타임 클래스로더 문제 해결)
- 테스트 환경 설정
  - `DemoApplicationTests`에 테스트용 데이터베이스 설정 추가

#### 엔티티 및 리포지토리
- `User` 엔티티: users 테이블 매핑
- `LoanUser` 엔티티: loan_user 테이블 매핑
- `UserRepository`: users 테이블 CRUD 작업
- `LoanUserRepository`: loan_user 테이블 CRUD 작업

#### 서비스 레이어
- `LlmReportService` 추가: Python 서비스 호출 클라이언트
  - 리포트 HTML 조회 기능
  - 리포트 뷰 URL 생성 기능 (`getReportUrl`)
  - 타임아웃 및 에러 처리
- `LlmChatService` 추가: 챗봇 서비스 호출 클라이언트
  - `/v1/chat` 엔드포인트 호출
  - `customer_id` 기반 챗봇 상호작용
- `PdfService` 추가: PDF 생성 서비스
  - Selenium WebDriver를 사용한 HTML 렌더링
  - 탭별 콘텐츠를 각각 PDF 페이지로 변환
  - Chart.js 그래프 및 동적 콘텐츠 정확한 렌더링
  - PDFBox를 사용한 이미지-투-PDF 변환
- `SignupService` 추가: 회원가입 처리
  - 이메일로 users 테이블에서 user_id 조회
  - loan_user 테이블에 대출 정보 저장
- `LoginService` 추가: 로그인 처리
  - loan_user 테이블의 loginId로 사용자 조회
  - users 테이블에서 사용자 정보 조회

#### API 레이어
- `ReportApi` 추가: 리포트 생성 REST API
  - `POST /api/report/generate`: 리포트 생성 (JSON)
  - `GET /api/report/pdf/{userId}`: 리포트 PDF 다운로드
- `ChatApi` 추가: 챗봇 REST API
  - `POST /api/chat/send` 엔드포인트

#### 컨트롤러 레이어
- `PageController`에 리포트 및 챗봇 페이지 추가
  - `GET /report`: 세션의 user_id로 리포트 조회
  - `GET /report/{userId}`: 하위 호환성을 위한 경로 (세션 우선)
  - `GET /chatbot?userId={userId}`: 챗봇 페이지
- `SignupController` 추가: 회원가입 처리
  - `GET /signup`: 회원가입 페이지
  - `POST /signup`: 회원가입 처리
- `LoginController` 추가: 로그인 처리
  - `GET /login`: 로그인 페이지
  - `POST /login`: 로그인 처리 (아이디만 확인)
  - 로그인 성공 시 리포트 페이지로 자동 리다이렉트
  - `GET /logout`: 로그아웃 처리

#### 설정
- `WebConfig` 추가: `@ControllerAdvice`로 모든 컨트롤러에 세션 정보 자동 주입

#### 템플릿
- `report.html`: 리포트 표시 및 통합 챗봇 기능
  - 페이지 배경색을 메인 화면과 동일하게 통일 (#F9F7FF)
  - 리포트 내용 카드는 흰색 배경으로 설정하여 텍스트 가독성 향상
  - Floating 챗봇 버튼 (오른쪽 하단, 펄스 애니메이션)
  - 말풍선 툴팁 (페이지 로드 시 자동 표시, 6초 후 자동 닫힘)
  - 사이드바 챗봇 패널 (오른쪽에서 슬라이드 인/아웃)
  - 리포트를 보면서 바로 질문할 수 있는 통합 UX
  - `userId` 자동 처리 및 메시지 표시 개선
  - PDF 다운로드 버튼 (리포트 하단)
    - 로딩 상태 표시 및 버튼 비활성화
    - 파일명 형식: `report_yyyyMMdd.pdf`
- `chatbot.html`: 별도 챗봇 페이지 UI 구현
  - 실시간 메시지 전송 및 응답 표시
  - 리포트 페이지로 이동 버튼
  - `userId` 동적 처리 (URL 파라미터 또는 서버 모델)
  - 버튼 활성화/비활성화 상태 관리
- `index.html`: 홈 화면
  - 시작하기 버튼 스타일 개선 (그라데이션 배경)
  - navbar-brand 폰트 통일
  - 로그인 상태에 따라 버튼 링크 변경 (로그인 시 /report, 비로그인 시 /login)
- `login.html`: 로그인 페이지
  - 아이디와 비밀번호 입력 (비밀번호는 형식상만, DB 검증 없음)
  - 소셜 로그인 버튼 제거 (간편 로그인 섹션 제거)
  - 메인 화면과 동일한 navbar-brand 스타일 적용
- `signup.html`: 회원가입 페이지
  - 기본 정보 및 대출 정보 입력
  - 이메일 필수 입력
  - 메인 화면과 동일한 navbar-brand 스타일 적용
- `fragments.html`: 공통 네비게이션 바
  - navbar-brand 스타일 CSS로 통일 (모든 페이지 일관성 유지)
  - 세션 기반 로그인 상태 표시 (로그인 시 "OOO님 환영합니다", 로그아웃 버튼)

#### 설정
- `application.properties`: LLM 서비스 URL 및 타임아웃 설정
  - 연결 타임아웃: 10초
  - 읽기 타임아웃: 200초 (LLM 리포트 생성 시간 고려)
- `build.gradle`: PDF 생성 관련 의존성 추가
  - `selenium-java`: HTML 렌더링을 위한 WebDriver
  - `webdrivermanager`: ChromeDriver 자동 관리
  - `pdfbox`: 이미지를 PDF로 변환
  - `jsoup`: HTML 파싱 (필요시)

#### 로깅
- 상세 로깅 추가 (연결 시도, 응답 시간, 오류 정보)

### UI/UX 개선 (최신)

#### 챗봇 자동 메시지 전송 기능
- 챗봇 페이지에서 URL 파라미터 `autoMessage` 지원
- 리포트 페이지에서 챗봇으로 이동 시 자동으로 질문 전송 가능
- 예: `/chatbot?userId=1&autoMessage=신용등급을 올리는 방법을 알려주세요`

#### 텍스트 개선
- 사용자 대면 텍스트를 더 정중한 표현으로 변경
  - "당신의" → "고객님의" 또는 "님의"
  - FAQ 버튼 텍스트에 마침표 추가로 일관성 향상

#### 리포트 페이지 통합 챗봇
- Floating 챗봇 버튼 추가 (85px 크기, 펄스 애니메이션)
- 말풍선 툴팁 기능 (페이지 접속 시 자동 표시)
- 사이드바 챗봇 패널 (오른쪽에서 슬라이드)
- 리포트를 보면서 바로 질문할 수 있는 통합 UX
- 챗봇 사이드바에 자주 묻는 질문(FAQ) 기능 추가
  - "내 리포트를 요약해주세요"
  - "신용등급 올리는 방법을 알려주세요"
  - "내 약점을 상세 분석해 주세요"
- 챗봇 버튼에 woorambot.png 이미지 적용
- 챗봇 헤더에 Wooram Bot 이미지 및 애니메이션 추가

#### 메인 화면 개선
- 기능 소개 카드 추가 (3개)
  - 개인 맞춤형 리포트 (business-report.png)
  - Wooram Bot (woorambot.png)
  - AI가 선정한 대출 (loan.png)
- 각 카드에 키워드 태그 표시 (3개/2개 정돈된 레이아웃)
- 버튼 텍스트 개인화: "{유저 이름}의 대안신용등급 알아보기"
- 리포트 생성 중 로딩 오버레이 추가
- 카드 호버 효과 및 애니메이션

#### 디자인 일관성 개선
- 모든 페이지에서 navbar-brand 폰트 통일 (Pretendard Variable, font-weight: 800, 색상: #8A2BE2)
- 리포트 페이지 배경색을 메인 화면과 동일하게 통일 (#F9F7FF)
- 리포트 내용 카드는 흰색 배경으로 설정하여 가독성 향상
- 홈 화면 시작하기 버튼 스타일 개선 (그라데이션 배경, 호버 효과)
- 로그인 페이지 UI 개선 (소셜 로그인 버튼 제거)
- 전체적인 UI 일관성 향상
- Wooram Bot 브랜딩 통일 (모든 챗봇 관련 텍스트)

#### 회원가입 및 로그인 기능
- 회원가입 기능 추가
  - 이메일로 users 테이블에서 user_id 조회
  - loan_user 테이블에 대출 정보 저장
  - 비밀번호 확인은 클라이언트 측에서만 수행
- 로그인 기능 개선
  - loan_user 테이블의 loginId로 사용자 조회
  - 아이디만 확인 (비밀번호 DB 검증 없음)
  - 로그인 성공 시 백그라운드로 리포트 생성 시작
  - 로그인 성공 시 메인 화면으로 리다이렉트
  - 리포트 생성 중 안내 메시지 표시
- 세션 관리
  - 모든 페이지에서 로그인 상태 자동 확인
  - WebConfig를 통한 전역 세션 정보 주입
  - 리포트 조회를 세션의 user_id 기반으로 변경

#### 백그라운드 리포트 생성
- 로그인 시 비동기 리포트 생성 기능 추가
- ReportGenerationService 추가 (별도 서비스로 분리)
- @EnableAsync 활성화로 비동기 처리 지원
- 리포트 생성 실패해도 로그인은 정상 처리

### PDF 다운로드 기능 (최신)

#### PDF 생성 서비스
- `PdfService` 추가: HTML을 PDF로 변환하는 서비스
  - Selenium WebDriver를 사용한 실제 브라우저 렌더링
  - Headless Chrome을 사용하여 HTML을 스크린샷으로 캡처
  - 탭별 콘텐츠를 각각 PDF 페이지로 변환 (다중 페이지 PDF)
  - Chart.js 그래프 및 워드클라우드 등 동적 콘텐츠 정확한 렌더링
  - PDFBox를 사용한 이미지-투-PDF 변환
  - 창 높이 자동 조정으로 콘텐츠 클리핑 방지

#### PDF 다운로드 API
- `GET /api/report/pdf/{userId}` 엔드포인트 추가
  - 리포트 URL을 PDF로 변환
  - 파일명 형식: `report_yyyyMMdd_해시.pdf`
  - 날짜는 `yyyyMMdd` 형식으로 통일 (Ubuntu 서버 호환)
  - 해시값은 userId 기반 MD5 해시 앞 8자리

#### 리포트 페이지 UI 개선
- 리포트 하단에 PDF 다운로드 버튼 추가
- 로딩 상태 표시 및 버튼 비활성화 처리
- 에러 처리 및 사용자 피드백 개선

### Docker 배포 지원 (최신)

#### Docker 인프라
- `Dockerfile` 추가: 멀티 스테이지 빌드로 최적화된 이미지 생성
  - 빌드 스테이지: Gradle을 사용한 애플리케이션 빌드
  - 실행 스테이지: JRE + Chrome/ChromeDriver + 한글 폰트 설치
  - PDF 생성에 필요한 Chrome 및 한글 폰트 포함
- `docker-compose.yml` 추가: Docker Compose를 통한 간편한 배포
  - 외부 MySQL 데이터베이스 연결 지원
  - 환경 변수를 통한 설정 관리
  - 헬스체크 포함
- `README_DOCKER.md` 추가: Docker 배포 가이드 문서
- `.dockerignore` 추가: Docker 빌드 컨텍스트 최적화

#### 설정 개선
- `.gitignore` 업데이트: `.env*` 및 `*.properties` 파일 제외
- `PdfService` 개선: ngrok 브라우저 경고 우회를 위한 커스텀 User-Agent 추가
- `LoginController` 개선: 환영 메시지 텍스트 간소화
- `report.html` 스타일 정리: 코드 포맷팅 및 불필요한 주석 제거
