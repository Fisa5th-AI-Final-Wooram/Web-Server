package com.example.demo.controller;

import com.example.demo.service.SignupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SignupController {
    
    @Autowired
    private SignupService signupService;
    
    @GetMapping("/signup")
    public String signupPage() {
        return "signup";
    }
    
    @PostMapping("/signup")
    public String signup(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String passwordConfirm,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam(required = false) Boolean loanInterest,
            @RequestParam(required = false) String job,
            @RequestParam(required = false) Boolean isBusinessOwner,
            @RequestParam(required = false) Long desiredLoanAmount,
            @RequestParam(required = false) Integer desiredLoanPeriod,
            @RequestParam(required = false) String loanPurpose,
            RedirectAttributes redirectAttributes) {
        
        try {
            // 클라이언트 측 비밀번호 확인 (DB 검증 없음)
            if (!password.equals(passwordConfirm)) {
                redirectAttributes.addFlashAttribute("error", "비밀번호가 일치하지 않습니다.");
                return "redirect:/signup";
            }
            
            // SignupRequest 생성
            SignupService.SignupRequest request = new SignupService.SignupRequest();
            request.setUsername(username);
            request.setPassword(password);
            request.setName(name);
            request.setEmail(email);
            request.setLoanInterest(loanInterest);
            request.setJob(job);
            request.setIsBusinessOwner(isBusinessOwner);
            request.setDesiredLoanAmount(desiredLoanAmount);
            request.setDesiredLoanPeriod(desiredLoanPeriod);
            request.setLoanPurpose(loanPurpose);
            
            // 회원가입 처리
            Long userId = signupService.signup(request);
            
            redirectAttributes.addFlashAttribute("success", "회원가입이 완료되었습니다.");
            return "redirect:/login";
            
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/signup";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "회원가입 중 오류가 발생했습니다: " + e.getMessage());
            e.printStackTrace(); // 디버깅을 위해 스택 트레이스 출력
            return "redirect:/signup";
        }
    }
}
