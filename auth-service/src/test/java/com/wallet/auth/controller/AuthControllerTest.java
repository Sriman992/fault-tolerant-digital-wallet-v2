
package com.wallet.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.auth.config.SecurityConfig;
import com.wallet.auth.dto.AuthResponse;
import com.wallet.auth.entity.User;
import com.wallet.auth.service.AuthService;
import com.wallet.auth.service.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtService jwtService;

    @Test
    void registerSuccessfully() throws Exception {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        ReflectionTestUtils.setField(user, "id", 1L);

        when(authService.register(
                "drac",
                "drac@gmail.com",
                "password123"
        )).thenReturn(user);

        String request = """
                {
                    "username": "drac",
                    "email": "drac@gmail.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("drac"))
                .andExpect(jsonPath("$.email").value("drac@gmail.com"))
                .andExpect(jsonPath("$.role").value("USER"));

        verify(authService).register(
                "drac",
                "drac@gmail.com",
                "password123"
        );
    }

    @Test
    void registerRejectsInvalidInput() throws Exception {

        String request = """
                {
                    "username": "ab",
                    "email": "invalid-email",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void loginSuccessfully() throws Exception {

        when(authService.login(
                "drac",
                "password123"
        )).thenReturn("test-jwt-token");

        String request = """
                {
                    "username": "drac",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(content().string("test-jwt-token"));

        verify(authService).login(
                "drac",
                "password123"
        );
    }

    @Test
    void loginRejectsBlankInput() throws Exception {

        String request = """
                {
                    "username": "",
                    "password": ""
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @WithMockUser(username = "drac")
    void getCurrentUserSuccessfully() throws Exception {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        ReflectionTestUtils.setField(user, "id", 1L);

        when(authService.getUserByUsername("drac"))
                .thenReturn(user);

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("drac"))
                .andExpect(jsonPath("$.email").value("drac@gmail.com"))
                .andExpect(jsonPath("$.role").value("USER"));

        verify(authService).getUserByUsername("drac");
    }
}
