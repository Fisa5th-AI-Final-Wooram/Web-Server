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
public class LlmChatService {

    private static final Logger logger = LoggerFactory.getLogger(LlmChatService.class);
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${llm.service.url:http://localhost:8000}")
    private String llmServiceUrl;
    
    private final int connectTimeout;
    private final int readTimeout;

    public LlmChatService(
            @Value("${llm.service.timeout.connect:10000}") int connectTimeout,
            @Value("${llm.service.timeout.read:60000}") int readTimeout) {
        // RestTemplate에 타임아웃 설정
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        
        this.restTemplate = new RestTemplate(factory);
        this.objectMapper = new ObjectMapper();
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
    }

    /**
     * Python LLM 서비스의 챗봇에 메시지를 전송합니다.
     * 
     * @param userId 고객 ID
     * @param message 사용자 메시지
     * @param sessionId 세션 ID (선택사항)
     * @return 챗봇 응답
     */
    public ChatResponse sendMessage(String userId, String message, String sessionId) {
        long startTime = System.currentTimeMillis();
        try {
            String url = llmServiceUrl + "/v1/chat";
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("customer_id", userId);
            requestBody.put("message", message);
            requestBody.put("session_id", sessionId != null ? sessionId : "default");
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            logger.info("🔗 챗봇 메시지 전송: {} (고객 ID: {})", url, userId);
            
            ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                request,
                Map.class
            );
            
            long elapsedTime = System.currentTimeMillis() - startTime;
            logger.info("✅ 챗봇 응답 수신 완료 (소요 시간: {}ms)", elapsedTime);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                String answer = (String) body.getOrDefault("answer", "응답을 받을 수 없습니다.");
                @SuppressWarnings("unchecked")
                java.util.List<String> sources = (java.util.List<String>) body.getOrDefault("sources", java.util.Collections.emptyList());
                
                return new ChatResponse(answer, sources);
            } else {
                throw new RuntimeException("챗봇 응답 실패: " + response.getStatusCode());
            }
        } catch (org.springframework.web.client.ResourceAccessException e) {
            long elapsedTime = System.currentTimeMillis() - startTime;
            String errorMsg = e.getMessage();
            logger.error("❌ 챗봇 서비스 연결 오류 (경과 시간: {}ms): {}", elapsedTime, errorMsg, e);
            
            if (errorMsg != null) {
                if (errorMsg.contains("Connection refused")) {
                    throw new RuntimeException("Python LLM 서비스(" + llmServiceUrl + ")에 연결할 수 없습니다. 서비스가 실행 중인지 확인해주세요.", e);
                } else if (errorMsg.contains("timeout") || errorMsg.contains("Read timed out")) {
                    throw new RuntimeException("챗봇 응답 시간 초과 (읽기 타임아웃: " + (readTimeout/1000) + "초). 잠시 후 다시 시도해주세요.", e);
                } else if (errorMsg.contains("Connect timed out")) {
                    throw new RuntimeException("챗봇 서비스 연결 시간 초과 (연결 타임아웃: " + (connectTimeout/1000) + "초). 서비스가 실행 중인지 확인해주세요.", e);
                }
            }
            throw new RuntimeException("챗봇 서비스 호출 중 네트워크 오류 발생: " + errorMsg, e);
        } catch (org.springframework.web.client.HttpServerErrorException e) {
            long elapsedTime = System.currentTimeMillis() - startTime;
            logger.error("❌ 챗봇 서비스 서버 오류 (경과 시간: {}ms, 상태 코드: {}): {}", elapsedTime, e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("챗봇 서비스에서 서버 오류 발생 (상태 코드: " + e.getStatusCode() + "). 서비스 로그를 확인해주세요.", e);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            throw new RuntimeException("챗봇 서비스 요청 오류 (상태 코드: " + e.getStatusCode() + "): " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            throw new RuntimeException("챗봇 서비스 호출 중 오류 발생: " + e.getMessage(), e);
        }
    }

    /**
     * 챗봇 응답을 담는 내부 클래스
     */
    public static class ChatResponse {
        private final String answer;
        private final java.util.List<String> sources;

        public ChatResponse(String answer, java.util.List<String> sources) {
            this.answer = answer;
            this.sources = sources != null ? sources : java.util.Collections.emptyList();
        }

        public String getAnswer() {
            return answer;
        }

        public java.util.List<String> getSources() {
            return sources;
        }
    }
}
