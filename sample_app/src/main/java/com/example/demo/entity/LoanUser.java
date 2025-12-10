package com.example.demo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan_user", 
       uniqueConstraints = @UniqueConstraint(name = "uq_loan_user_login_id", columnNames = "id"),
       indexes = @Index(name = "idx_loan_user_name", columnList = "name"))
public class LoanUser {
    
    @Id
    @Column(name = "user_id")
    private Long userId;
    
    @Column(name = "id", nullable = false, length = 50)
    private String loginId;
    
    @Column(name = "name", nullable = false, length = 50)
    private String name;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "job_type")
    private JobType jobType;
    
    @Column(name = "is_business_owner", nullable = false)
    private Boolean isBusinessOwner = false;
    
    @Column(name = "desired_loan_amount", precision = 15, scale = 2)
    private BigDecimal desiredLoanAmount;
    
    @Column(name = "desired_loan_term_months")
    private Integer desiredLoanTermMonths;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "loan_purpose")
    private LoanPurpose loanPurpose;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Getters and Setters
    public Long getUserId() {
        return userId;
    }
    
    public void setUserId(Long userId) {
        this.userId = userId;
    }
    
    public String getLoginId() {
        return loginId;
    }
    
    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public JobType getJobType() {
        return jobType;
    }
    
    public void setJobType(JobType jobType) {
        this.jobType = jobType;
    }
    
    public Boolean getIsBusinessOwner() {
        return isBusinessOwner;
    }
    
    public void setIsBusinessOwner(Boolean isBusinessOwner) {
        this.isBusinessOwner = isBusinessOwner;
    }
    
    public BigDecimal getDesiredLoanAmount() {
        return desiredLoanAmount;
    }
    
    public void setDesiredLoanAmount(BigDecimal desiredLoanAmount) {
        this.desiredLoanAmount = desiredLoanAmount;
    }
    
    public Integer getDesiredLoanTermMonths() {
        return desiredLoanTermMonths;
    }
    
    public void setDesiredLoanTermMonths(Integer desiredLoanTermMonths) {
        this.desiredLoanTermMonths = desiredLoanTermMonths;
    }
    
    public LoanPurpose getLoanPurpose() {
        return loanPurpose;
    }
    
    public void setLoanPurpose(LoanPurpose loanPurpose) {
        this.loanPurpose = loanPurpose;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    // Enums
    public enum JobType {
        직장인, 전문직, 개인사업자, 공무원, 군인, 학생, 기타
    }
    
    public enum LoanPurpose {
        의료비, 전세자금, 주택구입, 사업자금, 생활비, 학자금, 기타
    }
}
