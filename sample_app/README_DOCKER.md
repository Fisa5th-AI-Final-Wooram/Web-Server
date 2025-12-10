# Docker 배포 가이드

이 문서는 FISA Spring Boot 애플리케이션을 Docker로 배포하는 방법을 설명합니다.

## 사전 요구사항

- Docker 20.10 이상
- Docker Compose 2.0 이상

## 빠른 시작

### 1. 환경 변수 설정

`.env.example` 파일을 복사하여 `.env` 파일을 생성하고 필요한 값들을 설정하세요:

```bash
cp .env.example .env
```

`.env` 파일을 열어 데이터베이스 비밀번호, LLM 서비스 URL 등을 수정하세요.

### 2. Docker Compose로 실행

```bash
# 빌드 및 실행
docker-compose up -d

# 로그 확인
docker-compose logs -f app

# 중지
docker-compose down

# 볼륨까지 삭제하며 중지
docker-compose down -v
```

### 3. 애플리케이션 접속

- 애플리케이션: http://localhost:8080
- **외부 데이터베이스 사용**: `[아이피]:3306/[DB명]` (application.properties 기반)

## 개별 Docker 명령어 사용

### 이미지 빌드

```bash
docker build -t fisa-spring-app:latest .
```

### 컨테이너 실행

```bash
docker run -d \
  --name fisa-spring-app \
  -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://[아이피]:3306/[테이블명]?useSSL=false&useUnicode=true&serverTimezone=Asia/Seoul \
  -e SPRING_DATASOURCE_USERNAME=[아이디] \
  -e SPRING_DATASOURCE_PASSWORD=[비밀번호] \
  -e LLM_SERVICE_URL=https://flavorless-athletic-leana.ngrok-free.dev \
  fisa-spring-app:latest
```

**참고**: 환경 변수를 지정하지 않으면 `application.properties`의 기본값이 사용됩니다.

## 환경 변수

주요 환경 변수 목록:

| 변수명 | 설명 | 기본값 (application.properties 기반) |
|--------|------|--------|
| `SPRING_DATASOURCE_URL` | MySQL 데이터베이스 URL | `jdbc:mysql://[아이피]:3306/[DB명]?useSSL=false&useUnicode=true&serverTimezone=Asia/Seoul` |
| `SPRING_DATASOURCE_USERNAME` | 데이터베이스 사용자명 | `[아이디]` |
| `SPRING_DATASOURCE_PASSWORD` | 데이터베이스 비밀번호 | `[비밀번호]` |
| `LLM_SERVICE_URL` | LLM 서비스 URL | `https://flavorless-athletic-leana.ngrok-free.dev` |
| `LLM_SERVICE_TIMEOUT_CONNECT` | LLM 연결 타임아웃 (ms) | `10000` |
| `LLM_SERVICE_TIMEOUT_READ` | LLM 읽기 타임아웃 (ms) | `200000` |
| `SPRING_JPA_SHOW_SQL` | SQL 로그 출력 여부 | `false` (프로덕션) / `true` (개발) |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | DDL 자동 생성 설정 | `update` |
| `JAVA_OPTS` | JVM 옵션 | `-Xmx512m -Xms256m` |

## 프로덕션 배포

프로덕션 환경에서는 다음 사항을 고려하세요:

1. **보안**: `.env` 파일에 실제 비밀번호를 설정하고, Git에 커밋하지 마세요. 현재 설정은 `application.properties`의 기본값을 사용합니다.
2. **데이터베이스**: **외부 MySQL 서버 사용** (`[아이피]:3306/[DB명]`). `docker-compose.yml`에서 MySQL 서비스는 주석 처리되어 있으며, 외부 DB에 직접 연결합니다.
3. **네트워크**: 외부 데이터베이스에 접근할 수 있도록 Docker 컨테이너가 호스트 네트워크를 통해 외부로 연결할 수 있어야 합니다.
4. **리소스**: `JAVA_OPTS`를 서버 사양에 맞게 조정하세요.
5. **로깅**: 로그를 외부로 전송하도록 설정하세요.

## 문제 해결

### 컨테이너가 시작되지 않을 때

```bash
# 로그 확인
docker-compose logs app

# 컨테이너 상태 확인
docker-compose ps
```

### 데이터베이스 연결 오류

- **외부 데이터베이스 연결 확인**: `[아이피]:3306`에 접근 가능한지 확인
  ```bash
  # 호스트에서 직접 연결 테스트
  mysql -h 118.67.131.22 -P 3306 -u fisaai -p wooram_db
  ```
- 데이터베이스 연결 정보가 올바른지 확인: `.env` 파일 또는 `application.properties`
- Docker 컨테이너에서 외부 네트워크 접근 가능 여부 확인
- 방화벽 설정 확인: 외부 DB 서버의 방화벽에서 접근 허용 여부 확인

### 포트 충돌

다른 애플리케이션이 8080 포트를 사용 중인 경우, `docker-compose.yml`의 포트 매핑을 변경하세요:

```yaml
ports:
  - "8081:8080"  # 호스트의 8081 포트로 매핑
```

## 개발 모드

개발 중에는 볼륨 마운트를 사용하여 코드 변경사항을 즉시 반영할 수 있습니다:

```yaml
volumes:
  - ./src:/app/src
```

단, 이 경우 Gradle 빌드가 필요하므로 개발용 Docker Compose 파일을 별도로 만드는 것을 권장합니다.
