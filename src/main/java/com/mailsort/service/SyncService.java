package com.mailsort.service;

import com.mailsort.entity.Account;
import com.mailsort.entity.Email;
import com.mailsort.repository.AccountRepository;
import com.mailsort.repository.EmailRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {

    private final AccountRepository accountRepository;
    private final EmailRepository emailRepository;
    private final ImapService imapService;
    private final ClassificationService classificationService;

    private static final int MAX_PER_ACCOUNT = 100;

    @Scheduled(fixedDelayString = "${mailsort.sync-interval-minutes:15}000")
    public void syncAll() {
        List<Account> accounts = accountRepository.findByEnabledTrue();
        for (Account account : accounts) {
            syncAccount(account);
        }
    }

    public int syncAccount(Account account) {
        try {
            List<Email> fetched = imapService.fetchEmails(
                    account.getImapHost(), account.getImapPort(),
                    account.getUsername(), account.getEncryptedPassword(),
                    MAX_PER_ACCOUNT
            );

            int newCount = 0;
            int classifiedCount = 0;
            for (Email email : fetched) {
                email.setAccountId(account.getId());
                // Skip if already exists
                if (emailRepository.findByMessageId(email.getMessageId()).isPresent()) {
                    continue;
                }
                emailRepository.save(email);
                newCount++;

                // Classify immediately
                try {
                    classificationService.classify(email);
                    classifiedCount++;
                } catch (Exception e) {
                    log.warn("Classification failed for {}: {}", email.getMessageId(), e.getMessage());
                }
            }

            account.setLastSyncAt(LocalDateTime.now());
            account.setSyncError(null);
            accountRepository.save(account);

            log.info("Synced {}: {} new, {} classified", account.getEmail(), newCount, classifiedCount);
            return newCount;
        } catch (Exception e) {
            account.setSyncError(e.getMessage());
            account.setLastSyncAt(LocalDateTime.now());
            accountRepository.save(account);
            log.error("Sync failed for {}: {}", account.getEmail(), e.getMessage());
            return 0;
        }
    }
}
