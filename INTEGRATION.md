# FISA 프로젝트 통합 가이드

이 문서는 FISA-final (Java/Spring Boot)과 LLM (Python/FastAPI) 프로젝트의 통합 방법을 설명합니다.

## 📋 개요

- **FISA-final**: CCI(신용보완지수) 계산 및 대시보드 애플리케이션 (Java/Spring Boot)
- **LLM**: 신용 예측, 데이터 비교, 리포트 생성 기능 (Python/FastAPI)

두 프로젝트는 REST API를 통해 통합되어, Java 애플리케이션에서 Python 서비스의 AI 리포트 생성 기능을 사용할 수 있습니다.

## 🏗️ 아키텍처

```
┌─────────────────────┐
│  Spring Boot App    │
│  (FISA-final)       │
│  Port: 8080         │
└──────────┬──────────┘
           │ HTTP REST API
           │
           ▼
┌─────────────────────┐
│  FastAPI Service    │
│  (LLM)              │
│  Port: 8000         │
└─────────────────────┘
```

## 🚀 실행 방법

### 1. Python LLM 서비스 실행

#### 방법 1: 자동 실행 스크립트 사용 (권장)

```bash
# LLM 디렉토리로 이동
cd LLM

# 실행 스크립트 실행 (가상환경 생성, 패키지 설치, 서비스 실행을 자동으로 처리)
./start_service.sh
```

스크립트는 다음 작업을 자동으로 수행합니다:
- Ollama 설치 및 서비스 실행 확인
- 필요한 LLM 모델(`qwen3:8b`) 자동 다운로드 (없는 경우)
- 가상환경이 없으면 자동 생성
- 필요한 패키지 자동 설치
- 통계 데이터 생성 확인
- FastAPI 서버 실행

#### 방법 2: 수동 실행

```bash
# LLM 디렉토리로 이동
cd LLM

# 가상 환경 생성 및 활성화 (필요한 경우)
python3 -m venv .venv
source .venv/bin/activate  # Linux/Mac
# 또는
.venv\Scripts\activate  # Windows

# 패키지 설치
pip install -r requirements.txt

# 통계 데이터 생성 (최초 1회)
python app/dummy_stats.py

# FastAPI 서버 실행
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

서비스가 실행되면 `http://localhost:8000`에서 API 문서를 확인할 수 있습니다.

### 2. Java Spring Boot 애플리케이션 실행

```bash
# FISA-final 디렉토리로 이동
cd FISA-final/sample_app

# Gradle 빌드 (필요한 경우)
./gradlew build

# 애플리케이션 실행
./gradlew bootRun
```

애플리케이션이 실행되면 `http://localhost:8080`에서 접근할 수 있습니다.

## 📡 통합 API 엔드포인트

### Java 애플리케이션에서 제공하는 엔드포인트

#### 1. 리포트 페이지 조회
```
GET /report/{userId}
```
- Python 서비스에서 리포트 HTML을 가져와서 표시합니다.
- 예: `http://localhost:8080/report/1`

#### 2. 리포트 생성 API
```
POST /api/report/generate
Content-Type: application/json

{
  "userId": "1",
  "quarter": "2025Q2"
}
```

### Python 서비스에서 제공하는 엔드포인트

#### 1. 리포트 생성 (JSON)
```
POST /v1/generate_report
Content-Type: application/json

{
  "customer_id": "1",
  "quarter": "2025Q2"
}
```

#### 2. 리포트 HTML 조회
```
GET /report/view/{customer_id}
```
- 예: `http://localhost:8000/report/view/1`
- 타임아웃: 최대 180초 (LLM 리포트 생성 시간 포함)

#### 3. 헬스체크
```
GET /health
```
- 서비스 상태 확인용 엔드포인트
- LLM, 모델, 통계 데이터 로드 상태 반환

#### 4. 기타 엔드포인트
- `GET /favicon.ico`: favicon 요청 처리 (204 No Content)
- `GET /robots.txt`: robots.txt 요청 처리

## ⚙️ 설정

### Java 애플리케이션 설정

`FISA-final/sample_app/src/main/resources/application.properties` 파일에서 Python 서비스 URL 및 타임아웃을 설정할 수 있습니다:

```properties
llm.service.url=http://localhost:8000
# LLM 서비스 타임아웃 설정 (밀리초)
llm.service.timeout.connect=10000
llm.service.timeout.read=200000
```

- `llm.service.url`: Python LLM 서비스의 기본 URL
- `llm.service.timeout.connect`: 연결 타임아웃 (기본값: 10초)
- `llm.service.timeout.read`: 읽기 타임아웃 (기본값: 200초) - LLM 리포트 생성에 시간이 걸릴 수 있으므로 충분히 설정

다른 호스트나 포트를 사용하는 경우 `llm.service.url` 값을 변경하세요.

