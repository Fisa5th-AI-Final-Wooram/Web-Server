package com.example.demo.service;

import com.example.demo.entity.LoanUser;
import com.example.demo.entity.User;
import com.example.demo.repository.LoanUserRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private LoanUserRepository loanUserRepository;

    @InjectMocks
    private LoginService loginService;

    private User testUser;
    private LoanUser testLoanUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUserId(1L);
        testUser.setUsername("testuser");
        testUser.setName("테스트 사용자");

        testLoanUser = new LoanUser();
        testLoanUser.setUserId(1L);
        testLoanUser.setLoginId("testuser");
        testLoanUser.setName("대출 사용자");
    }

    @Test
    void testLoginByUsername_WithLoanUser_ShouldReturnLoginResult() {
        // Given
        when(loanUserRepository.findByLoginId("testuser")).thenReturn(Optional.of(testLoanUser));
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        // When
        LoginService.LoginResult result = loginService.loginByUsername("testuser");

        // Then
        assertNotNull(result);
        assertEquals(testUser, result.getUser());
        assertEquals("대출 사용자", result.getName());
        verify(loanUserRepository, times(1)).findByLoginId("testuser");
        verify(userRepository, times(1)).findById(1L);
    }

    @Test
    void testLoginByUsername_WithLoanUserButNoName_ShouldUseUserName() {
        // Given
        testLoanUser.setName(null);
        when(loanUserRepository.findByLoginId("testuser")).thenReturn(Optional.of(testLoanUser));
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        // When
        LoginService.LoginResult result = loginService.loginByUsername("testuser");

        // Then
        assertNotNull(result);
        assertEquals("테스트 사용자", result.getName());
    }

    @Test
    void testLoginByUsername_WithUserOnly_ShouldReturnLoginResult() {
        // Given
        when(loanUserRepository.findByLoginId("testuser")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When
        LoginService.LoginResult result = loginService.loginByUsername("testuser");

        // Then
        assertNotNull(result);
        assertEquals(testUser, result.getUser());
        assertEquals("테스트 사용자", result.getName());
        verify(loanUserRepository, times(1)).findByLoginId("testuser");
        verify(userRepository, times(1)).findByUsername("testuser");
    }

    @Test
    void testLoginByUsername_WithNullUsername_ShouldReturnNull() {
        // When
        LoginService.LoginResult result = loginService.loginByUsername(null);

        // Then
        assertNull(result);
        verify(loanUserRepository, never()).findByLoginId(any());
        verify(userRepository, never()).findByUsername(any());
    }

    @Test
    void testLoginByUsername_WithEmptyUsername_ShouldReturnNull() {
        // When
        LoginService.LoginResult result = loginService.loginByUsername("   ");

        // Then
        assertNull(result);
        verify(loanUserRepository, never()).findByLoginId(any());
        verify(userRepository, never()).findByUsername(any());
    }

    @Test
    void testLoginByUsername_WithWhitespace_ShouldTrim() {
        // Given
        when(loanUserRepository.findByLoginId("testuser")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When
        LoginService.LoginResult result = loginService.loginByUsername("  testuser  ");

        // Then
        assertNotNull(result);
        verify(loanUserRepository, times(1)).findByLoginId("testuser");
    }

    @Test
    void testLoginByUsername_UserNotFound_ShouldReturnNull() {
        // Given
        when(loanUserRepository.findByLoginId("nonexistent")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        // When
        LoginService.LoginResult result = loginService.loginByUsername("nonexistent");

        // Then
        assertNull(result);
    }
}
