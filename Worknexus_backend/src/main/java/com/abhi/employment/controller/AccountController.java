package com.abhi.employment.controller;

import com.abhi.employment.dto.AccountDto;
import com.abhi.employment.dto.ApproveAccountRequestDto;
import com.abhi.employment.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Accounts", description = "Account approval endpoints")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @Operation(summary = "List accounts that are not linked to an employee")
    @GetMapping("/unlinked")
    public ResponseEntity<List<AccountDto>> getUnlinkedAccounts() {
        return ResponseEntity.ok(accountService.getUnlinkedAccounts());
    }

    @Operation(summary = "Approve an account and link it to an employee")
    @PutMapping("/{id}/approve")
    public ResponseEntity<String> approveAccount(
            @PathVariable("id") Long accountId,
            @Valid @RequestBody ApproveAccountRequestDto request) {
        accountService.approveAccount(accountId, request);
        return ResponseEntity.ok("Account approved");
    }

    @Operation(summary = "Reject an account waiting for approval")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> rejectAccount(@PathVariable("id") Long accountId) {
        accountService.rejectAccount(accountId);
        return ResponseEntity.ok("Account rejected");
    }
}
