package com.banking_backend.service.impl;

import com.banking_backend.dto.request.CustomerRequest;
import com.banking_backend.dto.response.CustomerResponse;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.exception.DuplicateResourceException;
import com.banking_backend.exception.ResourceNotFoundException;
import com.banking_backend.exception.UnauthorizedException;
import com.banking_backend.mapper.CustomerMapper;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.security.AuthorizationService;
import com.banking_backend.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        requireOperationalRole();

        if (customerRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }

        Customer customer = Customer.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .phoneNumber(request.phoneNumber())
                .address(request.address())
                .build();

        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Override
    public CustomerResponse getById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));

        requireCustomerAccess(customer);

        return customerMapper.toResponse(customer);
    }

    @Override
    public Page<CustomerResponse> getAll(Pageable pageable) {
        requireOperationalRole();

        return customerRepository.findAll(pageable).map(customerMapper::toResponse);
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));

        requireCustomerAccess(customer);

        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setPhoneNumber(request.phoneNumber());
        customer.setAddress(request.address());
        // ចំណាំ: email ចេតនាមិនអនុញ្ញាតឲ្យប្តូរនៅទីនេះ ព្រោះវាភ្ជាប់នឹង User.email ផងដែរ —
        // ការប្តូរ email គួរឆ្លងកាត់ flow ដាច់ដោយឡែក (ផ្ទៀងផ្ទាត់តាម email ថ្មី)

        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (authorizationService.getAuthenticatedRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only ADMIN can delete customers");
        }

        if (!customerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Customer not found with id: " + id);
        }
        customerRepository.deleteById(id);
    }

    private void requireOperationalRole() {
        Role role = authorizationService.getAuthenticatedRole();
        if (role != Role.ADMIN && role != Role.STAFF) {
            throw new UnauthorizedException(
                    "Only ADMIN or STAFF can perform this operation");
        }
    }

    private void requireCustomerAccess(Customer customer) {
        Role role = authorizationService.getAuthenticatedRole();
        if (role == Role.ADMIN || role == Role.STAFF) {
            return;
        }

        if (role == Role.CUSTOMER && authorizationService.owns(customer)) {
            return;
        }

        throw new UnauthorizedException("You do not have access to this customer");
    }
}
