package com.mailsort.controller;

import com.mailsort.entity.Account;
import com.mailsort.entity.Email;
import com.mailsort.repository.AccountRepository;
import com.mailsort.repository.EmailRepository;
import com.mailsort.service.ClassificationService;
import com.mailsort.service.ImapService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/emails")
@RequiredArgsConstructor
public class EmailController {

    private final EmailRepository emailRepository;
    private final AccountRepository accountRepository;
    private final ImapService imapService;
    private final ClassificationService classificationService;

    @GetMapping
    public Page<Email> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) String q) {

        PageRequest pr = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "receivedAt"));

        if (q != null && !q.isBlank()) {
            return emailRepository.search(q, pr);
        }
        if (category != null && !category.isBlank()) {
            return emailRepository.findByCategoryAndIsDeletedFalse(category, pr);
        }
        if (accountId != null) {
            return emailRepository.findByAccountIdAndIsDeletedFalse(accountId, pr);
        }
        return emailRepository.findByIsDeletedFalse(pr);
    }

    @GetMapping("/{id}")
    public Email getOne(@PathVariable Long id) {
        return emailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Email not found"));
    }

    @PostMapping("/{id}/mark-read")
    public ResponseEntity<?> markRead(@PathVariable Long id) {
        Email email = emailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Email not found"));
        Account account = accountRepository.findById(email.getAccountId())
                .orElseThrow(() -> new RuntimeException("Account not found"));

        imapService.markAsRead(
                account.getImapHost(), account.getImapPort(),
                account.getUsername(), account.getEncryptedPassword(),
                email.getMessageId());

        email.setRead(true);
        emailRepository.save(email);

        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        Email email = emailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Email not found"));

        try {
            Account account = accountRepository.findById(email.getAccountId())
                    .orElseThrow(() -> new RuntimeException("Account not found"));
            imapService.deleteMessage(
                    account.getImapHost(), account.getImapPort(),
                    account.getUsername(), account.getEncryptedPassword(),
                    email.getMessageId());
        } catch (Exception e) {
            // Continue with local delete even if IMAP fails
        }

        email.setDeleted(true);
        emailRepository.save(email);

        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PutMapping("/{id}/category")
    public ResponseEntity<?> updateCategory(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Email email = emailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Email not found"));
        email.setCategory(body.get("category"));
        email.setCategorySource("MANUAL");
        emailRepository.save(email);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/{id}/reclassify")
    public ResponseEntity<?> reclassify(@PathVariable Long id) {
        Email email = emailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Email not found"));
        classificationService.classify(email);
        return ResponseEntity.ok(Map.of("category", email.getCategory()));
    }

    @GetMapping("/categories")
    public ResponseEntity<?> categories() {
        return ResponseEntity.ok(Map.of(
                "categories", new String[]{
                        "全部", "重要/安全", "工作/会议", "工作/开发",
                        "账单/财务", "社交/社区", "订阅/周报",
                        "促销/营销", "通知/系统", "待回复", "未分类"
                }
        ));
    }

    @GetMapping("/stats")
    public ResponseEntity<?> stats() {
        Long inbox = emailRepository.countInbox();
        Map<String, Long> stats = new java.util.LinkedHashMap<>();
        stats.put("total", inbox);
        stats.put("未分类", emailRepository.countByCategory("未分类"));
        stats.put("重要/安全", emailRepository.countByCategory("重要/安全"));
        stats.put("工作/会议", emailRepository.countByCategory("工作/会议"));
        stats.put("工作/开发", emailRepository.countByCategory("工作/开发"));
        stats.put("账单/财务", emailRepository.countByCategory("账单/财务"));
        stats.put("社交/社区", emailRepository.countByCategory("社交/社区"));
        stats.put("订阅/周报", emailRepository.countByCategory("订阅/周报"));
        stats.put("促销/营销", emailRepository.countByCategory("促销/营销"));
        stats.put("通知/系统", emailRepository.countByCategory("通知/系统"));
        stats.put("待回复", emailRepository.countByCategory("待回复"));
        return ResponseEntity.ok(stats);
    }
}
