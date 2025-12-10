package com.example.demo.api;

import com.example.demo.service.LlmChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatApiTest {

    @Mock
    private LlmChatService llmChatService;

    @InjectMocks
    private ChatApi chatApi;

    @BeforeEach
    void setUp() {
        // 기본 설정
    }

    @Test
    void testSendMessage_WithValidRequest_ShouldReturnOk() {
        // Given
        ChatApi.ChatRequest request = new ChatApi.ChatRequest(
            "123",
            "안녕하세요",
            "session123"
        );

        LlmChatService.ChatResponse serviceResponse = 
            new LlmChatService.ChatResponse(
                "안녕하세요! 무엇을 도와드릴까요?",
                Arrays.asList("source1", "source2")
            );

        when(llmChatService.sendMessage(
            eq("123"),
            eq("안녕하세요"),
            eq("session123")
        )).thenReturn(serviceResponse);

        // When
        ResponseEntity<?> response = chatApi.sendMessage(request);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        
        ChatApi.ChatResponse chatResponse = (ChatApi.ChatResponse) response.getBody();
        assertEquals("안녕하세요! 무엇을 도와드릴까요?", chatResponse.answer());
        assertEquals(2, chatResponse.sources().size());
    }

    @Test
    void testSendMessage_WithException_ShouldReturnInternalServerError() {
        // Given
        ChatApi.ChatRequest request = new ChatApi.ChatRequest(
            "123",
            "질문",
            "session123"
        );

        when(llmChatService.sendMessage(anyString(), anyString(), anyString()))
            .thenThrow(new RuntimeException("서비스 오류"));

        // When
        ResponseEntity<?> response = chatApi.sendMessage(request);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        
        @SuppressWarnings("unchecked")
        Map<String, String> error = (Map<String, String>) response.getBody();
        assertNotNull(error);
        assertTrue(error.containsKey("error"));
        assertTrue(error.get("error").contains("오류가 발생했습니다"));
    }

    @Test
    void testSendMessage_WithNullSources_ShouldReturnEmptyList() {
        // Given
        ChatApi.ChatRequest request = new ChatApi.ChatRequest(
            "123",
            "질문",
            "session123"
        );

        LlmChatService.ChatResponse serviceResponse = 
            new LlmChatService.ChatResponse("답변", null);

        when(llmChatService.sendMessage(anyString(), anyString(), anyString()))
            .thenReturn(serviceResponse);

        // When
        ResponseEntity<?> response = chatApi.sendMessage(request);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        ChatApi.ChatResponse chatResponse = (ChatApi.ChatResponse) response.getBody();
        assertNotNull(chatResponse);
        assertTrue(chatResponse.sources().isEmpty());
    }
}
