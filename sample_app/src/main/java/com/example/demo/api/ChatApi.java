package com.example.demo.api;

import com.example.demo.service.LlmChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "Chat", description = "AI 챗봇")
@RestController
@RequestMapping("/api/chat")
public class ChatApi {

    private final LlmChatService llmChatService;

    public ChatApi(LlmChatService llmChatService) {
        this.llmChatService = llmChatService;
    }

    public record ChatRequest(
        String userId,
        String message,
        String sessionId
    ) {}

    public record ChatResponse(
        String answer,
        java.util.List<String> sources
    ) {}

    @Operation(summary = "챗봇 메시지 전송", description = "리포트와 관련된 질문에 답변을 받습니다")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "챗봇 응답 성공",
            content = @Content(mediaType = "application/json",
                schema = @Schema(implementation = ChatResponse.class))),
        @ApiResponse(responseCode = "500", description = "챗봇 응답 실패")
    })
    @PostMapping(value = "/send", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> sendMessage(@RequestBody ChatRequest request) {
        try {
            LlmChatService.ChatResponse response = llmChatService.sendMessage(
                request.userId(),
                request.message(),
                request.sessionId()
            );
            ChatResponse chatResponse = new ChatResponse(
                response.getAnswer(),
                response.getSources()
            );
            return ResponseEntity.ok(chatResponse);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "챗봇 응답 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
