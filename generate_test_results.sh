#!/bin/bash

# FISA-final 프로젝트 테스트 결과 자동 생성 스크립트

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$SCRIPT_DIR/sample_app"
RESULTS_FILE="$SCRIPT_DIR/TEST_RESULTS.md"

cd "$PROJECT_DIR"

echo "🧪 테스트 실행 중..."
# 테스트 실패해도 계속 진행하도록 || true 추가
./gradlew test --no-daemon || true

echo "📊 테스트 결과 파싱 중..."

# 테스트 XML 리포트 파싱
TEST_XML_DIR="$PROJECT_DIR/build/test-results/test"
TEMP_JSON=$(mktemp)

# 테스트 결과를 JSON으로 변환
cat > "$TEMP_JSON" << 'EOF'
{
  "tests": []
}
EOF

# XML 파일에서 테스트 결과 추출
if [ -d "$TEST_XML_DIR" ]; then
    for xml_file in "$TEST_XML_DIR"/*.xml; do
        if [ -f "$xml_file" ]; then
            # XML 파싱 (간단한 버전)
            # 실제로는 jq나 xmlstarlet 같은 도구를 사용하는 것이 좋습니다
            python3 << PYTHON_SCRIPT
import xml.etree.ElementTree as ET
import json
import sys
import os

xml_file = "$xml_file"
json_file = "$TEMP_JSON"

try:
    tree = ET.parse(xml_file)
    root = tree.getroot()
    
    # JSON 파일 읽기
    with open(json_file, 'r', encoding='utf-8') as f:
        data = json.load(f)
    
    # 각 테스트 케이스 추출
    for testcase in root.findall('.//testcase'):
        class_name = testcase.get('classname', '').split('.')[-1]
        test_name = testcase.get('name', '')
        
        # JUnit 5에서 @DisplayName이 있으면 실제 메서드 이름을 찾기 위해 classname에서 추출 시도
        # classname 형식: com.example.demo.api.IntegrationTest
        # 실제 메서드 이름은 XML의 name 속성에 @DisplayName이 아닌 실제 메서드명이 저장됨
        # 하지만 때로는 @DisplayName이 name에 저장될 수 있으므로, 
        # skipped/failure 요소의 스택트레이스에서 실제 메서드명을 찾을 수 있음
        
        # 테스트 이름에서 () 제거 (XML에는 포함되지만 메타데이터 키에는 없음)
        if test_name.endswith('()'):
            test_name = test_name[:-2]
        
        # 실제 메서드 이름 추출 시도 (스택트레이스에서)
        actual_method_name = test_name
        skipped_elem = testcase.find('skipped')
        failure_elem = testcase.find('failure')
        error_elem = testcase.find('error')
        
        # 스택트레이스에서 실제 메서드명 찾기
        stack_trace_elem = skipped_elem if skipped_elem is not None else (failure_elem if failure_elem is not None else error_elem)
        if stack_trace_elem is not None:
            stack_trace_text = stack_trace_elem.text or ''
            # 스택트레이스에서 메서드명 패턴 찾기: 
            # 패턴 1: at com.example.demo.api.IntegrationTest.methodName(IntegrationTest.java:123)
            # 패턴 2: at IntegrationTest.methodName(IntegrationTest.java:123)
            import re
            # IntegrationTest 클래스의 메서드명 찾기
            patterns = [
                r'IntegrationTest\.([a-zA-Z_][a-zA-Z0-9_]*)\s*\(',  # IntegrationTest.methodName(
                r'at\s+.*IntegrationTest\.([a-zA-Z_][a-zA-Z0-9_]*)\s*\(',  # at ...IntegrationTest.methodName(
            ]
            for pattern in patterns:
                method_match = re.search(pattern, stack_trace_text)
                if method_match:
                    potential_method = method_match.group(1)
                    # test로 시작하는 메서드명인지 확인
                    if potential_method.startswith('test'):
                        actual_method_name = potential_method
                        break
        
        status = 'PASS'
        failure_msg = ''
        
        if skipped_elem is not None:
            status = 'SKIP'
        elif failure_elem is not None:
            status = 'FAIL'
            failure_msg = failure_elem.get('message', '')[:100]  # 처음 100자만
        elif error_elem is not None:
            status = 'FAIL'
            failure_msg = error_elem.get('message', '')[:100]
        
        test_info = {
            "class": class_name,
            "name": actual_method_name,  # 실제 메서드명 사용
            "status": status,
            "failure": failure_msg
        }
        
        data['tests'].append(test_info)
    
    # JSON 파일 쓰기
    with open(json_file, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        
except Exception as e:
    print(f"Error processing {xml_file}: {e}", file=sys.stderr)
    sys.exit(1)
PYTHON_SCRIPT
        fi
    done
fi

# 마크다운 테이블 생성
python3 << PYTHON_SCRIPT
import json
import sys
from datetime import datetime

json_file = "$TEMP_JSON"
output_file = "$RESULTS_FILE"

# 테스트 메타데이터 매핑 (테스트 이름 → 메타데이터)
test_metadata = {
    # SpringBootApplicationTest
    "contextLoads": {
        "id": "UT-01",
        "scenario": "애플리케이션 컨텍스트 로드",
        "function": "Spring Boot 애플리케이션 컨텍스트가 정상적으로 로드되는지 확인",
        "condition": "애플리케이션 시작 시 모든 빈이 정상적으로 주입됨",
        "expected": "컨텍스트 로드 성공, 예외 없음",
        "fail_action": "빈 주입 실패, 설정 오류, 의존성 문제",
        "importance": "높음"
    },
    # ChatApiTest
    "testSendMessage_WithValidRequest_ShouldReturnOk": {
        "id": "UT-02",
        "scenario": "챗봇 API - 정상 메시지 전송",
        "function": "POST /api/chat 엔드포인트를 통해 사용자 메시지를 받아 LLM 서비스로 전달하고 응답을 반환",
        "condition": "유효한 ChatRequest (userId, message, sessionId) 전송, LlmChatService 정상 응답",
        "expected": "200 OK 상태 코드, ChatResponse 반환 (answer, sources 포함)",
        "fail_action": "서비스 예외 발생 시 500 에러 반환, 응답 본문에 오류 메시지 포함",
        "importance": "높음"
    },
    "testSendMessage_WithException_ShouldReturnInternalServerError": {
        "id": "UT-03",
        "scenario": "챗봇 API - 서비스 예외 처리",
        "function": "챗봇 서비스에서 예외 발생 시 적절한 에러 응답 반환",
        "condition": "LlmChatService에서 RuntimeException 발생",
        "expected": "500 Internal Server Error, 에러 메시지 포함된 JSON 응답",
        "fail_action": "예외가 제대로 처리되지 않으면 500 에러가 아닌 다른 상태 코드 반환",
        "importance": "높음"
    },
    "testSendMessage_WithNullSources_ShouldReturnEmptyList": {
        "id": "UT-04",
        "scenario": "챗봇 API - 소스 없음 처리",
        "function": "LLM 응답에 sources가 null인 경우 빈 리스트로 변환하여 반환",
        "condition": "ChatResponse의 sources가 null",
        "expected": "200 OK, sources는 빈 리스트로 반환",
        "fail_action": "NullPointerException 발생 또는 sources가 null로 반환",
        "importance": "중간"
    },
    # ReportApiTest
    "testGenerateReport_WithValidRequest_ShouldReturnOk": {
        "id": "UT-05",
        "scenario": "리포트 API - 리포트 생성",
        "function": "POST /api/report/generate 엔드포인트를 통해 사용자 ID와 분기 정보로 리포트 생성",
        "condition": "유효한 ReportRequest (userId, quarter) 전송, LlmReportService 정상 응답",
        "expected": "200 OK, ReportResponse 반환 (userId, reportText 포함)",
        "fail_action": "리포트 생성 실패 시 500 에러 반환, 에러 메시지 포함",
        "importance": "높음"
    },
    "testGenerateReport_WithException_ShouldReturnInternalServerError": {
        "id": "UT-06",
        "scenario": "리포트 API - 리포트 생성 실패 처리",
        "function": "리포트 생성 중 예외 발생 시 적절한 에러 응답 반환",
        "condition": "LlmReportService에서 RuntimeException 발생",
        "expected": "500 Internal Server Error, 에러 메시지 포함된 JSON 응답",
        "fail_action": "예외가 제대로 처리되지 않으면 500 에러가 아닌 다른 상태 코드 반환",
        "importance": "높음"
    },
    "testDownloadReportPdf_FileNameShouldContainDate": {
        "id": "UT-07",
        "scenario": "리포트 API - PDF 파일명 형식 검증",
        "function": "PDF 다운로드 시 파일명이 report_날짜_해시.pdf 형식으로 생성되는지 확인",
        "condition": "PDF 다운로드 요청, 정상적인 리포트 URL과 PDF 바이트",
        "expected": "파일명에 날짜(yyyyMMdd)와 .pdf 확장자 포함",
        "fail_action": "파일명 형식이 잘못되거나 날짜가 포함되지 않음",
        "importance": "낮음"
    },
    "testDownloadReportPdf_WithIOException_ShouldReturnError": {
        "id": "UT-08",
        "scenario": "리포트 API - PDF 생성 IO 오류 처리",
        "function": "PDF 변환 중 IOException 발생 시 적절한 에러 응답 반환",
        "condition": "PdfService에서 IOException 발생",
        "expected": "500 Internal Server Error, 'PDF 생성 중 오류' 메시지 포함",
        "fail_action": "예외가 제대로 처리되지 않거나 다른 예외로 변환됨",
        "importance": "높음"
    },
    "testDownloadReportPdf_ShouldSetCorrectHeaders": {
        "id": "UT-09",
        "scenario": "리포트 API - PDF 다운로드 HTTP 헤더 설정",
        "function": "PDF 다운로드 응답에 Content-Type, Content-Disposition, Content-Length 헤더가 올바르게 설정되는지 확인",
        "condition": "PDF 다운로드 요청, 정상적인 PDF 바이트",
        "expected": "Content-Type: application/pdf, Content-Disposition: attachment; filename=..., Content-Length: PDF 크기",
        "fail_action": "헤더가 설정되지 않거나 잘못된 값으로 설정됨",
        "importance": "중간"
    },
    "testDownloadReportPdf_WithValidUserId_ShouldReturnPdf": {
        "id": "UT-10",
        "scenario": "리포트 API - PDF 다운로드 정상 동작",
        "function": "GET /api/report/pdf/{userId} 엔드포인트를 통해 리포트를 PDF로 변환하여 다운로드",
        "condition": "유효한 userId, 리포트 URL 조회 성공, PDF 변환 성공",
        "expected": "200 OK, PDF 바이트 배열 반환, Content-Type: application/pdf",
        "fail_action": "리포트 URL 조회 실패 또는 PDF 변환 실패 시 500 에러 반환",
        "importance": "높음"
    },
    "testDownloadReportPdf_WithGeneralException_ShouldReturnError": {
        "id": "UT-11",
        "scenario": "리포트 API - 일반 예외 처리",
        "function": "PDF 다운로드 중 예상치 못한 예외 발생 시 적절한 에러 응답 반환",
        "condition": "리포트 조회 또는 PDF 변환 중 일반 Exception 발생",
        "expected": "500 Internal Server Error, '리포트를 불러오는 중 오류' 메시지 포함",
        "fail_action": "예외가 제대로 처리되지 않거나 다른 예외로 변환됨",
        "importance": "높음"
    },
    "testDownloadReportPdf_WithLargePdf_ShouldHandleCorrectly": {
        "id": "UT-12",
        "scenario": "리포트 API - 대용량 PDF 처리",
        "function": "큰 크기의 PDF 파일도 정상적으로 처리되는지 확인",
        "condition": "10MB 크기의 PDF 바이트 배열",
        "expected": "200 OK, 전체 PDF 바이트 반환, Content-Length가 정확히 설정됨",
        "fail_action": "메모리 부족 또는 타임아웃 발생",
        "importance": "낮음"
    },
    # LoginControllerTest
    "testLogin_WithValidCredentials_ShouldRedirectToHome": {
        "id": "UT-13",
        "scenario": "로그인 컨트롤러 - 정상 로그인",
        "function": "POST /login 엔드포인트를 통해 사용자 인증 후 세션 설정 및 홈으로 리다이렉트",
        "condition": "유효한 username과 password, LoginService에서 LoginResult 반환",
        "expected": "redirect:/ 반환, 세션에 userId/username/userName 설정, 리포트 생성 비동기 시작, success 플래시 메시지",
        "fail_action": "로그인 실패 시 redirect:/login 반환, error 플래시 메시지",
        "importance": "높음"
    },
    "testLogin_WithNullLoginResult_ShouldRedirectToLogin": {
        "id": "UT-14",
        "scenario": "로그인 컨트롤러 - 사용자 없음 처리",
        "function": "존재하지 않는 사용자로 로그인 시도 시 로그인 페이지로 리다이렉트",
        "condition": "LoginService에서 null 반환",
        "expected": "redirect:/login 반환, 세션 설정 안 함, error 플래시 메시지",
        "fail_action": "세션이 설정되거나 홈으로 리다이렉트됨",
        "importance": "높음"
    },
    "testLoginPage_ShouldReturnLoginView": {
        "id": "UT-15",
        "scenario": "로그인 컨트롤러 - 로그인 페이지 뷰 반환",
        "function": "GET /login 엔드포인트가 로그인 뷰 이름을 반환하는지 확인",
        "condition": "로그인 페이지 요청",
        "expected": "'login' 뷰 이름 반환",
        "fail_action": "다른 뷰 이름 반환 또는 예외 발생",
        "importance": "중간"
    },
    "testLogin_WithEmptyName_ShouldUseDefaultMessage": {
        "id": "UT-16",
        "scenario": "로그인 컨트롤러 - 빈 이름 처리",
        "function": "사용자 이름이 비어있는 경우 기본 환영 메시지 사용",
        "condition": "LoginResult의 name이 빈 문자열",
        "expected": "success 플래시 메시지에 기본 메시지('환영합니다.') 사용",
        "fail_action": "NullPointerException 발생 또는 잘못된 메시지 사용",
        "importance": "낮음"
    },
    "testLogout_ShouldInvalidateSession": {
        "id": "UT-17",
        "scenario": "로그인 컨트롤러 - 로그아웃",
        "function": "GET /logout 엔드포인트를 통해 세션 무효화 및 로그인 페이지로 리다이렉트",
        "condition": "로그아웃 요청",
        "expected": "세션 무효화, redirect:/login 반환, success 플래시 메시지",
        "fail_action": "세션이 무효화되지 않거나 다른 페이지로 리다이렉트됨",
        "importance": "중간"
    },
    "testLogin_WithReportGenerationFailure_ShouldStillSucceed": {
        "id": "UT-18",
        "scenario": "로그인 컨트롤러 - 리포트 생성 실패 시 로그인 유지",
        "function": "리포트 생성이 실패해도 로그인은 정상적으로 완료되는지 확인",
        "condition": "리포트 생성 중 예외 발생",
        "expected": "로그인은 성공 (redirect:/), 리포트 생성 실패는 로깅만 수행",
        "fail_action": "리포트 생성 실패로 인해 로그인이 실패함",
        "importance": "낮음"
    },
    "testLogin_WithInvalidUsername_ShouldRedirectToLogin": {
        "id": "UT-19",
        "scenario": "로그인 컨트롤러 - 잘못된 사용자명 처리",
        "function": "존재하지 않는 사용자명으로 로그인 시도 시 로그인 페이지로 리다이렉트",
        "condition": "LoginService에서 null 반환",
        "expected": "redirect:/login 반환, 세션 설정 안 함, error 플래시 메시지",
        "fail_action": "세션이 설정되거나 홈으로 리다이렉트됨",
        "importance": "높음"
    },
    "testLogin_WithException_ShouldRedirectToLogin": {
        "id": "UT-20",
        "scenario": "로그인 컨트롤러 - 예외 처리",
        "function": "로그인 중 예외 발생 시 적절한 에러 처리 및 로그인 페이지로 리다이렉트",
        "condition": "LoginService에서 RuntimeException 발생",
        "expected": "redirect:/login 반환, error 플래시 메시지에 예외 정보 포함",
        "fail_action": "예외가 제대로 처리되지 않거나 다른 페이지로 리다이렉트됨",
        "importance": "높음"
    },
    # LlmChatServiceTest
    "testSendMessage_WithTimeout_ShouldThrowException": {
        "id": "UT-21",
        "scenario": "챗봇 서비스 - 타임아웃 처리",
        "function": "LLM 서비스 통신 중 타임아웃 발생 시 적절한 예외 처리",
        "condition": "RestTemplate에서 Read timed out 예외 발생",
        "expected": "RuntimeException 발생, 타임아웃 관련 메시지 포함",
        "fail_action": "예외가 발생하지 않거나 다른 예외로 변환됨",
        "importance": "높음"
    },
    "testSendMessage_WithServerError_ShouldThrowException": {
        "id": "UT-22",
        "scenario": "챗봇 서비스 - 서버 오류 처리",
        "function": "LLM 서비스에서 HTTP 500 오류 발생 시 적절한 예외 처리",
        "condition": "RestTemplate에서 HttpServerErrorException 발생",
        "expected": "RuntimeException 발생, 서버 오류 관련 메시지 포함",
        "fail_action": "예외가 발생하지 않거나 다른 예외로 변환됨",
        "importance": "높음"
    },
    "testChatResponse_Constructor_ShouldHandleNullSources": {
        "id": "UT-23",
        "scenario": "챗봇 서비스 - ChatResponse 생성자 null 처리",
        "function": "ChatResponse 생성 시 sources가 null인 경우 빈 리스트로 초기화",
        "condition": "ChatResponse 생성자에 sources=null 전달",
        "expected": "sources는 빈 리스트로 초기화됨",
        "fail_action": "NullPointerException 발생 또는 sources가 null로 유지됨",
        "importance": "중간"
    },
    "testSendMessage_WithNullSessionId_ShouldUseDefault": {
        "id": "UT-24",
        "scenario": "챗봇 서비스 - 세션 ID null 처리",
        "function": "세션 ID가 null인 경우 기본값 사용",
        "condition": "sendMessage 호출 시 sessionId=null",
        "expected": "기본 세션 ID 사용하여 LLM 서비스 호출",
        "fail_action": "NullPointerException 발생 또는 잘못된 세션 ID 사용",
        "importance": "중간"
    },
    "testSendMessage_WithEmptySources_ShouldReturnEmptyList": {
        "id": "UT-25",
        "scenario": "챗봇 서비스 - 빈 소스 리스트 처리",
        "function": "LLM 응답에 sources가 없는 경우 빈 리스트 반환",
        "condition": "LLM 응답에 sources 키가 없거나 null",
        "expected": "ChatResponse의 sources는 빈 리스트",
        "fail_action": "NullPointerException 발생 또는 sources가 null로 반환",
        "importance": "낮음"
    },
    "testSendMessage_WithValidResponse_ShouldReturnChatResponse": {
        "id": "UT-26",
        "scenario": "챗봇 서비스 - 정상 응답 처리",
        "function": "LLM 서비스로부터 정상적인 응답을 받아 ChatResponse로 변환하여 반환",
        "condition": "유효한 userId, message, sessionId, LLM 서비스 정상 응답",
        "expected": "ChatResponse 반환, answer와 sources 포함",
        "fail_action": "응답 파싱 실패 또는 예외 발생",
        "importance": "높음"
    },
    "testSendMessage_WithConnectionRefused_ShouldThrowException": {
        "id": "UT-27",
        "scenario": "챗봇 서비스 - 연결 거부 처리",
        "function": "LLM 서비스에 연결할 수 없는 경우 적절한 예외 처리",
        "condition": "RestTemplate에서 Connection refused 예외 발생",
        "expected": "RuntimeException 발생, 연결 오류 관련 메시지 포함",
        "fail_action": "예외가 발생하지 않거나 다른 예외로 변환됨",
        "importance": "높음"
    },
    # LoginServiceTest
    "testLoginByUsername_WithEmptyUsername_ShouldReturnNull": {
        "id": "UT-28",
        "scenario": "로그인 서비스 - 빈 사용자명 처리",
        "function": "빈 문자열 또는 공백만 있는 사용자명으로 로그인 시도 시 null 반환",
        "condition": "username이 빈 문자열 또는 공백만 포함",
        "expected": "null 반환",
        "fail_action": "사용자를 찾거나 예외 발생",
        "importance": "높음"
    },
    "testLoginByUsername_WithWhitespace_ShouldTrim": {
        "id": "UT-29",
        "scenario": "로그인 서비스 - 공백 제거",
        "function": "사용자명 앞뒤 공백을 제거한 후 로그인 처리",
        "condition": "username에 앞뒤 공백 포함 (예: '  testuser  ')",
        "expected": "공백 제거 후 정상 로그인, LoginResult 반환",
        "fail_action": "공백이 제거되지 않아 로그인 실패",
        "importance": "중간"
    },
    "testLoginByUsername_UserNotFound_ShouldReturnNull": {
        "id": "UT-30",
        "scenario": "로그인 서비스 - 사용자 없음 처리",
        "function": "존재하지 않는 사용자명으로 로그인 시도 시 null 반환",
        "condition": "데이터베이스에 존재하지 않는 username",
        "expected": "null 반환",
        "fail_action": "예외 발생 또는 잘못된 사용자 반환",
        "importance": "중간"
    },
    "testLoginByUsername_WithUserOnly_ShouldReturnLoginResult": {
        "id": "UT-31",
        "scenario": "로그인 서비스 - User만 존재",
        "function": "LoanUser가 없고 User만 있는 경우 User 정보로 LoginResult 생성",
        "condition": "username으로 User는 찾았지만 LoanUser는 없음",
        "expected": "LoginResult 반환, User 정보 사용, User.name을 name으로 사용",
        "fail_action": "null 반환 또는 LoanUser를 찾으려고 시도",
        "importance": "중간"
    },
    "testLoginByUsername_WithNullUsername_ShouldReturnNull": {
        "id": "UT-32",
        "scenario": "로그인 서비스 - null 사용자명 처리",
        "function": "null 사용자명으로 로그인 시도 시 null 반환",
        "condition": "username=null",
        "expected": "null 반환",
        "fail_action": "NullPointerException 발생 또는 사용자를 찾으려고 시도",
        "importance": "높음"
    },
    "testLoginByUsername_WithLoanUser_ShouldReturnLoginResult": {
        "id": "UT-33",
        "scenario": "로그인 서비스 - LoanUser 존재",
        "function": "LoanUser가 존재하는 경우 LoanUser 정보를 우선 사용하여 LoginResult 생성",
        "condition": "username으로 LoanUser 찾음",
        "expected": "LoginResult 반환, LoanUser.name을 name으로 사용",
        "fail_action": "User 정보를 사용하거나 null 반환",
        "importance": "중간"
    },
    "testLoginByUsername_WithLoanUserButNoName_ShouldUseUserName": {
        "id": "UT-34",
        "scenario": "로그인 서비스 - LoanUser 이름 없음 처리",
        "function": "LoanUser가 있지만 name이 null인 경우 User.name 사용",
        "condition": "LoanUser 존재하지만 LoanUser.name=null, User.name 존재",
        "expected": "LoginResult 반환, User.name을 name으로 사용",
        "fail_action": "null을 name으로 사용하거나 예외 발생",
        "importance": "중간"
    },
    # PdfServiceTest
    "testConvertHtmlToPdf_WithNullUrl_ShouldThrowException": {
        "id": "UT-35",
        "scenario": "PDF 서비스 - null URL 처리",
        "function": "null URL로 PDF 변환 시도 시 예외 발생",
        "condition": "convertHtmlToPdf(null) 호출",
        "expected": "예외 발생 (NullPointerException 또는 IllegalArgumentException)",
        "fail_action": "예외가 발생하지 않거나 다른 예외 발생",
        "importance": "높음"
    },
    "testConvertHtmlToPdf_StructureValidation": {
        "id": "UT-36",
        "scenario": "PDF 서비스 - 구조 검증",
        "function": "PdfService의 메서드 구조와 의존성이 올바른지 확인",
        "condition": "PdfService 인스턴스 생성",
        "expected": "서비스가 정상적으로 생성되고 메서드 접근 가능",
        "fail_action": "생성 실패 또는 메서드 접근 불가",
        "importance": "낮음"
    },
    "testConvertHtmlToPdf_WithEmptyUrl_ShouldThrowException": {
        "id": "UT-37",
        "scenario": "PDF 서비스 - 빈 URL 처리",
        "function": "빈 문자열 URL로 PDF 변환 시도 시 예외 발생",
        "condition": "convertHtmlToPdf('') 호출",
        "expected": "예외 발생 (IllegalArgumentException 또는 IOException)",
        "fail_action": "예외가 발생하지 않거나 다른 예외 발생",
        "importance": "높음"
    },
    "testConvertHtmlToPdf_WithInvalidUrl_ShouldThrowIOException": {
        "id": "UT-38",
        "scenario": "PDF 서비스 - 잘못된 URL 처리",
        "function": "유효하지 않은 URL로 PDF 변환 시도 시 IOException 발생",
        "condition": "convertHtmlToPdf('invalid-url') 호출",
        "expected": "IOException 발생",
        "fail_action": "예외가 발생하지 않거나 다른 예외 발생",
        "importance": "높음"
    },
    # ReportGenerationServiceTest
    "testGenerateReportAsync_ShouldCallLlmReportService": {
        "id": "UT-39",
        "scenario": "리포트 생성 서비스 - 비동기 실행",
        "function": "비동기로 리포트 생성 작업을 시작하고 LlmReportService 호출",
        "condition": "generateReportAsync(userId) 호출",
        "expected": "CompletableFuture 반환, 백그라운드에서 LlmReportService.generateReport 호출",
        "fail_action": "동기적으로 실행되거나 LlmReportService가 호출되지 않음",
        "importance": "높음"
    },
    "testGenerateReportAsync_WithException_ShouldNotThrow": {
        "id": "UT-40",
        "scenario": "리포트 생성 서비스 - 예외 처리",
        "function": "리포트 생성 중 예외 발생 시에도 CompletableFuture는 정상 완료되고 예외는 로깅만 수행",
        "condition": "LlmReportService에서 RuntimeException 발생",
        "expected": "CompletableFuture 정상 완료, 예외는 로깅만 수행 (예외 전파 안 함)",
        "fail_action": "CompletableFuture가 실패하거나 예외가 전파됨",
        "importance": "중간"
    },
    "testGenerateReportAsync_ShouldUseCorrectQuarter": {
        "id": "UT-41",
        "scenario": "리포트 생성 서비스 - 분기 정보 전달",
        "function": "리포트 생성 시 올바른 분기 정보를 LlmReportService에 전달",
        "condition": "generateReportAsync(userId) 호출",
        "expected": "LlmReportService.generateReport에 userId와 분기 문자열 전달",
        "fail_action": "분기 정보가 전달되지 않거나 잘못된 값 전달",
        "importance": "중간"
    },
    # SignupServiceTest
    "testSignup_WithValidRequest_ShouldSaveLoanUser": {
        "id": "UT-42",
        "scenario": "회원가입 서비스 - 정상 가입",
        "function": "유효한 회원가입 요청으로 사용자와 LoanUser 생성/업데이트",
        "condition": "유효한 SignupRequest (email, username, name 등), User 존재",
        "expected": "userId 반환, LoanUser 생성 또는 업데이트",
        "fail_action": "사용자 생성 실패 또는 LoanUser 저장 실패",
        "importance": "높음"
    },
    "testSignup_WithoutLoanInterest_ShouldNotSaveLoanDetails": {
        "id": "UT-43",
        "scenario": "회원가입 서비스 - 대출 관심 없음 처리",
        "function": "대출 관심이 없는 경우 대출 정보를 저장하지 않음",
        "condition": "loanInterest=false",
        "expected": "LoanUser는 생성되지만 대출 관련 필드는 null 또는 기본값",
        "fail_action": "대출 정보가 저장되거나 예외 발생",
        "importance": "중간"
    },
    "testSignup_WithNonExistentEmail_ShouldThrowException": {
        "id": "UT-44",
        "scenario": "회원가입 서비스 - 존재하지 않는 이메일 처리",
        "function": "데이터베이스에 존재하지 않는 이메일로 회원가입 시도 시 예외 발생",
        "condition": "email이 User 테이블에 존재하지 않음",
        "expected": "IllegalArgumentException 발생, '해당 이메일의 사용자를 찾을 수 없습니다' 메시지",
        "fail_action": "예외가 발생하지 않거나 다른 예외 발생",
        "importance": "높음"
    },
    "testSignup_WithExistingLoanUser_ShouldUpdate": {
        "id": "UT-45",
        "scenario": "회원가입 서비스 - 기존 LoanUser 업데이트",
        "function": "이미 LoanUser가 존재하는 경우 새로 생성하지 않고 업데이트",
        "condition": "동일한 userId로 LoanUser 이미 존재",
        "expected": "기존 LoanUser 업데이트, 새 LoanUser 생성 안 함",
        "fail_action": "새 LoanUser 생성 또는 업데이트 실패",
        "importance": "중간"
    },
    "testSignup_WithLoanInterest_ShouldSaveLoanDetails": {
        "id": "UT-46",
        "scenario": "회원가입 서비스 - 대출 정보 저장",
        "function": "대출 관심이 있는 경우 제공된 대출 정보를 LoanUser에 저장",
        "condition": "loanInterest=true, 대출 정보 제공 (job, loanPurpose 등)",
        "expected": "LoanUser에 대출 정보 저장 (job, loanPurpose 등)",
        "fail_action": "대출 정보가 저장되지 않거나 예외 발생",
        "importance": "높음"
    },
    "testSignup_WithEmptyEmail_ShouldThrowException": {
        "id": "UT-47",
        "scenario": "회원가입 서비스 - 빈 이메일 처리",
        "function": "빈 문자열 이메일로 회원가입 시도 시 예외 발생",
        "condition": "email=''",
        "expected": "IllegalArgumentException 발생",
        "fail_action": "예외가 발생하지 않거나 다른 예외 발생",
        "importance": "높음"
    },
    "testSignup_WithNullEmail_ShouldThrowException": {
        "id": "UT-48",
        "scenario": "회원가입 서비스 - null 이메일 처리",
        "function": "null 이메일로 회원가입 시도 시 예외 발생",
        "condition": "email=null",
        "expected": "IllegalArgumentException 발생",
        "fail_action": "예외가 발생하지 않거나 다른 예외 발생",
        "importance": "높음"
    },
    "testSignup_WithInvalidJobType_ShouldSetNull": {
        "id": "UT-49",
        "scenario": "회원가입 서비스 - 잘못된 JobType 처리",
        "function": "유효하지 않은 JobType 값은 null로 저장",
        "condition": "job='INVALID' (존재하지 않는 ENUM 값)",
        "expected": "JobType=null로 저장",
        "fail_action": "예외 발생 또는 잘못된 값 저장",
        "importance": "낮음"
    },
    "testSignup_WithInvalidLoanPurpose_ShouldSetNull": {
        "id": "UT-50",
        "scenario": "회원가입 서비스 - 잘못된 LoanPurpose 처리",
        "function": "유효하지 않은 LoanPurpose 값은 null로 저장",
        "condition": "loanPurpose='INVALID' (존재하지 않는 ENUM 값)",
        "expected": "LoanPurpose=null로 저장",
        "fail_action": "예외 발생 또는 잘못된 값 저장",
        "importance": "낮음"
    },
    # ReportGenerationServiceTest
    "testGenerateReportAsync_ShouldCallLlmReportService": {
        "id": "UT-22",
        "scenario": "리포트 생성 - 비동기 실행",
        "condition": "generateReportAsync(userId)",
        "expected": "CompletableFuture 반환, LlmReportService 호출",
        "importance": "높음"
    },
    "testGenerateReportAsync_WithException_ShouldNotThrow": {
        "id": "UT-23",
        "scenario": "리포트 생성 - 예외 처리",
        "condition": "리포트 생성 중 예외",
        "expected": "CompletableFuture 정상 완료 (예외 로깅만)",
        "importance": "중간"
    },
    "testGenerateReportAsync_ShouldUseCorrectQuarter": {
        "id": "UT-24",
        "scenario": "리포트 생성 - 분기 정보 전달",
        "condition": "generateReportAsync(userId)",
        "expected": "올바른 분기 문자열 전달",
        "importance": "중간"
    },
    # LlmChatServiceTest
    "testSendMessage_WithValidResponse_ShouldReturnChatResponse": {
        "id": "UT-25",
        "scenario": "챗봇 서비스 - 정상 응답",
        "condition": "sendMessage(userId, message, sessionId)",
        "expected": "ChatResponse 반환, answer와 sources 포함",
        "importance": "높음"
    },
    "testSendMessage_WithNullSessionId_ShouldUseDefault": {
        "id": "UT-26",
        "scenario": "챗봇 서비스 - 세션 ID null",
        "condition": "sessionId=null",
        "expected": "기본 세션 ID 사용",
        "importance": "중간"
    },
    "testSendMessage_WithEmptySources_ShouldReturnEmptyList": {
        "id": "UT-27",
        "scenario": "챗봇 서비스 - 소스 없음",
        "condition": "sources=null",
        "expected": "빈 리스트 반환",
        "importance": "낮음"
    },
    "testSendMessage_WithConnectionRefused_ShouldThrowException": {
        "id": "UT-28",
        "scenario": "챗봇 서비스 - 연결 거부",
        "condition": "Connection refused",
        "expected": "RuntimeException (연결 오류 메시지)",
        "importance": "높음"
    },
    "testSendMessage_WithTimeout_ShouldThrowException": {
        "id": "UT-29",
        "scenario": "챗봇 서비스 - 타임아웃",
        "condition": "Read timed out",
        "expected": "RuntimeException (타임아웃 메시지)",
        "importance": "높음"
    },
    "testSendMessage_WithServerError_ShouldThrowException": {
        "id": "UT-30",
        "scenario": "챗봇 서비스 - 서버 오류",
        "condition": "HTTP 500",
        "expected": "RuntimeException (서버 오류 메시지)",
        "importance": "높음"
    },
    # ChatApiTest
    "testSendMessage_WithValidRequest_ShouldReturnOk": {
        "id": "UT-31",
        "scenario": "챗봇 API - 정상 요청",
        "condition": "POST /api/chat, 유효한 ChatRequest",
        "expected": "200 OK, ChatResponse 반환",
        "importance": "높음"
    },
    "testSendMessage_WithException_ShouldReturnInternalServerError": {
        "id": "UT-32",
        "scenario": "챗봇 API - 예외 발생",
        "condition": "서비스 예외",
        "expected": "500 Internal Server Error",
        "importance": "높음"
    },
    # ReportApiTest
    "testGenerateReport_WithValidRequest_ShouldReturnOk": {
        "id": "UT-33",
        "scenario": "리포트 API - 리포트 생성",
        "condition": "POST /api/report/generate",
        "expected": "200 OK, ReportResponse 반환",
        "importance": "높음"
    },
    "testGenerateReport_WithException_ShouldReturnInternalServerError": {
        "id": "UT-34",
        "scenario": "리포트 API - 리포트 생성 실패",
        "condition": "리포트 생성 예외",
        "expected": "500 Internal Server Error",
        "importance": "높음"
    },
    "testDownloadReportPdf_WithValidUserId_ShouldReturnPdf": {
        "id": "UT-35",
        "scenario": "리포트 API - PDF 다운로드",
        "condition": "GET /api/report/pdf/{userId}",
        "expected": "200 OK, PDF 바이트 반환",
        "importance": "높음"
    },
    "testDownloadReportPdf_WithIOException_ShouldReturnError": {
        "id": "UT-36",
        "scenario": "리포트 API - PDF 생성 실패",
        "condition": "IOException 발생",
        "expected": "500 Internal Server Error",
        "importance": "높음"
    },
    "testDownloadReportPdf_ShouldSetCorrectHeaders": {
        "id": "UT-37",
        "scenario": "리포트 API - PDF 헤더 설정",
        "condition": "PDF 다운로드",
        "expected": "Content-Type, Content-Disposition, Content-Length 설정",
        "importance": "중간"
    },
    "testDownloadReportPdf_FileNameShouldContainDate": {
        "id": "UT-38",
        "scenario": "리포트 API - 파일명 형식",
        "condition": "PDF 다운로드",
        "expected": "report_yyyyMMdd_해시.pdf 형식",
        "importance": "낮음"
    },
    "testDownloadReportPdf_WithLargePdf_ShouldHandleCorrectly": {
        "id": "UT-39",
        "scenario": "리포트 API - 대용량 PDF",
        "condition": "10MB PDF",
        "expected": "정상 처리",
        "importance": "낮음"
    },
    # PdfServiceTest
    "testConvertHtmlToPdf_WithInvalidUrl_ShouldThrowIOException": {
        "id": "UT-40",
        "scenario": "PDF 서비스 - 잘못된 URL",
        "condition": 'convertHtmlToPdf("invalid-url")',
        "expected": "IOException 발생",
        "importance": "높음"
    },
    "testConvertHtmlToPdf_WithNullUrl_ShouldThrowException": {
        "id": "UT-41",
        "scenario": "PDF 서비스 - null URL",
        "condition": "convertHtmlToPdf(null)",
        "expected": "예외 발생",
        "importance": "높음"
    },
    "testConvertHtmlToPdf_WithEmptyUrl_ShouldThrowException": {
        "id": "UT-42",
        "scenario": "PDF 서비스 - 빈 URL",
        "condition": 'convertHtmlToPdf("")',
        "expected": "예외 발생",
        "importance": "높음"
    },
    # IntegrationTest
    "testLoginToReportToChatFlow": {
        "id": "IT-01",
        "scenario": "로그인 → 리포트 생성 → 챗봇 대화",
        "function": "사용자 로그인 후 리포트 생성하고 챗봇과 대화하는 전체 플로우 검증",
        "condition": "1) POST /login 성공 (세션 설정)\n2) POST /api/report/generate 호출\n3) POST /api/chat/send 호출",
        "expected": "1) 로그인 성공 (redirect:/), 세션에 userId 설정\n2) 리포트 생성 성공 (200 OK, reportText 반환)\n3) 챗봇 응답 성공 (200 OK, answer와 sources 반환)",
        "fail_action": "인증 실패 시 401, 리포트 생성 실패 시 500, 챗봇 응답 실패 시 500",
        "importance": "높음"
    },
    "testReportGenerationToPdfDownloadFlow": {
        "id": "IT-02",
        "scenario": "리포트 생성 → 리포트 조회 → PDF 다운로드",
        "function": "리포트 생성 후 PDF로 다운로드하는 전체 플로우 검증",
        "condition": "1) POST /api/report/generate 성공\n2) 리포트 조회\n3) GET /api/report/pdf/{userId} 호출",
        "expected": "1) 리포트 생성 성공\n2) 리포트 조회 성공\n3) PDF 파일 다운로드 성공 (Content-Type: application/pdf)",
        "fail_action": "리포트 생성 실패 시 500, 리포트 없음 시 404, PDF 생성 실패 시 500",
        "importance": "높음"
    },
    "testReportToChatModesFlow": {
        "id": "IT-03",
        "scenario": "리포트 생성 → 챗봇 대화 (Summary 모드) → 챗봇 대화 (Analysis 모드)",
        "function": "리포트 생성 후 다양한 챗봇 모드로 대화하는 플로우 검증",
        "condition": "1) 리포트 생성\n2) Summary 모드 요청 (요약)\n3) Analysis 모드 요청 (분석)",
        "expected": "1) 리포트 생성 성공\n2) Summary 모드 응답 반환\n3) Analysis 모드 응답 반환 (Summary와 다른 응답)",
        "fail_action": "리포트 없음 시 Assistant 모드로 fallback, 모드 인식 실패 시 500",
        "importance": "높음"
    },
    "testLoginFailureToReportErrorFlow": {
        "id": "IT-04",
        "scenario": "로그인 실패 → 리포트 생성 시도 → 에러 처리",
        "function": "로그인 실패 후 인증 없이 리포트 생성 시도 시 에러 처리 검증",
        "condition": "1) 잘못된 자격증명으로 로그인 시도\n2) 인증 없이 리포트 생성 시도",
        "expected": "1) 로그인 실패 (redirect:/login)\n2) 인증 오류 (401 또는 403)",
        "fail_action": "인증 없이 리포트 생성 성공 시 보안 취약점",
        "importance": "높음"
    },
    "testChatWithoutReportFallbackFlow": {
        "id": "IT-05",
        "scenario": "리포트 없이 챗봇 대화 → Assistant 모드로 Fallback",
        "function": "리포트 없이 챗봇 대화 시 Assistant 모드로 자동 전환되는지 검증",
        "condition": "리포트 없이 POST /api/chat 호출",
        "expected": "Assistant 모드로 응답 반환 (리포트 기반 모드가 아닌 일반 도움말)",
        "fail_action": "리포트 없음으로 인한 500 오류 또는 빈 응답",
        "importance": "중간"
    }
}

try:
    with open(json_file, 'r', encoding='utf-8') as f:
        data = json.load(f)
    
    # 마크다운 생성
    md_lines = [
        "# FISA-final 프로젝트 테스트 결과",
        "",
        "## 테스트 실행 정보",
        f"- 실행일: {datetime.now().strftime('%Y년 %m월 %d일 %H:%M:%S')}",
        "- 테스트 프레임워크: JUnit 5, Mockito",
        "- 빌드 도구: Gradle",
        "",
        "## 단위 테스트 결과",
        "",
        "| no | 기능 ID | 테스트 시나리오 | 기능 설명 | 테스트 조건 | 예상 결과 | 단위 테스트 결과 | Fail 동작 | 이슈 중요도 |",
        "|----|---------|----------------|----------|------------|----------|----------------|----------|------------|"
    ]
    
    # 통합 테스트와 단위 테스트 분리
    unit_tests = []
    integration_tests = []
    
    for test in data['tests']:
        test_name = test['name']
        class_name = test.get('class', '')
        # 테스트 이름에서 () 제거
        clean_test_name = test_name.rstrip('()')
        # 통합 테스트는 IT-로 시작하는 ID를 가짐
        metadata = test_metadata.get(clean_test_name, {})
        test_id = metadata.get('id', '')
        
        # 통합 테스트 분류 기준:
        # 1. 메타데이터의 ID가 IT-로 시작하거나
        # 2. 클래스 이름이 IntegrationTest이거나
        # 3. 테스트 이름이 IT-로 시작하는 DisplayName 형식이거나
        # 4. 테스트 이름에 특정 패턴이 있으면 (예: "IT-01:", "IT-02:" 등)
        is_integration = (
            test_id.startswith('IT-') or
            class_name == 'IntegrationTest' or
            clean_test_name.startswith('IT-') or
            'IT-0' in clean_test_name or 'IT-1' in clean_test_name
        )
        
        if is_integration:
            integration_tests.append(test)
        else:
            unit_tests.append(test)
    
    # 단위 테스트 먼저 출력
    test_num = 1
    unit_passed = 0
    unit_failed = 0
    unit_skipped = 0
    
    for test in unit_tests:
        class_name = test['class']
        test_name = test['name']
        status = test['status']
        failure_msg = test.get('failure', '')
        
        # 통계
        if status == 'PASS':
            unit_passed += 1
            result = "✅ 성공"
        elif status == 'FAIL':
            unit_failed += 1
            result = "❌ 실패"
        elif status == 'SKIP':
            unit_skipped += 1
            result = "⏭️ 건너뜀"
        else:
            result = "❓ 미실행"
        
        # 메타데이터 찾기
        clean_test_name = test_name.rstrip('()')
        metadata = test_metadata.get(clean_test_name, {})
        
        # 메타데이터를 찾지 못했고, @DisplayName 형식인 경우 시나리오로 검색
        if not metadata:
            # DisplayName에서 시나리오 추출 시도 (예: "IT-01: 로그인 → 리포트 생성 → 챗봇 대화 (wooram.kim)")
            # 1. 정확히 일치하는 scenario 찾기
            for key, meta in test_metadata.items():
                if meta.get('scenario', '') == clean_test_name:
                    metadata = meta
                    break
            
            # 2. 부분 매칭 시도 (사용자명 제거 후 매칭)
            if not metadata and '(' in clean_test_name:
                # "IT-01: 로그인 → 리포트 생성 → 챗봇 대화 (wooram.kim)" -> "IT-01: 로그인 → 리포트 생성 → 챗봇 대화"
                base_scenario = clean_test_name.split(' (')[0]
                for key, meta in test_metadata.items():
                    meta_scenario = meta.get('scenario', '')
                    if base_scenario in meta_scenario or meta_scenario in base_scenario:
                        # 메타데이터 복사 (ID는 유지하되 시나리오는 원본 사용)
                        metadata = meta.copy()
                        metadata['scenario'] = clean_test_name  # 원본 DisplayName 유지
                        break
        
        test_id = metadata.get('id', f'UT-{test_num:02d}')
        scenario = metadata.get('scenario', test_name)
        function = metadata.get('function', '-')
        condition = metadata.get('condition', '-')
        expected = metadata.get('expected', '-')
        fail_action_meta = metadata.get('fail_action', '-')
        importance = metadata.get('importance', '중간')
        
        # 실패 메시지가 있으면 우선 사용, 없으면 메타데이터의 fail_action 사용
        fail_action = failure_msg if failure_msg else fail_action_meta
        
        md_lines.append(
            f"| {test_num} | {test_id} | {scenario} | {function} | {condition} | {expected} | {result} | {fail_action} | {importance} |"
        )
        test_num += 1
    
    # 통합 테스트 섹션 추가
    integration_test_num = 1
    integration_passed = 0
    integration_failed = 0
    integration_skipped = 0
    
    if integration_tests:
        md_lines.extend([
            "",
            "## 통합 테스트 결과",
            "",
            "| no | 기능 ID | 테스트 시나리오 | 기능 설명 | 테스트 조건 | 예상 결과 | 종합 테스트 결과 | Fail 동작 | 이슈 중요도 |",
            "|----|---------|----------------|----------|------------|----------|----------------|----------|------------|"
        ])
        
        for test in integration_tests:
            class_name = test['class']
            test_name = test['name']
            status = test['status']
            failure_msg = test.get('failure', '')
            
            # 통계
            if status == 'PASS':
                integration_passed += 1
                result = "✅ 성공"
            elif status == 'FAIL':
                integration_failed += 1
                result = "❌ 실패"
            elif status == 'SKIP':
                integration_skipped += 1
                result = "⏭️ 건너뜀"
            else:
                result = "❓ 미실행"
            
            # 메타데이터 찾기
            clean_test_name = test_name.rstrip('()')
            metadata = test_metadata.get(clean_test_name, {})
            
            # 메타데이터를 찾지 못했고, @DisplayName 형식인 경우 시나리오로 검색
            if not metadata:
                # DisplayName에서 시나리오 추출 시도
                # 1. 정확히 일치하는 scenario 찾기
                for key, meta in test_metadata.items():
                    if meta.get('scenario', '') == clean_test_name:
                        metadata = meta
                        break
                
                # 2. 부분 매칭 시도 (사용자명 제거 후 매칭)
                if not metadata and '(' in clean_test_name:
                    # "IT-01: 로그인 → 리포트 생성 → 챗봇 대화 (wooram.kim)" -> "IT-01: 로그인 → 리포트 생성 → 챗봇 대화"
                    base_scenario = clean_test_name.split(' (')[0]
                    for key, meta in test_metadata.items():
                        meta_scenario = meta.get('scenario', '')
                        if base_scenario in meta_scenario or meta_scenario in base_scenario:
                            # 메타데이터 복사 (ID는 유지하되 시나리오는 원본 사용)
                            metadata = meta.copy()
                            metadata['scenario'] = clean_test_name  # 원본 DisplayName 유지
                            break
            
            test_id = metadata.get('id', f'IT-{integration_test_num:02d}')
            scenario = metadata.get('scenario', test_name)
            function = metadata.get('function', '-')
            condition = metadata.get('condition', '-')
            expected = metadata.get('expected', '-')
            fail_action_meta = metadata.get('fail_action', '-')
            importance = metadata.get('importance', '중간')
            
            # 실패 메시지가 있으면 우선 사용, 없으면 메타데이터의 fail_action 사용
            fail_action = failure_msg if failure_msg else fail_action_meta
            
            md_lines.append(
                f"| {integration_test_num} | {test_id} | {scenario} | {function} | {condition} | {expected} | {result} | {fail_action} | {importance} |"
            )
            integration_test_num += 1
    
    # 전체 통계 계산
    total_tests = len(data['tests'])
    passed = unit_passed + integration_passed
    failed = unit_failed + integration_failed
    skipped = unit_skipped + integration_skipped
    
    md_lines.extend([
        "",
        "## 테스트 통계",
        f"- 총 테스트 수: {total_tests} (단위 테스트: {len(unit_tests)}, 통합 테스트: {len(integration_tests)})",
        f"- 성공: {passed} (단위: {unit_passed}, 통합: {integration_passed})",
        f"- 실패: {failed} (단위: {unit_failed}, 통합: {integration_failed})",
        f"- 건너뜀: {skipped} (단위: {unit_skipped}, 통합: {integration_skipped})",
        "",
        "## 주요 기능별 테스트 분류",
        "",
        "### 로그인 기능 (UT-01 ~ UT-07)",
        "- LoanUser 우선 조회",
        "- User fallback 조회",
        "- 이름 우선순위 처리",
        "- 입력 검증",
        "",
        "### 회원가입 기능 (UT-08 ~ UT-16)",
        "- 사용자 생성/업데이트",
        "- 대출 정보 저장",
        "- 이메일 검증",
        "- ENUM 처리",
        "",
        "### 로그인 컨트롤러 (UT-17 ~ UT-21)",
        "- HTTP 요청/응답 처리",
        "- 세션 관리",
        "- 리포트 생성 비동기 처리",
        "",
        "### 리포트 생성 (UT-22 ~ UT-24)",
        "- 비동기 처리",
        "- 예외 처리",
        "",
        "### 챗봇 서비스 (UT-25 ~ UT-30)",
        "- HTTP 통신",
        "- 예외 처리 (연결 오류, 타임아웃, 서버 오류)",
        "",
        "### 챗봇 API (UT-31 ~ UT-32)",
        "- REST API 엔드포인트",
        "- 예외 처리",
        "",
        "### 리포트 API (UT-33 ~ UT-39)",
        "- 리포트 생성",
        "- PDF 다운로드",
        "- 파일명 생성",
        "- HTTP 헤더 설정",
        "",
        "### PDF 서비스 (UT-40 ~ UT-42)",
        "- URL 유효성 검증",
        "- 예외 처리",
        "",
        "### 통합 테스트 (IT-01 ~ IT-05)",
        "- 각 테스트는 wooram.kim과 yolo_jo 사용자로 각각 실행됩니다",
        "- 로그인 → 리포트 생성 → 챗봇 대화 플로우",
        "- 리포트 생성 → 리포트 조회 → PDF 다운로드 플로우",
        "- 리포트 생성 → 챗봇 모드별 대화 플로우",
        "- 로그인 실패 → 에러 처리 플로우",
        "- 리포트 없이 챗봇 대화 → Fallback 플로우",
        "",
        "## 이슈 중요도 기준",
        "- **높음**: 핵심 기능, 보안 관련, 데이터 무결성",
        "- **중간**: 일반 기능, 사용자 경험",
        "- **낮음**: 부가 기능, 엣지 케이스"
    ])
    
    # 파일 쓰기
    with open(output_file, 'w', encoding='utf-8') as f:
        f.write('\n'.join(md_lines))
    
    print(f"✅ 테스트 결과 문서 생성 완료: {output_file}")
    print(f"   총 {total_tests}개 테스트: 성공 {passed}, 실패 {failed}, 건너뜀 {skipped}")
    
except Exception as e:
    print(f"❌ 오류 발생: {e}", file=sys.stderr)
    sys.exit(1)
PYTHON_SCRIPT

rm -f "$TEMP_JSON"
