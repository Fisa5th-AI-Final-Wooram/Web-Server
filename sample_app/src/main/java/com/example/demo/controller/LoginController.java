package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.service.LoginService;
import com.example.demo.service.ReportGenerationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LoginController {
    
    @Autowired
    private LoginService loginService;
    
    @Autowired
    private ReportGenerationService reportGenerationService;
    
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }
    
    @PostMapping("/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password, // 비밀번호는 받지만 사용하지 않음
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        
        try {
            // 아이디로 사용자 찾기 (비밀번호 검증 없음, 비밀번호는 형식상만 받음)
            LoginService.LoginResult loginResult = loginService.loginByUsername(username);
            
            if (loginResult == null || loginResult.getUser() == null) {
                redirectAttributes.addFlashAttribute("error", "해당 아이디의 사용자를 찾을 수 없습니다.");
                return "redirect:/login";
            }
            
            User user = loginResult.getUser();
            String userName = loginResult.getName(); // loan_user의 name 또는 user의 name
            
            // 세션에 사용자 정보 저장
            session.setAttribute("userId", user.getUserId());
            session.setAttribute("username", user.getUsername());
            session.setAttribute("userName", userName); // 이름 저장
            
            // 백그라운드로 리포트 생성 시작 (에러가 발생해도 로그인은 성공)
            try {
                String userIdStr = String.valueOf(user.getUserId());
                reportGenerationService.generateReportAsync(userIdStr);
            } catch (Exception e) {
                // 리포트 생성 시작 실패해도 로그인은 성공 처리
                System.err.println("리포트 생성 시작 실패 (로그인은 성공): " + e.getMessage());
                e.printStackTrace();
            }
            
            // 환영 메시지와 함께 메인 화면으로 리다이렉트
            if (userName != null && !userName.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("success", userName + "님 환영합니다.");
            } else {
                redirectAttributes.addFlashAttribute("success", "환영합니다.");
            }
            return "redirect:/";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "로그인 중 오류가 발생했습니다: " + e.getMessage());
            e.printStackTrace();
            return "redirect:/login";
        }
    }
    
    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("success", "로그아웃되었습니다.");
        return "redirect:/login";
    }
}
