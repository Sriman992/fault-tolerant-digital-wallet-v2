
package com.wallet.auth.config;

import com.wallet.auth.controller.AuthController;
import com.wallet.auth.entity.User;
import com.wallet.auth.service.AuthService;
import com.wallet.auth.service.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtService jwtService;

    private User createUser() {
        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    @Test
    void rejectUnauthenticatedAccessToProtectedEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/auth/me"))
        .andExpect(status().isForbidden());

        verifyNoInteractions(authService);
    }

    @Test
    void rejectRequestWithInvalidJwtToken()
            throws Exception {

        when(jwtService.isTokenValid("invalid-token"))
                .thenReturn(false);

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer invalid-token"))
        .andExpect(status().isForbidden());

        verify(jwtService).isTokenValid("invalid-token");
        verifyNoInteractions(authService);
    }

    @Test
    void allowAccessWithValidJwtToken()
            throws Exception {

        when(jwtService.isTokenValid("valid-token"))
                .thenReturn(true);

        when(jwtService.extractUsername("valid-token"))
                .thenReturn("drac");

        when(authService.getUserByUsername("drac"))
                .thenReturn(createUser());

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("drac"))
                .andExpect(jsonPath("$.email").value("drac@gmail.com"));

        verify(jwtService).isTokenValid("valid-token");
        verify(jwtService).extractUsername("valid-token");
        verify(authService).getUserByUsername("drac");
    }

    @Test
    void allowPublicLoginEndpointWithoutJwtToken()
            throws Exception {

        when(authService.login("drac", "password123"))
                .thenReturn("generated-jwt-token");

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
                .andExpect(content().string("generated-jwt-token"));

        verify(authService).login("drac", "password123");
    }
}
