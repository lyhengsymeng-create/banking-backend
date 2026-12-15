package com.banking_backend.security;

import com.banking_backend.entity.Account;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.User;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
@RequiredArgsConstructor
public class AuthorizationService {

    private final CustomerRepository customerRepository;
    private Customer authenticatedCustomer;
    private boolean authenticatedCustomerResolved;

    public User getAuthenticatedUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Authentication is required");
        }

        if (!(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Authenticated principal is not supported");
        }

        if (!userDetails.isEnabled()) {
            throw new DisabledException("Authenticated user is disabled");
        }

        return userDetails.getUser();
    }

    public Role getAuthenticatedRole() {
        return getAuthenticatedUser().getRole();
    }

    public Customer getAuthenticatedCustomer() {
        if (authenticatedCustomerResolved) {
            return authenticatedCustomer;
        }

        User user = getAuthenticatedUser();

        authenticatedCustomer = customerRepository.findByUser_Username(user.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer record not found for authenticated user"));
        authenticatedCustomerResolved = true;

        return authenticatedCustomer;
    }

    public boolean owns(Customer customer) {
        if (customer == null || customer.getId() == null) {
            return false;
        }

        Customer authenticatedCustomer = getAuthenticatedCustomer();
        return authenticatedCustomer.getId() != null
                && authenticatedCustomer.getId().equals(customer.getId());
    }

    public boolean owns(Account account) {
        if (account == null || account.getCustomer() == null) {
            return false;
        }

        return owns(account.getCustomer());
    }
}
