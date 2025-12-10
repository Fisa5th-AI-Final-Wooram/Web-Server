package com.example.demo.service;

import com.example.demo.entity.LoanUser;
import com.example.demo.entity.User;
import com.example.demo.repository.LoanUserRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class SignupService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private LoanUserRepository loanUserRepository;
    
    // TODO: 실제 운영 환경에서는 PasswordEncoder를 사용하여 비밀번호를 암호화해야 합니다.
    // 현재는 보안을 위해 평문으로 저장하고 있으니, Spring Security를 추가하여 암호화를 구현해야 합니다.
    
    @Transactional
    public Long signup(SignupRequest request) {
        // 1. email로 users 테이블에서 user_id만 찾기
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("이메일을 입력해주세요.");
        }
        
        // email로 사용자 찾기 (대소문자 구분 없이)
        User user = userRepository.findByEmail(request.getEmail().trim())
            .orElse(null);
        
        // email로 찾지 못하면 대소문자 무시로 재검색
        if (user == null) {
            user = userRepository.findAll().stream()
                .filter(u -> u.getEmail() != null && 
                        u.getEmail().trim().equalsIgnoreCase(request.getEmail().trim()))
                .findFirst()
                .orElse(null);
        }
        
        if (user == null) {
            throw new IllegalArgumentException("해당 이메일('" + request.getEmail() + "')의 사용자를 찾을 수 없습니다. users 테이블에 먼저 등록되어 있어야 합니다.");
        }
        
        Long userId = user.getUserId();
        
        // 2. loan_user 테이블에 바로 INSERT (대출 관심 여부와 관계없이)
        // 기존 loan_user가 있으면 업데이트, 없으면 생성
        LoanUser loanUser = loanUserRepository.findByUserId(userId)
            .orElse(new LoanUser());
        
        loanUser.setUserId(userId);
        loanUser.setLoginId(request.getUsername());
        loanUser.setName(request.getName());
        
        // 대출 관심이 있는 경우에만 대출 정보 저장
        if (request.getLoanInterest() != null && request.getLoanInterest()) {
            if (request.getJob() != null && !request.getJob().isEmpty()) {
                try {
                    loanUser.setJobType(LoanUser.JobType.valueOf(request.getJob()));
                } catch (IllegalArgumentException e) {
                    // ENUM 값이 맞지 않으면 null로 설정
                    loanUser.setJobType(null);
                }
            }
            
            loanUser.setIsBusinessOwner(
                request.getIsBusinessOwner() != null && request.getIsBusinessOwner()
            );
            
            if (request.getDesiredLoanAmount() != null) {
                // 만원 단위를 원 단위로 변환
                BigDecimal amountInWon = BigDecimal.valueOf(request.getDesiredLoanAmount())
                    .multiply(BigDecimal.valueOf(10000));
                loanUser.setDesiredLoanAmount(amountInWon);
            }
            
            loanUser.setDesiredLoanTermMonths(request.getDesiredLoanPeriod());
            
            if (request.getLoanPurpose() != null && !request.getLoanPurpose().isEmpty()) {
                try {
                    loanUser.setLoanPurpose(LoanUser.LoanPurpose.valueOf(request.getLoanPurpose()));
                } catch (IllegalArgumentException e) {
                    // ENUM 값이 맞지 않으면 null로 설정
                    loanUser.setLoanPurpose(null);
                }
            }
        }
        
        loanUserRepository.save(loanUser);
        
        return userId;
    }
    
    // DTO 클래스
    public static class SignupRequest {
        private String username;
        private String password;
        private String passwordConfirm;
        private String name;
        private String email;
        private Boolean loanInterest;
        private String job;
        private Boolean isBusinessOwner;
        private Long desiredLoanAmount; // 만원 단위
        private Integer desiredLoanPeriod; // 개월 단위
        private String loanPurpose;
        
        // Getters and Setters
        public String getUsername() {
            return username;
        }
        
        public void setUsername(String username) {
            this.username = username;
        }
        
        public String getPassword() {
            return password;
        }
        
        public void setPassword(String password) {
            this.password = password;
        }
        
        public String getPasswordConfirm() {
            return passwordConfirm;
        }
        
        public void setPasswordConfirm(String passwordConfirm) {
            this.passwordConfirm = passwordConfirm;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public String getEmail() {
            return email;
        }
        
        public void setEmail(String email) {
            this.email = email;
        }
        
        public Boolean getLoanInterest() {
            return loanInterest;
        }
        
        public void setLoanInterest(Boolean loanInterest) {
            this.loanInterest = loanInterest;
        }
        
        public String getJob() {
            return job;
        }
        
        public void setJob(String job) {
            this.job = job;
        }
        
        public Boolean getIsBusinessOwner() {
            return isBusinessOwner;
        }
        
        public void setIsBusinessOwner(Boolean isBusinessOwner) {
            this.isBusinessOwner = isBusinessOwner;
        }
        
        public Long getDesiredLoanAmount() {
            return desiredLoanAmount;
        }
        
        public void setDesiredLoanAmount(Long desiredLoanAmount) {
            this.desiredLoanAmount = desiredLoanAmount;
        }
        
        public Integer getDesiredLoanPeriod() {
            return desiredLoanPeriod;
        }
        
        public void setDesiredLoanPeriod(Integer desiredLoanPeriod) {
            this.desiredLoanPeriod = desiredLoanPeriod;
        }
        
        public String getLoanPurpose() {
            return loanPurpose;
        }
        
        public void setLoanPurpose(String loanPurpose) {
            this.loanPurpose = loanPurpose;
        }
    }
}
