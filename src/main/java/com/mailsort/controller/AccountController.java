package com.mailsort.controller;

import com.mailsort.entity.Account;
import com.mailsort.repository.AccountRepository;
import com.mailsort.service.EncryptionService;
import com.mailsort.service.SyncService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountRepository accountRepository;
    private final EncryptionService encryptionService;
    private final SyncService syncService;

    @GetMapping
    public List<Account> list() {
        return accountRepository.findAll().stream()
                .peek(a -> a.setEncryptedPassword("******"))
                .toList();
    }

    @PostMapping
    public Account create(@Valid @RequestBody CreateAccountRequest req) {
        Account account = Account.builder()
                .email(req.getEmail())
                .imapHost(req.getImapHost())
                .imapPort(req.getImapPort())
                .smtpHost(req.getSmtpHost())
                .smtpPort(req.getSmtpPort())
                .username(req.getUsername())
                .encryptedPassword(encryptionService.encrypt(req.getPassword()))
                .enabled(true)
                .build();
        Account saved = accountRepository.save(account);
        final Account finalSaved = saved;

        // Trigger initial sync asynchronously
        new Thread(() -> syncService.syncAccount(finalSaved)).start();

        saved.setEncryptedPassword("******");
        return saved;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        accountRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    @PutMapping("/{id}")
    public Account update(@PathVariable Long id, @Valid @RequestBody CreateAccountRequest req) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        account.setEmail(req.getEmail());
        account.setImapHost(req.getImapHost());
        account.setImapPort(req.getImapPort());
        account.setSmtpHost(req.getSmtpHost());
        account.setSmtpPort(req.getSmtpPort());
        account.setUsername(req.getUsername());
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            account.setEncryptedPassword(encryptionService.encrypt(req.getPassword()));
        }
        account = accountRepository.save(account);
        account.setEncryptedPassword("******");
        return account;
    }

    @PostMapping("/{id}/sync")
    public ResponseEntity<?> sync(@PathVariable Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        int count = syncService.syncAccount(account);
        return ResponseEntity.ok(Map.of("synced", count));
    }

    @Data
    public static class CreateAccountRequest {
        @NotBlank @Email
        private String email;
        @NotBlank
        private String imapHost;
        private int imapPort = 993;
        @NotBlank
        private String smtpHost;
        private int smtpPort = 465;
        @NotBlank
        private String username;
        @NotBlank
        private String password;
    }
}
