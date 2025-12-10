# Spring Boot 데모 프로젝트

이것은 신용보완지수(CCI) 점수를 계산하는 Spring Boot 애플리케이션입니다. 대시보드, 점수 상세 정보, 그리고 다양한 입력에 따라 CCI 점수를 계산하는 시뮬레이터를 볼 수 있는 웹 인터페이스를 제공합니다.

## 실행 방법

애플리케이션을 실행하려면 터미널에서 다음 명령어를 사용하세요:

```bash
./gradlew bootRun
```

애플리케이션은 [http://localhost:8080](http://localhost:8080)에서 사용할 수 있습니다.

## 웹 페이지

이 애플리케이션은 다음 웹 페이지를 제공합니다:

*   `/dashboard`: CCI 점수와 관련된 핵심 성과 지표(KPI) 및 차트가 있는 대시보드를 표시합니다.
*   `/score/{userId}`: 특정 사용자의 상세 CCI 점수를 보여줍니다.
*   `/simulate`: 사용자 입력에 따라 CCI 점수를 계산하는 "What-if" 시뮬레이터입니다.
*   `/report/{userId}`: Python LLM 서비스를 통해 생성된 AI 신용 리포트를 표시합니다. (예: `/report/1`)
  - 리포트 페이지에 통합된 floating 챗봇 버튼 (오른쪽 하단)
  - 페이지 로드 시 자동 표시되는 말풍선 툴팁으로 사용자 유도
  - 오른쪽에서 슬라이드되는 사이드바 챗봇 패널
  - 리포트를 보면서 바로 질문할 수 있는 통합 UX
*   `/chatbot?userId={userId}`: 별도 챗봇 페이지 (예: `/chatbot?userId=1`)

**참고**: 리포트 페이지를 사용하려면 Python LLM 서비스가 `http://localhost:8000`에서 실행 중이어야 합니다. 서비스 실행 방법은 프로젝트 루트의 [README.md](../../README.md)를 참조하세요.

**주의**: 리포트 생성에는 시간이 걸릴 수 있습니다 (최대 약 2-3분). 타임아웃 설정은 `src/main/resources/application.properties`에서 조정할 수 있습니다.

## API 엔드포인트

이 애플리케이션은 다음 API 엔드포인트를 제공합니다:

### CCI 점수 계산

*   **URL:** `/api/cci/calc`
*   **메서드:** `POST`
*   **설명:** 제공된 JSON 페이로드를 기반으로 CCI 점수를 계산합니다.
*   **요청 본문:**

```json
{
  "insufficientRate": 0.12,
  "lateSubscription": 1,
  "lateTelecom": 0,
  "lateUtility": 1,
  "spendTravel": 0.08,
  "spendLeisure": 0.06,
  "spendBeauty": 0.05,
  "spendSports": 0.04,
  "spendContent": 0.07,
  "studentLoanAmount": 3000000,
  "studentLoanLate": 0
}
```

*   **성공 응답:**

```json
{
  "score": 690,
  "penalties": {
    "잔액부족": 80,
    "정기구독연체": 25,
    "통신비연체": 0,
    "공과금연체": 25,
    "SNS/이커머스": 30,
    "학자금대출": 3
  }
}
```

### 리포트 생성

*   **URL:** `/api/report/generate`
*   **메서드:** `POST`
*   **설명:** Python LLM 서비스를 통해 AI 리포트를 생성합니다.
*   **요청 본문:**

```json
{
  "userId": "1",
  "quarter": "2025Q2"
}
```

*   **성공 응답:**

```json
{
  "customer_id": "1",
  "report_text": "마크다운 형식의 리포트 텍스트..."
}
```

**참고**: 이 API는 Python LLM 서비스(`http://localhost:8000`)가 실행 중이어야 합니다.

**타임아웃 설정**: 리포트 생성은 최대 약 2-3분이 소요될 수 있습니다. 타임아웃 설정은 `src/main/resources/application.properties`에서 다음 속성으로 조정할 수 있습니다:

```properties
llm.service.timeout.connect=10000  # 연결 타임아웃 (밀리초)
llm.service.timeout.read=200000   # 읽기 타임아웃 (밀리초, 기본값: 200초)
```

## 설정

### Python LLM 서비스 연결 설정

`src/main/resources/application.properties` 파일에서 Python 서비스 URL과 타임아웃을 설정할 수 있습니다:

```properties
llm.service.url=http://localhost:8000
llm.service.timeout.connect=10000
llm.service.timeout.read=200000
```

- `llm.service.url`: Python LLM 서비스의 기본 URL
- `llm.service.timeout.connect`: 연결 타임아웃 (기본값: 10초)
- `llm.service.timeout.read`: 읽기 타임아웃 (기본값: 200초) - LLM 리포트 생성에 시간이 걸릴 수 있으므로 충분히 설정

## 문제 해결

### 리포트 생성 시간 초과 오류

리포트 생성 중 "응답 시간 초과" 오류가 발생하는 경우:

1. Python 서비스가 정상적으로 실행 중인지 확인: `http://localhost:8000/health`
2. `application.properties`의 `llm.service.timeout.read` 값을 늘려보세요 (예: 300000 = 5분)
3. Python 서비스 로그에서 실제 소요 시간 확인
4. 더 작은 LLM 모델 사용 고려 (Python 서비스의 `app/core/config.py`에서 설정)

### 연결 오류

"Python LLM 서비스에 연결할 수 없습니다" 오류가 발생하는 경우:

1. Python 서비스가 실행 중인지 확인
2. `llm.service.url` 설정이 올바른지 확인
3. 방화벽 또는 네트워크 설정 확인