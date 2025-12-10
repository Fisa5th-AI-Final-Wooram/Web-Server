package com.example.demo.repository;

import com.example.demo.entity.LoanUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LoanUserRepository extends JpaRepository<LoanUser, Long> {
    Optional<LoanUser> findByLoginId(String loginId);
    boolean existsByLoginId(String loginId);
    Optional<LoanUser> findByUserId(Long userId);
}
