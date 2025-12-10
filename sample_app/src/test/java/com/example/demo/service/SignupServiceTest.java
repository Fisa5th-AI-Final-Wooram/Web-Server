package com.example.demo.service;

import com.example.demo.entity.LoanUser;
import com.example.demo.entity.User;
import com.example.demo.repository.LoanUserRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SignupServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private LoanUserRepository loanUserRepository;

    @InjectMocks
    private SignupService signupService;

    private User testUser;
    private SignupService.SignupRequest request;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUserId(1L);
        testUser.setEmail("test@example.com");
        testUser.setUsername("testuser");

        request = new SignupService.SignupRequest();
        request.setUsername("newuser");
        request.setPassword("password123");
        request.setPasswordConfirm("password123");
        request.setName("새 사용자");
        request.setEmail("test@example.com");
    }

    @Test
    void testSignup_WithValidRequest_ShouldSaveLoanUser() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(loanUserRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(loanUserRepository.save(any(LoanUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        Long userId = signupService.signup(request);

        // Then
        assertNotNull(userId);
        assertEquals(1L, userId);
        
        ArgumentCaptor<LoanUser> captor = ArgumentCaptor.forClass(LoanUser.class);
        verify(loanUserRepository, times(1)).save(captor.capture());
        
        LoanUser savedLoanUser = captor.getValue();
        assertEquals(1L, savedLoanUser.getUserId());
        assertEquals("newuser", savedLoanUser.getLoginId());
        assertEquals("새 사용자", savedLoanUser.getName());
    }

    @Test
    void testSignup_WithLoanInterest_ShouldSaveLoanDetails() {
        // Given
        request.setLoanInterest(true);
        request.setJob("직장인");
        request.setIsBusinessOwner(false);
        request.setDesiredLoanAmount(1000L); // 만원 단위
        request.setDesiredLoanPeriod(12);
        request.setLoanPurpose("주택구입");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(loanUserRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(loanUserRepository.save(any(LoanUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        Long userId = signupService.signup(request);

        // Then
        assertNotNull(userId);
        
        ArgumentCaptor<LoanUser> captor = ArgumentCaptor.forClass(LoanUser.class);
        verify(loanUserRepository, times(1)).save(captor.capture());
        
        LoanUser savedLoanUser = captor.getValue();
        assertEquals(LoanUser.JobType.직장인, savedLoanUser.getJobType());
        assertFalse(savedLoanUser.getIsBusinessOwner());
        assertEquals(BigDecimal.valueOf(10000000L), savedLoanUser.getDesiredLoanAmount()); // 만원 -> 원 변환
        assertEquals(12, savedLoanUser.getDesiredLoanTermMonths());
        assertEquals(LoanUser.LoanPurpose.주택구입, savedLoanUser.getLoanPurpose());
    }

    @Test
    void testSignup_WithExistingLoanUser_ShouldUpdate() {
        // Given
        LoanUser existingLoanUser = new LoanUser();
        existingLoanUser.setUserId(1L);
        existingLoanUser.setLoginId("olduser");
        existingLoanUser.setName("기존 사용자");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(loanUserRepository.findByUserId(1L)).thenReturn(Optional.of(existingLoanUser));
        when(loanUserRepository.save(any(LoanUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        Long userId = signupService.signup(request);

        // Then
        assertNotNull(userId);
        
        ArgumentCaptor<LoanUser> captor = ArgumentCaptor.forClass(LoanUser.class);
        verify(loanUserRepository, times(1)).save(captor.capture());
        
        LoanUser updatedLoanUser = captor.getValue();
        assertEquals("newuser", updatedLoanUser.getLoginId());
        assertEquals("새 사용자", updatedLoanUser.getName());
    }

    @Test
    void testSignup_WithNullEmail_ShouldThrowException() {
        // Given
        request.setEmail(null);

        // When & Then
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> signupService.signup(request)
        );
        
        assertEquals("이메일을 입력해주세요.", exception.getMessage());
        verify(loanUserRepository, never()).save(any());
    }

    @Test
    void testSignup_WithEmptyEmail_ShouldThrowException() {
        // Given
        request.setEmail("   ");

        // When & Then
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> signupService.signup(request)
        );
        
        assertEquals("이메일을 입력해주세요.", exception.getMessage());
    }

    @Test
    void testSignup_WithNonExistentEmail_ShouldThrowException() {
        // Given
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());
        when(userRepository.findAll()).thenReturn(java.util.Collections.emptyList());
        
        request.setEmail("nonexistent@example.com");

        // When & Then
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> signupService.signup(request)
        );
        
        assertTrue(exception.getMessage().contains("사용자를 찾을 수 없습니다"));
    }

    @Test
    void testSignup_WithInvalidJobType_ShouldSetNull() {
        // Given
        request.setLoanInterest(true);
        request.setJob("INVALID_JOB");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(loanUserRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(loanUserRepository.save(any(LoanUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        signupService.signup(request);

        // Then
        ArgumentCaptor<LoanUser> captor = ArgumentCaptor.forClass(LoanUser.class);
        verify(loanUserRepository, times(1)).save(captor.capture());
        
        LoanUser savedLoanUser = captor.getValue();
        assertNull(savedLoanUser.getJobType());
    }

    @Test
    void testSignup_WithInvalidLoanPurpose_ShouldSetNull() {
        // Given
        request.setLoanInterest(true);
        request.setLoanPurpose("INVALID_PURPOSE");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(loanUserRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(loanUserRepository.save(any(LoanUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        signupService.signup(request);

        // Then
        ArgumentCaptor<LoanUser> captor = ArgumentCaptor.forClass(LoanUser.class);
        verify(loanUserRepository, times(1)).save(captor.capture());
        
        LoanUser savedLoanUser = captor.getValue();
        assertNull(savedLoanUser.getLoanPurpose());
    }

    @Test
    void testSignup_WithoutLoanInterest_ShouldNotSaveLoanDetails() {
        // Given
        request.setLoanInterest(false);

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(loanUserRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(loanUserRepository.save(any(LoanUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        signupService.signup(request);

        // Then
        ArgumentCaptor<LoanUser> captor = ArgumentCaptor.forClass(LoanUser.class);
        verify(loanUserRepository, times(1)).save(captor.capture());
        
        LoanUser savedLoanUser = captor.getValue();
        assertNull(savedLoanUser.getJobType());
        assertFalse(savedLoanUser.getIsBusinessOwner());
        assertNull(savedLoanUser.getDesiredLoanAmount());
    }
}
