package com.example.demo.api;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@Tag(name = "CCI", description = "신용보완지수 계산")
@RestController
@RequestMapping("/api/cci")
@Validated
public class CciApi {

    // 요청/응답 DTO
    public record ScoreRequest(
        @DecimalMin("0.0") @DecimalMax("1.0") double insufficientRate, // 잔액부족 비율(0~1)
        @Min(0) @Max(3) int lateSubscription,
        @Min(0) @Max(3) int lateTelecom,
        @Min(0) @Max(3) int lateUtility,
        @DecimalMin("0.0") @DecimalMax("1.0") double spendTravel,
        @DecimalMin("0.0") @DecimalMax("1.0") double spendLeisure,
        @DecimalMin("0.0") @DecimalMax("1.0") double spendBeauty,
        @DecimalMin("0.0") @DecimalMax("1.0") double spendSports,
        @DecimalMin("0.0") @DecimalMax("1.0") double spendContent,
        @Min(0) long studentLoanAmount,
        @Min(0) @Max(3) int studentLoanLate
    ) {}

    public record ScoreResponse(
        int score, Map<String,Integer> penalties
    ) {}

    @Operation(summary = "점수 계산", description = "가설 v0 가중치로 CCI 산출")
    @ApiResponses({
        @ApiResponse(responseCode="200", description="OK",
            content=@Content(mediaType="application/json",
                schema=@Schema(implementation=ScoreResponse.class)))
    })
    @PostMapping(value="/calc", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ScoreResponse calc(@Valid @RequestBody ScoreRequest r) {
        int base = 800;
        Map<String,Integer> p = new LinkedHashMap<>();

        // 패널티 계산
        p.put("잔액부족", r.insufficientRate() >= 0.10 ? 80 : 0);
        p.put("정기구독연체", r.lateSubscription() * 25);
        p.put("통신비연체", r.lateTelecom() * 25);
        p.put("공과금연체", r.lateUtility() * 25);

        // ⚠️ 참고: 아래 가중치 합이 1.0을 넘지 않도록 관리하세요.
        double ecomWeighted =
            r.spendTravel()*0.3 + r.spendLeisure()*0.25 +
            r.spendBeauty()*0.15 + r.spendSports()*0.15 +
            r.spendContent()*0.15; // 총합 1.0
        int ecomPenalty = (int) Math.min(120, Math.round(ecomWeighted * 100));
        p.put("SNS/이커머스", ecomPenalty);

        int loanPenalty = r.studentLoanLate()*30 +
                          (int)Math.min(120, Math.round(r.studentLoanAmount()/1_000_000.0));
        p.put("학자금대출", loanPenalty);

        int totalPenalty = p.values().stream().mapToInt(i->i).sum();
        int score = Math.max(300, base - totalPenalty); // 하한선 300

        return new ScoreResponse(score, p);
    }
}