### Python 서비스 설정

Python 서비스는 `LLM/app/core/config.py`에서 환경 변수를 통해 설정할 수 있습니다.

## 📁 통합된 파일 구조

```
fisa/
├── FISA-final/
│   └── sample_app/
│       ├── src/main/java/com/example/demo/
│       │   ├── service/
│       │   │   └── LlmReportService.java      # Python 서비스 호출 클라이언트
│       │   ├── api/
│       │   │   └── ReportApi.java             # 리포트 생성 REST API
│       │   └── controller/
│       │       └── PageController.java        # 리포트 페이지 컨트롤러
│       └── src/main/resources/
│           ├── templates/
│           │   └── report.html                # 리포트 표시 템플릿
│           └── application.properties        # LLM 서비스 URL 설정
└── LLM/
    ├── start_service.sh                        # Python 서비스 자동 실행 스크립트
    └── app/
        └── main.py                            # FastAPI 서비스
```

## 🔧 주요 통합 컴포넌트

### 1. LlmReportService
- Python FastAPI 서비스를 호출하는 REST 클라이언트
- 리포트 생성 및 HTML 조회 기능 제공

### 2. ReportApi
- 리포트 생성을 위한 REST API 엔드포인트
- Swagger 문서화 포함

### 3. PageController
- 리포트 페이지를 표시하는 컨트롤러
- `/report/{userId}` 경로로 리포트 페이지 제공

## 🧪 테스트

### Python 서비스 테스트

```bash
cd LLM
python app/tests/test_line1.py
python app/tests/test_line2.py
python app/tests/test_line3.py
```

### Java 애플리케이션 테스트

1. 브라우저에서 `http://localhost:8080/dashboard` 접속
2. "리포트 예시" 링크 클릭 또는 직접 `http://localhost:8080/report/1` 접속
3. API 테스트: `http://localhost:8080/swagger-ui.html`에서 API 문서 확인

## 🐛 문제 해결

### Python 서비스가 응답하지 않는 경우

1. Python 서비스가 실행 중인지 확인: `http://localhost:8000` 또는 `http://localhost:8000/health` 접속
   - 서비스가 실행되지 않은 경우 `LLM/start_service.sh` 스크립트를 실행하세요
   - `/health` 엔드포인트로 서비스 상태 확인 가능
2. `application.properties`의 `llm.service.url` 설정 확인
3. 방화벽 또는 네트워크 설정 확인
4. Java 애플리케이션에서 "Python LLM 서비스에 연결할 수 없습니다" 오류가 표시되면 Python 서비스가 실행 중인지 확인하세요

### 리포트 생성 시간 초과 오류

1. **타임아웃 설정 확인**
   - Java: `application.properties`에서 `llm.service.timeout.read` 값 확인 (기본값: 200초)
   - Python: 서비스 로그에서 실제 소요 시간 확인
   
2. **LLM 모델 성능 확인**
   - 사용 중인 모델(`qwen3:8b`)이 적절한 성능을 제공하는지 확인
   - 더 작은 모델 사용 고려: `app/core/config.py`에서 `OLLAMA_MODEL` 변경
   
3. **로그 확인**
   - Python 서비스 로그: "✅ LLM 리포트 생성 완료 (소요 시간: X초)" 메시지 확인
   - Java 애플리케이션 로그: 연결 시도 및 응답 시간 확인

### 리포트가 표시되지 않는 경우

1. Python 서비스 로그 확인
   - "✅ LLM 리포트 생성 완료" 메시지 확인
   - 리포트 길이 확인 (너무 짧으면 문제 가능)
   
2. Java 애플리케이션 로그 확인
   - "✅ Python LLM 서비스 응답 수신 완료" 메시지 확인
   - 오류 메시지 확인
   
3. 브라우저 개발자 도구에서 네트워크 요청 확인
   - HTTP 상태 코드 확인 (200: 성공, 504: 타임아웃, 500: 서버 오류)
   - 응답 본문 확인

### HTML 태그가 텍스트로 표시되는 경우

- 이는 정상 동작입니다. LLM이 HTML 태그를 반환하면 그대로 렌더링됩니다.
- 템플릿에서 `{{ summary|safe }}` 필터를 사용하여 HTML이 제대로 렌더링되도록 설정되어 있습니다.

## 📝 향후 개선 사항

- [ ] 에러 처리 및 재시도 로직 강화
- [ ] 캐싱 메커니즘 추가
- [ ] 비동기 처리 지원
- [ ] 인증 및 보안 강화
- [ ] 모니터링 및 로깅 개선

## 📚 참고 자료

- [Spring Boot 공식 문서](https://spring.io/projects/spring-boot)
- [FastAPI 공식 문서](https://fastapi.tiangolo.com/)
- [Swagger UI](https://swagger.io/tools/swagger-ui/)
