package com.example.demo.config;

import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class WebConfig {
    
    /**
     * 모든 컨트롤러에서 자동으로 세션의 userName을 모델에 추가
     */
    @ModelAttribute
    public void addUserToModel(Model model, HttpSession session) {
        String userName = (String) session.getAttribute("userName");
        if (userName != null) {
            model.addAttribute("userName", userName);
        }
    }
}
