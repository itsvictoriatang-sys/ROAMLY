package com.roamly.backend.service;

import com.roamly.backend.entity.User;
import com.roamly.backend.repository.UserRepository;
import com.roamly.backend.exception.EmailAlreadyExistsException;
import com.roamly.backend.exception.InvalidCredentialsException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User testUser;

    private static final String EMAIL = "alice@example.com";
    private static final String PASSWORD = "Alice123!";
    private static final String PASSWORD_HASH = "encoded-password";

    @BeforeEach
    void setUp() {

        testUser = User.builder()
                .id(1L)
                .email(EMAIL)
                .passwordHash(PASSWORD_HASH)
                .displayName("Alice")
                .build();
    }

    // =========================
    // REGISTRATION
    // =========================

    @Test
    void createUserSuccessfully() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        User result = userService.createUser(
                EMAIL,
                PASSWORD,
                "Alice"
        );

        assertNotNull(result);
        assertEquals(EMAIL, result.getEmail());
        assertEquals("Alice", result.getDisplayName());
        assertEquals(PASSWORD_HASH, result.getPasswordHash());
        assertNotEquals(PASSWORD, result.getPasswordHash());

        verify(passwordEncoder).encode(PASSWORD);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void rejectDuplicateEmail() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> userService.createUser(
                        EMAIL,
                        PASSWORD,
                        "Alice"
                )
        );

        verify(userRepository, never())
                .save(any(User.class));

        verifyNoInteractions(passwordEncoder);
    }

    // =========================
    // AUTHENTICATION
    // =========================

    @Test
    void authenticateSuccessfully() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(testUser));

        when(passwordEncoder.matches(
                PASSWORD,
                PASSWORD_HASH))
                .thenReturn(true);

        User result = userService.authenticate(
                EMAIL,
                PASSWORD
        );

        assertNotNull(result);
        assertEquals(EMAIL, result.getEmail());
        assertEquals(1L, result.getId());

        verify(passwordEncoder)
                .matches(PASSWORD, PASSWORD_HASH);
    }

    @Test
    void rejectIncorrectPassword() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(testUser));

        when(passwordEncoder.matches(
                "wrong-password",
                PASSWORD_HASH))
                .thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate(
                        EMAIL,
                        "wrong-password"
                )
        );
    }

    @Test
    void rejectUnknownEmail() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.authenticate(
                        EMAIL,
                        PASSWORD
                )
        );

        verifyNoInteractions(passwordEncoder);
    }

    // =========================
    // USER LOOKUP
    // =========================

    @Test
    void getUserByEmailSuccessfully() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(testUser));

        User result = userService.getUserByEmail(EMAIL);

        assertNotNull(result);
        assertEquals(EMAIL, result.getEmail());
        assertEquals("Alice", result.getDisplayName());

        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void rejectUserNotFound() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.getUserByEmail(EMAIL)
        );
    }
}