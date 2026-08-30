package com.banking_backend.service;

import com.banking_backend.dto.request.CustomerRequest;
import com.banking_backend.dto.response.CustomerResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


public interface CustomerService {
    CustomerResponse create(CustomerRequest request);
    CustomerResponse getById (Long id);
    Page<CustomerResponse>getAll(Pageable pageable);
    CustomerResponse update(Long id , CustomerRequest request);
    void  delete(Long id);

}
