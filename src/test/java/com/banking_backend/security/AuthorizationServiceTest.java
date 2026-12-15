package com.banking_backend.security;

import com.banking_backend.entity.Account;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.User;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.repository.CustomerRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private AuthorizationService authorizationService;

    private User authenticatedUser;
    private Customer authenticatedCustomer;

    @BeforeEach
    void setUp() {
        authenticatedUser = User.builder()
                .id(10L)
                .username("customer01")
                .role(Role.CUSTOMER)
                .enabled(true)
                .build();

        authenticatedCustomer = Customer.builder()
                .id(20L)
                .user(authenticatedUser)
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRetrieveAuthenticatedUserFromCustomUserDetails() {
        authenticate(authenticatedUser);

        assertThat(authorizationService.getAuthenticatedUser())
                .isSameAs(authenticatedUser);
    }

    @Test
    void shouldRetrieveAuthenticatedRole() {
        authenticate(authenticatedUser);

        assertThat(authorizationService.getAuthenticatedRole())
                .isEqualTo(Role.CUSTOMER);
    }

    @Test
    void shouldRetrieveAuthenticatedCustomerByUsername() {
        authenticate(authenticatedUser);
        when(customerRepository.findByUser_Username("customer01"))
                .thenReturn(Optional.of(authenticatedCustomer));

        assertThat(authorizationService.getAuthenticatedCustomer())
                .isSameAs(authenticatedCustomer);

        verify(customerRepository).findByUser_Username("customer01");
    }

    @Test
    void shouldRejectMissingAuthenticatedCustomer() {
        authenticate(authenticatedUser);
        when(customerRepository.findByUser_Username("customer01"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(authorizationService::getAuthenticatedCustomer)
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer record not found for authenticated user");
    }

    @Test
    void shouldRejectNullSecurityContextAuthentication() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(authorizationService::getAuthenticatedUser)
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class)
                .hasMessage("Authentication is required");
    }

    @Test
    void shouldRejectUnauthenticatedAuthenticationToken() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken("customer01", null);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThatThrownBy(authorizationService::getAuthenticatedUser)
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class)
                .hasMessage("Authentication is required");
    }

    @Test
    void shouldRejectUnsupportedPrincipal() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "customer01",
                        null,
                        AuthorityUtils.createAuthorityList("ROLE_CUSTOMER"));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThatThrownBy(authorizationService::getAuthenticatedUser)
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class)
                .hasMessage("Authenticated principal is not supported");
    }

    @Test
    void shouldRejectAnonymousUser() {
        AnonymousAuthenticationToken anonymousAuthentication =
                new AnonymousAuthenticationToken(
                        "test-key",
                        "anonymousUser",
                        AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));
        SecurityContextHolder.getContext()
                .setAuthentication(anonymousAuthentication);

        assertThatThrownBy(authorizationService::getAuthenticatedUser)
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void shouldRejectDisabledUser() {
        authenticate(User.builder()
                .id(10L)
                .username("customer01")
                .role(Role.CUSTOMER)
                .enabled(false)
                .build());

        assertThatThrownBy(authorizationService::getAuthenticatedUser)
                .isInstanceOf(DisabledException.class)
                .hasMessage("Authenticated user is disabled");

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRecognizeCustomerOwnership() {
        authenticate(authenticatedUser);
        when(customerRepository.findByUser_Username("customer01"))
                .thenReturn(Optional.of(authenticatedCustomer));

        assertThat(authorizationService.owns(authenticatedCustomer)).isTrue();
        assertThat(authorizationService.owns(
                Customer.builder().id(21L).build())).isFalse();
        assertThat(authorizationService.owns((Customer) null)).isFalse();
    }

    @Test
    void shouldRejectCustomerWithNullIdWithoutDatabaseLookup() {
        authenticate(authenticatedUser);

        assertThat(authorizationService.owns(Customer.builder().build())).isFalse();

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRejectAuthenticatedCustomerWithNullId() {
        authenticate(authenticatedUser);
        when(customerRepository.findByUser_Username("customer01"))
                .thenReturn(Optional.of(Customer.builder()
                        .user(authenticatedUser)
                        .build()));

        assertThat(authorizationService.owns(
                Customer.builder().id(20L).build())).isFalse();
    }

    @Test
    void shouldRecognizeAccountOwnership() {
        authenticate(authenticatedUser);
        when(customerRepository.findByUser_Username("customer01"))
                .thenReturn(Optional.of(authenticatedCustomer));

        assertThat(authorizationService.owns(
                Account.builder().customer(authenticatedCustomer).build())).isTrue();
        assertThat(authorizationService.owns(
                Account.builder()
                        .customer(Customer.builder().id(21L).build())
                        .build())).isFalse();
        assertThat(authorizationService.owns((Account) null)).isFalse();
        assertThat(authorizationService.owns(
                Account.builder().customer(null).build())).isFalse();
    }

    @Test
    void shouldRejectAccountWithCustomerIdNullWithoutDatabaseLookup() {
        authenticate(authenticatedUser);

        assertThat(authorizationService.owns(
                Account.builder()
                        .customer(Customer.builder().build())
                        .build())).isFalse();

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldReuseAuthenticatedCustomerWithinRequest() {
        authenticate(authenticatedUser);
        when(customerRepository.findByUser_Username("customer01"))
                .thenReturn(Optional.of(authenticatedCustomer));

        assertThat(authorizationService.owns(authenticatedCustomer)).isTrue();
        assertThat(authorizationService.owns(authenticatedCustomer)).isTrue();

        verify(customerRepository).findByUser_Username("customer01");
    }

    private void authenticate(User user) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
