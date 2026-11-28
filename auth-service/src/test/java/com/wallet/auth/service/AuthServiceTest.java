
package com.wallet.auth.service;

import com.wallet.auth.entity.User;
import com.wallet.auth.exception.InvalidCredentialsException;
import com.wallet.auth.exception.UserAlreadyExistsException;
import com.wallet.auth.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;


    // TEST 1: Successfully register user
    @Test
    void registerUserSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        when(userRepository.existsByUsername("drac"))
                .thenReturn(false);

        when(userRepository.existsByEmail("drac@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        User response = authService.register(
                "drac",
                "drac@gmail.com",
                "password123"
        );

        assertEquals("drac", response.getUsername());
        assertEquals("drac@gmail.com", response.getEmail());
        assertEquals("USER", response.getRole());

        assertEquals(
                "encodedPassword",
                response.getPassword()
        );

        verify(userRepository).save(any(User.class));
    }


    // TEST 2: Reject duplicate username
    @Test
    void registerWithExistingUsername() {

        when(userRepository.existsByUsername("drac"))
                .thenReturn(true);

        assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.register(
                        "drac",
                        "new@gmail.com",
                        "password123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }


    // TEST 3: Reject duplicate email
    @Test
    void registerWithExistingEmail() {

        when(userRepository.existsByUsername("newuser"))
                .thenReturn(false);

        when(userRepository.existsByEmail("drac@gmail.com"))
                .thenReturn(true);

        assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.register(
                        "newuser",
                        "drac@gmail.com",
                        "password123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }


    // TEST 4: Successfully login
    @Test
    void loginSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        when(userRepository.findByUsername("drac"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "password123",
                "encodedPassword"
        )).thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        String token = authService.login(
                "drac",
                "password123"
        );

        assertEquals("mock-jwt-token", token);

        verify(jwtService).generateToken(user);
    }


    // TEST 5: Reject invalid username
    @Test
    void loginWithInvalidUsername() {

        when(userRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        "unknown",
                        "password123"
                )
        );

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());

        verifyNoInteractions(jwtService);
    }


    // TEST 6: Reject incorrect password
    @Test
    void loginWithIncorrectPassword() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        when(userRepository.findByUsername("drac"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "wrongPassword",
                "encodedPassword"
        )).thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        "drac",
                        "wrongPassword"
                )
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }


    // TEST 7: Successfully retrieve user
    @Test
    void getUserByUsernameSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        when(userRepository.findByUsername("drac"))
                .thenReturn(Optional.of(user));

        User response =
                authService.getUserByUsername("drac");

        assertEquals("drac", response.getUsername());
        assertEquals("drac@gmail.com", response.getEmail());
    }


    // TEST 8: Reject retrieval of non-existing user
    @Test
    void getUserByUsernameNotFound() {

        when(userRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.getUserByUsername("unknown")
        );
    }

}
