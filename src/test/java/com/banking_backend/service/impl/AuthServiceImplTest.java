package com.banking_backend.service.impl;

import com.banking_backend.dto.request.RegisterRequest;
import com.banking_backend.entity.User;
import com.banking_backend.exception.DuplicateResourceException;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.repository.UserRepository;
import com.banking_backend.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest validRequest() {
        return new RegisterRequest(
                "socheata", "socheata@example.com", "password123",
                "Socheata", "Ly", "012345678", "Phnom Penh");
    }

    @Test
    @DisplayName("Should reject registration when username already exists")
    void shouldRejectDuplicateUsername() {
        when(userRepository.existsByUsername("socheata")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(validRequest()));

        verify(userRepository, never()).save(any());
        verify(customerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reject registration when email already exists")
    void shouldRejectDuplicateEmail() {
        when(userRepository.existsByUsername("socheata")).thenReturn(false);
        when(userRepository.existsByEmail("socheata@example.com")).thenReturn(true);
        // assertThrows()  checks a state/result.
        assertThrows(DuplicateResourceException.class, () -> authService.register(validRequest()));

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should register successfully and issue a JWT token")
    void shouldRegisterSuccessfully() {
        when(userRepository.existsByUsername("socheata")).thenReturn(false);
        when(userRepository.existsByEmail("socheata@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");
        //anyString() Whatever String password is passed to encode(), return "hashed-password".
        when(jwtService.generateToken(anyString(), anyString())).thenReturn("fake-jwt-token");

        authService.register(validRequest());

        // don't save plain text
        verify(passwordEncoder).encode("password123");

        ArgumentCaptorHelper.assertUserSavedWithHashedPassword(userRepository);
        verify(customerRepository).save(any());
    }


    private static class ArgumentCaptorHelper {
        static void assertUserSavedWithHashedPassword(UserRepository userRepository) {
            verify(userRepository).save(argThat((User user) ->
                    "hashed-password".equals(user.getPassword())
                            && user.isEnabled()
            ));
        }
    }
}

