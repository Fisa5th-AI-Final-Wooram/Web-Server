package com.example.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class ReportGenerationService {
    
    private static final Logger logger = LoggerFactory.getLogger(ReportGenerationService.class);
    
    @Autowired
    private LlmReportService llmReportService;
    
    /**
     * 백그라운드에서 리포트를 생성합니다.
     * 비동기로 실행되어 사용자 대기 없이 진행됩니다.
     */
    @Async
    public CompletableFuture<Void> generateReportAsync(String userId) {
        return CompletableFuture.runAsync(() -> {
            try {
                logger.info("백그라운드 리포트 생성 시작: userId={}", userId);
                // 현재 분기 계산 (예: 2025Q2)
                String quarter = "2025Q2"; // 필요시 동적으로 계산
                llmReportService.generateReport(userId, quarter);
                logger.info("백그라운드 리포트 생성 완료: userId={}", userId);
            } catch (Exception e) {
                // 백그라운드 작업이므로 에러 로깅만 수행
                logger.error("백그라운드 리포트 생성 실패: userId={}, error={}", userId, e.getMessage(), e);
            }
        });
    }
}
