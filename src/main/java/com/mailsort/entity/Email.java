package com.mailsort.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "emails", indexes = {
    @Index(name = "idx_message_id", columnList = "messageId"),
    @Index(name = "idx_account_id", columnList = "accountId"),
    @Index(name = "idx_category", columnList = "category"),
    @Index(name = "idx_received_at", columnList = "receivedAt")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Email {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "message_id", nullable = false, length = 1024)
    private String messageId;

    @Column(name = "from_addr", length = 1024)
    private String fromAddr;

    @Column(name = "to_addr", length = 2048)
    private String toAddr;

    @Column(length = 1024)
    private String subject;

    @Column(name = "body_text", columnDefinition = "TEXT")
    private String bodyText;

    @Column(name = "body_html", columnDefinition = "TEXT")
    private String bodyHtml;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "is_read")
    @Builder.Default
    private boolean isRead = false;

    @Column(name = "is_deleted")
    @Builder.Default
    private boolean isDeleted = false;

    @Column(length = 32)
    @Builder.Default
    private String category = "未分类";

    @Column(name = "category_source", length = 16)
    private String categorySource; // RULE / LLM / MANUAL

    @Column(name = "fetched_at", nullable = false)
    @Builder.Default
    private LocalDateTime fetchedAt = LocalDateTime.now();
}
