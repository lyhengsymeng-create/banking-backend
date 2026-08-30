package com.banking_backend.mapper;

import com.banking_backend.dto.response.CustomerResponse;
import com.banking_backend.entity.Customer;
import org.springframework.stereotype.Component;
@Component
public class CustomerMapper {

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhoneNumber(),
                customer.getAddress()
        );
    }
}