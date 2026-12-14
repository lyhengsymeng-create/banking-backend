
package com.banking_backend.service.impl;

import com.banking_backend.dto.request.CreateStaffRequest;
import com.banking_backend.dto.request.LoginRequest;
import com.banking_backend.dto.request.RegisterRequest;
import com.banking_backend.dto.response.AuthResponse;
import com.banking_backend.dto.response.StaffResponse;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.User;
import com.banking_backend.exception.DuplicateResourceException;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.repository.UserRepository;
import com.banking_backend.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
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
                "socheata",
                "socheata@example.com",
                "password123",
                "Socheata",
                "Ly",
                "012345678",
                "Phnom Penh"
        );
    }

    private CreateStaffRequest validStaffRequest() {
        return new CreateStaffRequest(
                "staff01",
                "staff01@example.com",
                "staffpassword123"
        );
    }

    @Test
    @DisplayName("Should reject registration when username already exists")
    void shouldRejectDuplicateUsername() {

        when(userRepository.existsByUsername("socheata"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> authService.register(validRequest())
        );

        verify(userRepository, never()).save(any());
        verify(customerRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("Should reject registration when email already exists")
    void shouldRejectDuplicateEmail() {

        when(userRepository.existsByUsername("socheata"))
                .thenReturn(false);

        when(userRepository.existsByEmail("socheata@example.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> authService.register(validRequest())
        );

        verify(userRepository, never()).save(any());
        verify(customerRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("Public registration should always create CUSTOMER")
    void shouldRegisterSuccessfullyAsCustomerOnly() {

        when(userRepository.existsByUsername("socheata"))
                .thenReturn(false);

        when(userRepository.existsByEmail("socheata@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("hashed-password");

        when(jwtService.generateToken("socheata", "CUSTOMER"))
                .thenReturn("fake-jwt-token");

        AuthResponse response = authService.register(validRequest());

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        ArgumentCaptor<Customer> customerCaptor =
                ArgumentCaptor.forClass(Customer.class);

        verify(userRepository).save(userCaptor.capture());
        verify(customerRepository).save(customerCaptor.capture());

        User savedUser = userCaptor.getValue();
        Customer savedCustomer = customerCaptor.getValue();

        assertEquals(Role.CUSTOMER, savedUser.getRole());
        assertEquals("hashed-password", savedUser.getPassword());
        assertNotEquals("password123", savedUser.getPassword());
        assertTrue(savedUser.isEnabled());

        assertEquals("Socheata", savedCustomer.getFirstName());
        assertEquals("Ly", savedCustomer.getLastName());
        assertSame(savedUser, savedCustomer.getUser());

        verify(passwordEncoder).encode("password123");
        verify(jwtService).generateToken("socheata", "CUSTOMER");

        assertEquals("fake-jwt-token", response.token());
        assertEquals("socheata", response.username());
        assertEquals("CUSTOMER", response.role());
    }

    @Test
    @DisplayName("Should login successfully and issue JWT token")
    void shouldLoginSuccessfully() {

        LoginRequest request = new LoginRequest(
                "socheata",
                "password123"
        );

        User user = User.builder()
                .id(1L)
                .username("socheata")
                .email("socheata@example.com")
                .password("hashed-password")
                .role(Role.CUSTOMER)
                .enabled(true)
                .build();

        when(userRepository.findByUsername("socheata"))
                .thenReturn(Optional.of(user));

        when(jwtService.generateToken("socheata", "CUSTOMER"))
                .thenReturn("fake-jwt-token");

        AuthResponse response = authService.login(request);

        verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        );

        verify(jwtService).generateToken("socheata", "CUSTOMER");

        assertEquals("fake-jwt-token", response.token());
        assertEquals("socheata", response.username());
        assertEquals("CUSTOMER", response.role());
    }

    @Test
    @DisplayName("Should reject login when credentials are invalid")
    void shouldRejectLoginWithInvalidCredentials() {

        LoginRequest request = new LoginRequest(
                "socheata",
                "wrong-password"
        );

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        )).thenThrow(
                new BadCredentialsException("Invalid credentials")
        );

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(userRepository, never()).findByUsername(anyString());
        verify(jwtService, never()).generateToken(anyString(), anyString());
    }

    @Test
    @DisplayName("ADMIN staff creation logic should save STAFF with hashed password")
    void shouldCreateStaffSuccessfully() {

        when(userRepository.existsByUsername("staff01"))
                .thenReturn(false);

        when(userRepository.existsByEmail("staff01@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("staffpassword123"))
                .thenReturn("hashed-staff-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(10L);
                    return user;
                });

        StaffResponse response = authService.createStaff(validStaffRequest());

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(Role.STAFF, savedUser.getRole());
        assertEquals("staff01", savedUser.getUsername());
        assertEquals("staff01@example.com", savedUser.getEmail());
        assertEquals("hashed-staff-password", savedUser.getPassword());
        assertNotEquals("staffpassword123", savedUser.getPassword());
        assertTrue(savedUser.isEnabled());

        verify(passwordEncoder).encode("staffpassword123");
        verify(customerRepository, never()).save(any());

        assertEquals(10L, response.id());
        assertEquals("staff01", response.username());
        assertEquals("STAFF", response.role());
        assertTrue(response.enabled());
    }

    @Test
    @DisplayName("Should reject staff creation when username already exists")
    void shouldRejectStaffWithDuplicateUsername() {

        when(userRepository.existsByUsername("staff01"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> authService.createStaff(validStaffRequest())
        );

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("Should reject staff creation when email already exists")
    void shouldRejectStaffWithDuplicateEmail() {

        when(userRepository.existsByUsername("staff01"))
                .thenReturn(false);

        when(userRepository.existsByEmail("staff01@example.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> authService.createStaff(validStaffRequest())
        );

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }
}
