package com.example.demo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class LlmReportService {

    private static final Logger logger = LoggerFactory.getLogger(LlmReportService.class);
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${llm.service.url:http://localhost:8000}")
    private String llmServiceUrl;
    
    private final int connectTimeout;
    private final int readTimeout;

    public LlmReportService(
            @Value("${llm.service.timeout.connect:5000}") int connectTimeout,
            @Value("${llm.service.timeout.read:120000}") int readTimeout) {
        // RestTemplate에 타임아웃 설정
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout); // 연결 타임아웃: 기본 5초
        factory.setReadTimeout(readTimeout); // 읽기 타임아웃: 기본 120초 (LLM 호출은 시간이 걸릴 수 있음)
        
        this.restTemplate = new RestTemplate(factory);
        this.objectMapper = new ObjectMapper();
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
    }

    /**
     * Python LLM 서비스에서 리포트를 생성합니다.
     * 
     * @param userId 고객 ID
     * @param quarter 분기 (예: "2025Q2")
     * @return 리포트 텍스트 (Markdown 형식)
     */
    public String generateReport(String userId, String quarter) {
        try {
            String url = llmServiceUrl + "/v1/generate_report";
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("user_id", userId);  // LLM 서버는 user_id를 기대함
            // quarter는 LLM 서버에서 사용하지 않으므로 제거
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                request,
                Map.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                // LLM 서버 응답 구조: { "user_id", "username", "report_id", "credit_grade", "comparison_analysis", "llm_analysis" }
                // 리포트 텍스트는 llm_analysis에서 추출하거나, 리포트 ID를 사용하여 HTML 리포트를 가져올 수 있음
                String reportId = String.valueOf(body.getOrDefault("report_id", ""));
                String creditGrade = String.valueOf(body.getOrDefault("credit_grade", ""));
                String username = String.valueOf(body.getOrDefault("username", ""));
                
                // 리포트 생성 성공 메시지 반환 (실제로는 HTML 리포트를 가져와야 할 수 있음)
                return String.format("리포트가 성공적으로 생성되었습니다.\n사용자: %s\n신용등급: %s\n리포트 ID: %s", 
                    username, creditGrade, reportId);
            } else {
                throw new RuntimeException("리포트 생성 실패: " + response.getStatusCode());
            }
        } catch (org.springframework.web.client.ResourceAccessException e) {
            String errorMsg = e.getMessage();
            if (errorMsg != null) {
                if (errorMsg.contains("Connection refused")) {
                    throw new RuntimeException("Python LLM 서비스(" + llmServiceUrl + ")에 연결할 수 없습니다. 서비스가 실행 중인지 확인해주세요.", e);
                } else if (errorMsg.contains("timeout") || errorMsg.contains("Read timed out")) {
                    throw new RuntimeException("Python LLM 서비스 응답 시간 초과 (읽기 타임아웃: " + (readTimeout/1000) + "초). LLM 처리에 시간이 오래 걸리고 있습니다. 잠시 후 다시 시도해주세요.", e);
                } else if (errorMsg.contains("Connect timed out")) {
                    throw new RuntimeException("Python LLM 서비스 연결 시간 초과 (연결 타임아웃: " + (connectTimeout/1000) + "초). 서비스가 실행 중인지 확인해주세요.", e);
                }
            }
            throw new RuntimeException("LLM 서비스 호출 중 네트워크 오류 발생: " + errorMsg, e);
        } catch (org.springframework.web.client.HttpServerErrorException e) {
            throw new RuntimeException("Python LLM 서비스에서 서버 오류 발생 (상태 코드: " + e.getStatusCode() + "). 서비스 로그를 확인해주세요.", e);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            throw new RuntimeException("Python LLM 서비스 요청 오류 (상태 코드: " + e.getStatusCode() + "): " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            throw new RuntimeException("LLM 서비스 호출 중 오류 발생: " + e.getMessage(), e);
        }
    }

    /**
     * 리포트 뷰 URL을 반환합니다.
     * 
     * @param userId 고객 ID
     * @return 리포트 뷰 URL (예: http://localhost:8000/report/view/1)
     */
    public String getReportUrl(String userId) {
        return llmServiceUrl + "/report/view/" + userId;
    }
    
    /**
     * Python LLM 서비스에서 리포트 HTML을 가져옵니다.
     * 
     * @param userId 고객 ID
     * @return 리포트 HTML
     */
    public String getReportHtml(String userId) {
        long startTime = System.currentTimeMillis();
        try {
            String url = llmServiceUrl + "/report/view/" + userId;
            logger.info("🔗 Python LLM 서비스 연결 시도: {} (고객 ID: {})", url, userId);
            logger.info("   연결 타임아웃: {}ms, 읽기 타임아웃: {}ms", connectTimeout, readTimeout);
            
            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                null,
                String.class
            );
            
            long elapsedTime = System.currentTimeMillis() - startTime;
            logger.info("✅ Python LLM 서비스 응답 수신 완료 (소요 시간: {}ms)", elapsedTime);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody();
            } else {
                throw new RuntimeException("리포트 HTML 가져오기 실패: " + response.getStatusCode());
            }
        } catch (org.springframework.web.client.ResourceAccessException e) {
            long elapsedTime = System.currentTimeMillis() - startTime;
            String errorMsg = e.getMessage();
            logger.error("❌ Python LLM 서비스 연결 오류 (경과 시간: {}ms): {}", elapsedTime, errorMsg, e);
            
            if (errorMsg != null) {
                if (errorMsg.contains("Connection refused")) {
                    throw new RuntimeException("Python LLM 서비스(" + llmServiceUrl + ")에 연결할 수 없습니다. 서비스가 실행 중인지 확인해주세요.", e);
                } else if (errorMsg.contains("timeout") || errorMsg.contains("Read timed out")) {
                    throw new RuntimeException("Python LLM 서비스 응답 시간 초과 (읽기 타임아웃: " + (readTimeout/1000) + "초, 경과 시간: " + (elapsedTime/1000) + "초). LLM 처리에 시간이 오래 걸리고 있습니다. 잠시 후 다시 시도해주세요.", e);
                } else if (errorMsg.contains("Connect timed out")) {
                    throw new RuntimeException("Python LLM 서비스 연결 시간 초과 (연결 타임아웃: " + (connectTimeout/1000) + "초). 서비스가 실행 중인지 확인해주세요.", e);
                }
            }
            throw new RuntimeException("LLM 서비스 호출 중 네트워크 오류 발생: " + errorMsg, e);
        } catch (org.springframework.web.client.HttpServerErrorException e) {
            long elapsedTime = System.currentTimeMillis() - startTime;
            logger.error("❌ Python LLM 서비스 서버 오류 (경과 시간: {}ms, 상태 코드: {}): {}", elapsedTime, e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Python LLM 서비스에서 서버 오류 발생 (상태 코드: " + e.getStatusCode() + "). 서비스 로그를 확인해주세요.", e);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            throw new RuntimeException("Python LLM 서비스 요청 오류 (상태 코드: " + e.getStatusCode() + "): " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            throw new RuntimeException("LLM 서비스 호출 중 오류 발생: " + e.getMessage(), e);
        }
    }
}
