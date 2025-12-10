package com.example.demo.controller;

import com.example.demo.service.LlmReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PageController {

    private final LlmReportService llmReportService;

    public PageController(LlmReportService llmReportService) {
        this.llmReportService = llmReportService;
    }

    @GetMapping("/")
    public String index(Model model, jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 이름 가져오기
        String userName = (String) session.getAttribute("userName");
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        return "index";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 이름 가져오기
        String userName = (String) session.getAttribute("userName");
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        // mock KPI
        model.addAttribute("avgCci", 712);
        model.addAttribute("thinRate", 0.38);
        model.addAttribute("coverageQ", "2025 Q2");
        model.addAttribute("riskShare", 0.21);
        return "dashboard";
    }

    @GetMapping("/score/{userId}")
    public String score(@PathVariable String userId, Model model, jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 이름 가져오기
        String userName = (String) session.getAttribute("userName");
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        model.addAttribute("userId", userId);
        // 데모 값
        model.addAttribute("score", 690);
        model.addAttribute("breakdown",
                new int[]{80, 50, 25, 10, 35, 40}); // 요인별 패널티 예시
        return "score";
    }

    @GetMapping("/simulate")
    public String simulate(Model model, jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 이름 가져오기
        String userName = (String) session.getAttribute("userName");
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        return "simulate";
    }

    @GetMapping("/report")
    public String report(Model model, jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 정보 가져오기
        String userName = (String) session.getAttribute("userName");
        Long userId = (Long) session.getAttribute("userId");
        
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        
        // 세션에 userId가 없으면 로그인 페이지로 리다이렉트
        if (userId == null) {
            return "redirect:/login";
        }
        
        try {
            // 세션의 userId를 문자열로 변환하여 리포트 조회
            String userIdStr = String.valueOf(userId);
            String reportHtml = llmReportService.getReportHtml(userIdStr);
            model.addAttribute("reportHtml", reportHtml);
            model.addAttribute("userId", userIdStr);
        } catch (Exception e) {
            model.addAttribute("error", "리포트를 불러오는 중 오류가 발생했습니다: " + e.getMessage());
        }
        return "report";
    }
    
    // 기존 경로도 지원 (하위 호환성)
    @GetMapping("/report/{userId}")
    public String reportByUserId(@PathVariable String userId, Model model, jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 이름 가져오기
        String userName = (String) session.getAttribute("userName");
        Long sessionUserId = (Long) session.getAttribute("userId");
        
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        
        // 세션의 userId가 있으면 세션의 userId 사용, 없으면 경로의 userId 사용
        String targetUserId = (sessionUserId != null) ? String.valueOf(sessionUserId) : userId;
        
        try {
            String reportHtml = llmReportService.getReportHtml(targetUserId);
            model.addAttribute("reportHtml", reportHtml);
            model.addAttribute("userId", targetUserId);
        } catch (Exception e) {
            model.addAttribute("error", "리포트를 불러오는 중 오류가 발생했습니다: " + e.getMessage());
        }
        return "report";
    }

    @GetMapping("/chatbot")
    public String chatbot(
            @org.springframework.web.bind.annotation.RequestParam(required = false) String userId, 
            Model model,
            jakarta.servlet.http.HttpSession session) {
        // 세션에서 사용자 이름 가져오기
        String userName = (String) session.getAttribute("userName");
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
        if (userId != null) {
            model.addAttribute("userId", userId);
        }
        return "chatbot";
    }
}
