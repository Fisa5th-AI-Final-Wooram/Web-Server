package com.example.demo.service;

import com.example.demo.entity.LoanUser;
import com.example.demo.entity.User;
import com.example.demo.repository.LoanUserRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LoginService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private LoanUserRepository loanUserRepository;
    
    /**
     * 로그인 결과 DTO
     */
    public static class LoginResult {
        private User user;
        private String name; // loan_user의 name 또는 user의 name
        
        public LoginResult(User user, String name) {
            this.user = user;
            this.name = name;
        }
        
        public User getUser() {
            return user;
        }
        
        public String getName() {
            return name;
        }
    }
    
    /**
     * 아이디로 사용자 찾기 (비밀번호 검증 없음)
     * loan_user 테이블의 loginId로 먼저 찾고, user_id로 users 테이블에서 조회
     * @param username 아이디 (loginId)
     * @return 로그인 결과 (User와 이름 포함), 없으면 null
     */
    public LoginResult loginByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        
        String trimmedUsername = username.trim();
        
        // 1. loan_user 테이블에서 loginId로 찾기
        LoanUser loanUser = loanUserRepository.findByLoginId(trimmedUsername)
            .orElse(null);
        
        if (loanUser != null) {
            // loan_user에서 찾은 user_id로 users 테이블에서 조회
            User user = userRepository.findById(loanUser.getUserId())
                .orElse(null);
            
            if (user != null) {
                // loan_user의 name이 있으면 사용, 없으면 user의 name 사용
                String name = (loanUser.getName() != null && !loanUser.getName().trim().isEmpty()) 
                    ? loanUser.getName() 
                    : (user.getName() != null ? user.getName() : "");
                return new LoginResult(user, name);
            }
        }
        
        // 2. loan_user에서 못 찾으면 users 테이블에서 직접 조회 (기존 방식)
        User user = userRepository.findByUsername(trimmedUsername)
            .orElse(null);
        
        if (user != null) {
            String name = user.getName() != null ? user.getName() : "";
            return new LoginResult(user, name);
        }
        
        return null;
    }
}
