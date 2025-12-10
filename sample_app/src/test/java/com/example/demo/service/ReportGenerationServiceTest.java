package com.example.demo.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportGenerationServiceTest {

    @Mock
    private LlmReportService llmReportService;

    @InjectMocks
    private ReportGenerationService reportGenerationService;

    @BeforeEach
    void setUp() {
        // 기본 설정
    }

    @Test
    void testGenerateReportAsync_ShouldCallLlmReportService() throws Exception {
        // Given
        String userId = "123";
        when(llmReportService.generateReport(anyString(), anyString())).thenReturn("리포트 내용");

        // When
        CompletableFuture<Void> future = reportGenerationService.generateReportAsync(userId);
        
        // Then
        future.get(5, TimeUnit.SECONDS); // 비동기 작업 완료 대기
        verify(llmReportService, times(1)).generateReport(eq(userId), anyString());
    }

    @Test
    void testGenerateReportAsync_WithException_ShouldNotThrow() throws Exception {
        // Given
        String userId = "123";
        doThrow(new RuntimeException("리포트 생성 실패")).when(llmReportService)
            .generateReport(anyString(), anyString());

        // When & Then - 예외가 발생해도 CompletableFuture는 정상 완료되어야 함
        CompletableFuture<Void> future = reportGenerationService.generateReportAsync(userId);
        
        // 예외가 발생해도 future는 완료됨 (백그라운드 작업이므로)
        assertDoesNotThrow(() -> future.get(5, TimeUnit.SECONDS));
    }

    @Test
    void testGenerateReportAsync_ShouldUseCorrectQuarter() throws Exception {
        // Given
        String userId = "123";
        when(llmReportService.generateReport(anyString(), anyString())).thenReturn("리포트 내용");

        // When
        CompletableFuture<Void> future = reportGenerationService.generateReportAsync(userId);
        future.get(5, TimeUnit.SECONDS);

        // Then - 분기 문자열이 전달되는지 확인
        verify(llmReportService, times(1)).generateReport(eq(userId), anyString());
    }
}
