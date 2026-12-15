package com.banking_backend.service.impl;

import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.AccountType;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.Transaction;
import com.banking_backend.entity.TransactionType;
import com.banking_backend.entity.User;
import com.banking_backend.repository.AccountRepository;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.repository.TransactionRepository;
import com.banking_backend.repository.UserRepository;
import com.banking_backend.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TransactionServiceSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private User customerOneUser;
    private Customer customerOne;
    private Customer customerTwo;
    private Account customerOneAccount;
    private Account customerTwoAccount;

    @BeforeEach
    void setUp() {
        customerOneUser = createUser("transaction-customer-one", Role.CUSTOMER);
        User customerTwoUser = createUser("transaction-customer-two", Role.CUSTOMER);
        customerOne = createCustomer(customerOneUser, "Transaction", "One");
        customerTwo = createCustomer(customerTwoUser, "Transaction", "Two");
        customerOneAccount = createAccount(
                customerOne, "TXN-ACC-CUSTOMER-ONE", BigDecimal.valueOf(500));
        customerTwoAccount = createAccount(
                customerTwo, "TXN-ACC-CUSTOMER-TWO", BigDecimal.valueOf(100));
    }

    @Test
    void customerCanDepositIntoOwnAccount() throws Exception {
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(depositJson(
                                customerOneAccount.getAccountNumber(),
                                "200",
                                "own deposit")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receiverAccountNumber")
                        .value(customerOneAccount.getAccountNumber()));

        assertThat(currentBalance(customerOneAccount)).isEqualByComparingTo("700");
        assertThat(transactionRepository.count()).isEqualTo(countBefore + 1);
    }

    @Test
    void customerCannotDepositIntoAnotherCustomersAccount() throws Exception {
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(depositJson(
                                customerTwoAccount.getAccountNumber(),
                                "200",
                                "cross deposit")))
                .andExpect(status().isForbidden());

        assertThat(currentBalance(customerTwoAccount)).isEqualByComparingTo("100");
        assertThat(transactionRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void customerCanWithdrawFromOwnAccount() throws Exception {
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/withdraw")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withdrawalJson(
                                customerOneAccount.getAccountNumber(),
                                "200",
                                "own withdrawal")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.senderAccountNumber")
                        .value(customerOneAccount.getAccountNumber()));

        assertThat(currentBalance(customerOneAccount)).isEqualByComparingTo("300");
        assertThat(transactionRepository.count()).isEqualTo(countBefore + 1);
    }

    @Test
    void customerCannotWithdrawFromAnotherCustomersAccount() throws Exception {
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/withdraw")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withdrawalJson(
                                customerTwoAccount.getAccountNumber(),
                                "50",
                                "cross withdrawal")))
                .andExpect(status().isForbidden());

        assertThat(currentBalance(customerTwoAccount)).isEqualByComparingTo("100");
        assertThat(transactionRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void customerCanTransferFromOwnAccountToAnotherCustomersAccount()
            throws Exception {
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(
                                customerOneAccount.getAccountNumber(),
                                customerTwoAccount.getAccountNumber(),
                                "150",
                                "own transfer")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.senderAccountNumber")
                        .value(customerOneAccount.getAccountNumber()))
                .andExpect(jsonPath("$.data.receiverAccountNumber")
                        .value(customerTwoAccount.getAccountNumber()));

        assertThat(currentBalance(customerOneAccount)).isEqualByComparingTo("350");
        assertThat(currentBalance(customerTwoAccount)).isEqualByComparingTo("250");
        assertThat(transactionRepository.count()).isEqualTo(countBefore + 1);
    }

    @Test
    void customerCannotTransferUsingAnotherCustomersSourceAccount()
            throws Exception {
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(
                                customerTwoAccount.getAccountNumber(),
                                customerOneAccount.getAccountNumber(),
                                "50",
                                "cross transfer")))
                .andExpect(status().isForbidden());

        assertThat(currentBalance(customerOneAccount)).isEqualByComparingTo("500");
        assertThat(currentBalance(customerTwoAccount)).isEqualByComparingTo("100");
        assertThat(transactionRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void customerCanAccessOwnTransactionHistory() throws Exception {
        transactionRepository.save(createTransaction(
                customerOneAccount,
                customerTwoAccount,
                "OWN-HISTORY"));

        mockMvc.perform(get("/api/v1/transactions/account/"
                        + customerOneAccount.getAccountNumber())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].senderAccountNumber")
                        .value(customerOneAccount.getAccountNumber()))
                .andExpect(jsonPath("$.data[0].receiverAccountNumber")
                        .value(customerTwoAccount.getAccountNumber()));
    }

    @Test
    void customerCannotAccessAnotherCustomersTransactionHistory()
            throws Exception {
        transactionRepository.save(createTransaction(
                customerTwoAccount,
                customerOneAccount,
                "OTHER-HISTORY"));

        mockMvc.perform(get("/api/v1/transactions/account/"
                        + customerTwoAccount.getAccountNumber())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN", "STAFF"})
    void adminAndStaffRetainOperationalCapabilities(Role role) throws Exception {
        User operator = createUser("transaction-operator-" + role.name(), role);
        transactionRepository.save(createTransaction(
                customerOneAccount,
                customerTwoAccount,
                "OPERATOR-HISTORY-" + role.name()));
        long countBefore = transactionRepository.count();

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .with(authentication(authenticationFor(operator)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(depositJson(
                                customerOneAccount.getAccountNumber(),
                                "100",
                                "operator deposit")))
                .andExpect(status().isCreated());

        assertThat(currentBalance(customerOneAccount)).isEqualByComparingTo("600");
        assertThat(transactionRepository.count()).isEqualTo(countBefore + 1);

        var repositoryHistory = transactionRepository.findByAccountNumber(
                customerOneAccount.getAccountNumber());
        assertThat(repositoryHistory).hasSize(2);

        mockMvc.perform(get("/api/v1/transactions/account/"
                        + customerOneAccount.getAccountNumber())
                        .with(authentication(authenticationFor(operator))))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void anonymousUserIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(depositJson(
                                customerOneAccount.getAccountNumber(),
                                "100",
                                "anonymous deposit")))
                .andExpect(result -> assertThat(
                        result.getResponse().getStatus()).isIn(401, 403));

        assertThat(currentBalance(customerOneAccount)).isEqualByComparingTo("500");
        assertThat(transactionRepository.count()).isZero();
    }

    private User createUser(String username, Role role) {
        return userRepository.save(User.builder()
                .username(username)
                .email(username + "@example.com")
                .password("password")
                .role(role)
                .enabled(true)
                .build());
    }

    private Customer createCustomer(User user, String firstName, String lastName) {
        return customerRepository.save(Customer.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(user.getEmail())
                .phoneNumber("012345678")
                .address("Test address")
                .user(user)
                .build());
    }

    private Account createAccount(
            Customer customer,
            String accountNumber,
            BigDecimal balance) {
        return accountRepository.save(Account.builder()
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .balance(balance)
                .status(AccountStatus.ACTIVE)
                .customer(customer)
                .build());
    }

    private Transaction createTransaction(
            Account sender,
            Account receiver,
            String reference) {
        return Transaction.builder()
                .transactionReference(reference)
                .type(TransactionType.TRANSFER)
                .amount(BigDecimal.TEN)
                .description("history")
                .senderAccount(sender)
                .receiverAccount(receiver)
                .build();
    }

    private Authentication authenticationFor(User user) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        return new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities());
    }

    private BigDecimal currentBalance(Account account) {
        return accountRepository.findById(account.getId())
                .orElseThrow()
                .getBalance();
    }

    private String depositJson(
            String accountNumber,
            String amount,
            String description) {
        return """
                {
                    "accountNumber": "%s",
                    "amount": %s,
                    "description": "%s"
                }
                """.formatted(accountNumber, amount, description);
    }

    private String withdrawalJson(
            String accountNumber,
            String amount,
            String description) {
        return depositJson(accountNumber, amount, description);
    }

    private String transferJson(
            String senderAccountNumber,
            String receiverAccountNumber,
            String amount,
            String description) {
        return """
                {
                    "senderAccountNumber": "%s",
                    "receiverAccountNumber": "%s",
                    "amount": %s,
                    "description": "%s"
                }
                """.formatted(
                        senderAccountNumber,
                        receiverAccountNumber,
                        amount,
                        description);
    }

}
