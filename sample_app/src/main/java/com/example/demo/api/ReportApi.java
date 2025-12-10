package com.example.demo.api;

import com.example.demo.service.LlmReportService;
import com.example.demo.service.PdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Tag(name = "Report", description = "AI 리포트 생성")
@RestController
@RequestMapping("/api/report")
public class ReportApi {

    private final LlmReportService llmReportService;
    private final PdfService pdfService;

    public ReportApi(LlmReportService llmReportService, PdfService pdfService) {
        this.llmReportService = llmReportService;
        this.pdfService = pdfService;
    }

    public record ReportRequest(
        String userId,
        String quarter
    ) {}

    public record ReportResponse(
        String userId,
        String reportText
    ) {}

    @Operation(summary = "리포트 생성", description = "LLM 서비스를 통해 고객 리포트를 생성합니다")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "리포트 생성 성공",
            content = @Content(mediaType = "application/json",
                schema = @Schema(implementation = ReportResponse.class))),
        @ApiResponse(responseCode = "500", description = "리포트 생성 실패")
    })
    @PostMapping(value = "/generate", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> generateReport(@RequestBody ReportRequest request) {
        try {
            String reportText = llmReportService.generateReport(request.userId(), request.quarter());
            ReportResponse response = new ReportResponse(request.userId(), reportText);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "리포트 생성 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @Operation(summary = "리포트 PDF 다운로드", description = "고객 리포트를 PDF 형식으로 다운로드합니다")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "PDF 다운로드 성공",
            content = @Content(mediaType = "application/pdf")),
        @ApiResponse(responseCode = "500", description = "PDF 생성 실패")
    })
    @GetMapping(value = "/pdf/{userId}")
    public ResponseEntity<?> downloadReportPdf(@PathVariable String userId) {
        try {
            // 리포트 URL 구성 (LLM 서비스의 리포트 뷰 URL)
            String reportUrl = llmReportService.getReportUrl(userId);
            
            // 리포트 URL을 PDF로 변환
            byte[] pdfBytes = pdfService.convertHtmlToPdf(reportUrl);
            
            // 파일명 생성: report_날짜_해시.pdf
            String fileName = generateReportFileName(userId);
            
            // HTTP 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", fileName);
            headers.setContentLength(pdfBytes.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(pdfBytes);
                    
        } catch (IOException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "PDF 생성 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(error);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "리포트를 불러오는 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(error);
        }
    }
    
    /**
     * 리포트 파일명을 생성합니다.
     * 형식: report_yyyyMMdd_해시.pdf
     * 
     * @param userId 고객 ID
     * @return 파일명 (예: report_20251205_a1b2c3d4.pdf)
     */
    private String generateReportFileName(String userId) {
        try {
            // 날짜 (yyyyMMdd 형식)
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            
            // userId의 간단한 해시값 생성 (앞 8자리만)
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hashBytes = md.digest(userId.getBytes("UTF-8"));
            StringBuilder hash = new StringBuilder();
            for (int i = 0; i < Math.min(4, hashBytes.length); i++) {
                hash.append(String.format("%02x", hashBytes[i]));
            }
            
            return String.format("report_%s_%s.pdf", date, hash.toString());
        } catch (Exception e) {
            // 오류 발생 시 기본 파일명 사용
            return "report_" + userId + ".pdf";
        }
    }
}
