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
import com.banking_backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException(
                    "Username already taken: " + request.username());
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                    "Email already registered: " + request.email());
        }

        // Public registration always creates CUSTOMER.
        // Never accept a role from the client.
        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.CUSTOMER)
                .enabled(true)
                .build();

        userRepository.save(user);

        // Create and link the Customer profile.
        Customer customer = Customer.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .phoneNumber(request.phoneNumber())
                .address(request.address())
                .user(user)
                .build();

        customerRepository.save(customer);

        String token = jwtService.generateToken(
                user.getUsername(),
                user.getRole().name());

        return new AuthResponse(
                token,
                user.getUsername(),
                user.getRole().name());
    }

    @Override
    public AuthResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(),
                        request.password()));

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user not found in database"));

        String token = jwtService.generateToken(
                user.getUsername(),
                user.getRole().name());

        return new AuthResponse(
                token,
                user.getUsername(),
                user.getRole().name());
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public StaffResponse createStaff(CreateStaffRequest request) {

        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException(
                    "Username already taken: " + request.username());
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                    "Email already registered: " + request.email());
        }

        // Role is assigned by the backend.
        // The request does not contain a role field.
        User staff = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.STAFF)
                .enabled(true)
                .build();

        User savedStaff = userRepository.save(staff);

        return new StaffResponse(
                savedStaff.getId(),
                savedStaff.getUsername(),
                savedStaff.getEmail(),
                savedStaff.getRole().name(),
                savedStaff.isEnabled());
    }
}
