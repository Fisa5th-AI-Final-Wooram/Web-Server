package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.service.LoginService;
import com.example.demo.service.ReportGenerationService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class LoginControllerTest {

    @Mock
    private LoginService loginService;

    @Mock
    private ReportGenerationService reportGenerationService;

    @Mock
    private HttpSession session;

    @InjectMocks
    private LoginController loginController;

    private MockMvc mockMvc;
    private User testUser;
    private LoginService.LoginResult loginResult;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(loginController).build();
        
        testUser = new User();
        testUser.setUserId(1L);
        testUser.setUsername("testuser");
        testUser.setName("테스트 사용자");

        loginResult = new LoginService.LoginResult(testUser, "테스트 사용자");
    }

    @Test
    void testLoginPage_ShouldReturnLoginView() {
        // MockMvc standaloneSetup은 뷰 리졸버가 없어서 뷰 이름 확인 시 오류 발생
        // 직접 컨트롤러 메서드를 호출하여 뷰 이름 확인
        String result = loginController.loginPage();
        assertEquals("login", result, "loginPage()는 'login' 뷰 이름을 반환해야 합니다");
    }

    @Test
    void testLogin_WithValidCredentials_ShouldRedirectToHome() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        
        when(loginService.loginByUsername("testuser")).thenReturn(loginResult);
        when(reportGenerationService.generateReportAsync(anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));

        // When
        String result = loginController.login(
            "testuser",
            "password",
            session,
            redirectAttributes
        );

        // Then
        assertEquals("redirect:/", result);
        verify(session, times(1)).setAttribute("userId", 1L);
        verify(session, times(1)).setAttribute("username", "testuser");
        verify(session, times(1)).setAttribute("userName", "테스트 사용자");
        verify(reportGenerationService, times(1)).generateReportAsync("1");
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("success"));
    }

    @Test
    void testLogin_WithInvalidUsername_ShouldRedirectToLogin() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        
        when(loginService.loginByUsername("invaliduser")).thenReturn(null);

        // When
        String result = loginController.login(
            "invaliduser",
            "password",
            session,
            redirectAttributes
        );

        // Then
        assertEquals("redirect:/login", result);
        verify(session, never()).setAttribute(anyString(), any());
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("error"));
    }

    @Test
    void testLogin_WithNullLoginResult_ShouldRedirectToLogin() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        
        when(loginService.loginByUsername("testuser")).thenReturn(null);

        // When
        String result = loginController.login(
            "testuser",
            "password",
            session,
            redirectAttributes
        );

        // Then
        assertEquals("redirect:/login", result);
        verify(session, never()).setAttribute(anyString(), any());
    }

    @Test
    void testLogin_WithException_ShouldRedirectToLogin() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        
        when(loginService.loginByUsername("testuser")).thenThrow(new RuntimeException("DB 오류"));

        // When
        String result = loginController.login(
            "testuser",
            "password",
            session,
            redirectAttributes
        );

        // Then
        assertEquals("redirect:/login", result);
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("error"));
    }

    @Test
    void testLogin_WithReportGenerationFailure_ShouldStillSucceed() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        
        when(loginService.loginByUsername("testuser")).thenReturn(loginResult);
        doThrow(new RuntimeException("리포트 생성 실패")).when(reportGenerationService).generateReportAsync(anyString());

        // When
        String result = loginController.login(
            "testuser",
            "password",
            session,
            redirectAttributes
        );

        // Then
        assertEquals("redirect:/", result);
        verify(session, times(1)).setAttribute("userId", 1L);
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("success"));
    }

    @Test
    void testLogout_ShouldInvalidateSession() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        doNothing().when(session).invalidate();

        // When
        String result = loginController.logout(session, redirectAttributes);

        // Then
        assertEquals("redirect:/login", result);
        verify(session, times(1)).invalidate();
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("success"));
    }

    @Test
    void testLogin_WithEmptyName_ShouldUseDefaultMessage() {
        // Given
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();
        LoginService.LoginResult resultWithEmptyName = new LoginService.LoginResult(testUser, "");
        
        when(loginService.loginByUsername("testuser")).thenReturn(resultWithEmptyName);
        when(reportGenerationService.generateReportAsync(anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));

        // When
        String result = loginController.login(
            "testuser",
            "password",
            session,
            redirectAttributes
        );

        // Then
        assertEquals("redirect:/", result);
        Object successMessage = redirectAttributes.getFlashAttributes().get("success");
        assertEquals("환영합니다.", successMessage);
    }
}
