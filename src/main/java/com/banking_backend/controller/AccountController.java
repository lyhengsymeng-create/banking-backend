package com.banking_backend.controller;
import com.banking_backend.dto.request.AccountRequest;
import com.banking_backend.dto.response.AccountResponse;
import com.banking_backend.dto.response.ApiResponse;
import com.banking_backend.dto.response.PageResponse;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;
    @PostMapping
    public  ResponseEntity<ApiResponse<AccountResponse>> open(@Valid @RequestBody AccountRequest request){
        AccountResponse response = accountService.open(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account opened", response));

    }
    @GetMapping("/{id}")
    public  ResponseEntity<ApiResponse<AccountResponse>> getById(@PathVariable Long id){
        return  ResponseEntity.ok(ApiResponse.success("Ok",accountService.getById(id)));

    }
     @GetMapping("/number/{accountNumber}")
    public  ResponseEntity<ApiResponse<AccountResponse>> getByAccountNumber(@PathVariable String accountNumber){
        return  ResponseEntity.ok(ApiResponse.success("Ok",accountService.getByAccountNumber(accountNumber)));

    }
    @GetMapping
    public  ResponseEntity<ApiResponse<PageResponse<AccountResponse>>> getAll(
            @RequestParam(required = false) AccountStatus status,
            @PageableDefault(size = 10 , sort = "createdAt")Pageable pageable){
        PageResponse<AccountResponse> page = PageResponse.from(accountService.getAll(status,pageable));
        return ResponseEntity.ok(ApiResponse.success("Ok" ,page));
    }
    @PatchMapping("/{id}/freeze")
    public  ResponseEntity <ApiResponse<AccountResponse>> freeze(@PathVariable Long id){
        return ResponseEntity.ok(ApiResponse.success("Account frozen" ,accountService.freeze(id)));
    }
    @PatchMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<AccountResponse>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Account activated", accountService.activate(id)));
    }



















































































































































































































































































}
