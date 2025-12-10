package com.example.demo.api;

import com.example.demo.service.LlmReportService;
import com.example.demo.service.PdfService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportApiTest {

    @Mock
    private LlmReportService llmReportService;

    @Mock
    private PdfService pdfService;

    @InjectMocks
    private ReportApi reportApi;

    @BeforeEach
    void setUp() {
        // 기본 설정
    }

    @Test
    void testGenerateReport_WithValidRequest_ShouldReturnOk() {
        // Given
        ReportApi.ReportRequest request = new ReportApi.ReportRequest(
            "123",
            "2025Q2"
        );

        String reportText = "# 리포트\n\n내용입니다.";
        when(llmReportService.generateReport("123", "2025Q2"))
            .thenReturn(reportText);

        // When
        ResponseEntity<?> response = reportApi.generateReport(request);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        
        ReportApi.ReportResponse reportResponse = (ReportApi.ReportResponse) response.getBody();
        assertEquals("123", reportResponse.userId());
        assertEquals(reportText, reportResponse.reportText());
    }

    @Test
    void testGenerateReport_WithException_ShouldReturnInternalServerError() {
        // Given
        ReportApi.ReportRequest request = new ReportApi.ReportRequest(
            "123",
            "2025Q2"
        );

        when(llmReportService.generateReport(anyString(), anyString()))
            .thenThrow(new RuntimeException("리포트 생성 실패"));

        // When
        ResponseEntity<?> response = reportApi.generateReport(request);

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
    void testDownloadReportPdf_WithValidUserId_ShouldReturnPdf() throws IOException {
        // Given
        String userId = "123";
        String reportUrl = "http://localhost:8000/report/view/123";
        byte[] pdfBytes = "PDF_CONTENT".getBytes();

        when(llmReportService.getReportUrl(userId)).thenReturn(reportUrl);
        when(pdfService.convertHtmlToPdf(reportUrl)).thenReturn(pdfBytes);

        // When
        ResponseEntity<?> response = reportApi.downloadReportPdf(userId);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(pdfBytes, response.getBody());
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getContentType().toString().contains("application/pdf"));
    }

    @Test
    void testDownloadReportPdf_WithIOException_ShouldReturnError() throws IOException {
        // Given
        String userId = "123";
        String reportUrl = "http://localhost:8000/report/view/123";

        when(llmReportService.getReportUrl(userId)).thenReturn(reportUrl);
        when(pdfService.convertHtmlToPdf(reportUrl))
            .thenThrow(new IOException("PDF 생성 실패"));

        // When
        ResponseEntity<?> response = reportApi.downloadReportPdf(userId);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        
        @SuppressWarnings("unchecked")
        Map<String, String> error = (Map<String, String>) response.getBody();
        assertNotNull(error);
        assertTrue(error.containsKey("error"));
        assertTrue(error.get("error").contains("PDF 생성 중 오류"));
    }

    @Test
    void testDownloadReportPdf_WithGeneralException_ShouldReturnError() throws IOException {
        // Given
        String userId = "123";
        String reportUrl = "http://localhost:8000/report/view/123";

        when(llmReportService.getReportUrl(userId)).thenReturn(reportUrl);
        when(pdfService.convertHtmlToPdf(reportUrl))
            .thenThrow(new RuntimeException("예상치 못한 오류"));

        // When
        ResponseEntity<?> response = reportApi.downloadReportPdf(userId);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        
        @SuppressWarnings("unchecked")
        Map<String, String> error = (Map<String, String>) response.getBody();
        assertNotNull(error);
        assertTrue(error.containsKey("error"));
    }

    @Test
    void testDownloadReportPdf_ShouldSetCorrectHeaders() throws IOException {
        // Given
        String userId = "123";
        String reportUrl = "http://localhost:8000/report/view/123";
        byte[] pdfBytes = new byte[1024]; // 1KB PDF

        when(llmReportService.getReportUrl(userId)).thenReturn(reportUrl);
        when(pdfService.convertHtmlToPdf(reportUrl)).thenReturn(pdfBytes);

        // When
        ResponseEntity<?> response = reportApi.downloadReportPdf(userId);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        // Content-Type 검증
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getContentType().toString().contains("application/pdf"));
        
        // Content-Disposition 검증
        // setContentDispositionFormData는 헤더 문자열을 직접 설정하므로 헤더에서 확인
        String dispositionHeader = response.getHeaders().getFirst("Content-Disposition");
        assertNotNull(dispositionHeader, "Content-Disposition 헤더가 설정되어야 합니다");
        assertTrue(dispositionHeader.contains("attachment"), 
            "Content-Disposition 헤더에 attachment가 포함되어야 합니다: " + dispositionHeader);
        assertTrue(dispositionHeader.contains(".pdf") || dispositionHeader.contains("filename"), 
            "Content-Disposition 헤더에 파일명이 포함되어야 합니다: " + dispositionHeader);
        
        // ContentDisposition 객체로도 확인 (있는 경우)
        var contentDisposition = response.getHeaders().getContentDisposition();
        if (contentDisposition != null) {
            // ContentDisposition 객체가 있으면 추가 검증
            String filename = contentDisposition.getFilename();
            if (filename != null) {
                assertTrue(filename.contains(".pdf") || filename.contains("%2Epdf"), 
                    "파일명은 .pdf 확장자를 포함해야 합니다: " + filename);
            }
        }
        
        // Content-Length 검증
        assertEquals(pdfBytes.length, response.getHeaders().getContentLength());
    }

    @Test
    void testDownloadReportPdf_FileNameShouldContainDate() throws IOException {
        // Given
        String userId = "123";
        String reportUrl = "http://localhost:8000/report/view/123";
        byte[] pdfBytes = new byte[1024];

        when(llmReportService.getReportUrl(userId)).thenReturn(reportUrl);
        when(pdfService.convertHtmlToPdf(reportUrl)).thenReturn(pdfBytes);

        // When
        ResponseEntity<?> response = reportApi.downloadReportPdf(userId);

        // Then
        String filename = response.getHeaders().getContentDisposition().getFilename();
        assertNotNull(filename);
        // 파일명 형식: report_yyyyMMdd_해시.pdf
        assertTrue(filename.startsWith("report_"));
        assertTrue(filename.endsWith(".pdf"));
        // 날짜 형식 확인 (yyyyMMdd)
        String datePart = filename.substring(7, 15); // "report_" 다음 8자리
        assertTrue(datePart.matches("\\d{8}"));
    }

    @Test
    void testDownloadReportPdf_WithLargePdf_ShouldHandleCorrectly() throws IOException {
        // Given
        String userId = "123";
        String reportUrl = "http://localhost:8000/report/view/123";
        byte[] largePdfBytes = new byte[10 * 1024 * 1024]; // 10MB PDF

        when(llmReportService.getReportUrl(userId)).thenReturn(reportUrl);
        when(pdfService.convertHtmlToPdf(reportUrl)).thenReturn(largePdfBytes);

        // When
        ResponseEntity<?> response = reportApi.downloadReportPdf(userId);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(largePdfBytes.length, response.getHeaders().getContentLength());
        assertEquals(largePdfBytes, response.getBody());
    }
}
