package com.banking_backend.controller;

import com.banking_backend.dto.request.CustomerRequest;
import com.banking_backend.dto.response.ApiResponse;
import com.banking_backend.dto.response.CustomerResponse;
import com.banking_backend.dto.response.PageResponse;
import com.banking_backend.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/costomers")
@RequiredArgsConstructor
public class CustomerController {
    private  final CustomerService customerService;

    @PostMapping
    public  ResponseEntity<ApiResponse<CustomerResponse>> create(
            @Valid @RequestBody CustomerRequest request){
            CustomerResponse response = customerService.create(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Customer created" ,response));
    }
    @GetMapping("/{id}")
    public  ResponseEntity<ApiResponse<CustomerResponse>>getById(@PathVariable Long id ){
      return  ResponseEntity.ok(ApiResponse.success("OK" ,customerService.getById(id)));
    }
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CustomerResponse>>> getAll(
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        PageResponse<CustomerResponse> page = PageResponse.from(customerService.getAll(pageable));
        return ResponseEntity.ok(ApiResponse.success("OK", page));
    }
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> update(
            @PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Customer updated",
                customerService.update(id, request)));
    }
    // ADMIN Only one can delete Customer
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        customerService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Customer deleted", null));
    }

}
