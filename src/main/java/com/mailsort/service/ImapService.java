package com.mailsort.service;

import com.mailsort.entity.Email;
import jakarta.mail.*;
import jakarta.mail.internet.MimeUtility;
import jakarta.mail.search.FlagTerm;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImapService {

    private final EncryptionService encryptionService;

    public List<Email> fetchEmails(String imapHost, int imapPort,
                                   String username, String encryptedPassword,
                                   int maxCount) {
        String password = encryptionService.decrypt(encryptedPassword);

        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", imapHost);
        props.put("mail.imaps.port", String.valueOf(imapPort));
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.connectiontimeout", "10000");
        props.put("mail.imaps.timeout", "30000");

        List<Email> emails = new ArrayList<>();

        try {
            Session session = Session.getInstance(props);
            Store store = session.getStore("imaps");
            store.connect(imapHost, imapPort, username, password);

            try {
                Folder inbox = store.getFolder("INBOX");
                inbox.open(Folder.READ_ONLY);

                // Fetch unseen first, then recent
                Message[] messages = inbox.getMessages();
                int total = messages.length;
                int start = Math.max(1, total - maxCount);

                for (int i = total - 1; i >= start - 1 && emails.size() < maxCount; i--) {
                    try {
                        Email email = convertMessage(messages[i]);
                        emails.add(email);
                    } catch (Exception e) {
                        log.warn("Failed to parse message #{}: {}", i, e.getMessage());
                    }
                }

                inbox.close(false);
            } finally {
                store.close();
            }

        } catch (Exception e) {
            log.error("IMAP connection failed for {}: {}", username, e.getMessage());
            throw new RuntimeException("IMAP connection failed: " + e.getMessage(), e);
        }

        return emails;
    }

    private Email convertMessage(Message msg) throws Exception {
        String[] messageIdHeader = msg.getHeader("Message-ID");
        String messageId = messageIdHeader != null && messageIdHeader.length > 0
                ? messageIdHeader[0] : UUID.randomUUID().toString();

        String from = getAddressString(msg.getFrom());
        String to = getAddressString(msg.getRecipients(Message.RecipientType.TO));
        String subject = msg.getSubject() != null ? MimeUtility.decodeText(msg.getSubject()) : "(无主题)";

        LocalDateTime receivedAt = msg.getReceivedDate() != null
                ? LocalDateTime.ofInstant(msg.getReceivedDate().toInstant(), ZoneId.systemDefault())
                : (msg.getSentDate() != null
                    ? LocalDateTime.ofInstant(msg.getSentDate().toInstant(), ZoneId.systemDefault())
                    : LocalDateTime.now());

        String[] bodyParts = extractBody(msg);
        boolean isRead = !msg.isSet(Flags.Flag.SEEN);

        return Email.builder()
                .messageId(messageId)
                .fromAddr(from)
                .toAddr(to)
                .subject(subject)
                .bodyText(bodyParts[0])
                .bodyHtml(bodyParts[1])
                .receivedAt(receivedAt)
                .isRead(isRead)
                .build();
    }

    private String getAddressString(Address[] addresses) {
        if (addresses == null || addresses.length == 0) return "";
        return Arrays.stream(addresses)
                .map(a -> {
                    try {
                        return MimeUtility.decodeText(a.toString());
                    } catch (Exception e) {
                        return a.toString();
                    }
                })
                .collect(Collectors.joining(", "));
    }

    private String[] extractBody(Part part) throws Exception {
        String text = "";
        String html = "";

        if (part.isMimeType("text/plain")) {
            text = (String) part.getContent();
        } else if (part.isMimeType("text/html")) {
            html = (String) part.getContent();
        } else if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                String[] sub = extractBody(mp.getBodyPart(i));
                if (!sub[0].isEmpty()) text = sub[0];
                if (!sub[1].isEmpty()) html = sub[1];
            }
        }

        // Truncate very long bodies
        if (text.length() > 5000) text = text.substring(0, 5000) + "...";
        if (html.length() > 10000) html = html.substring(0, 10000) + "...";

        return new String[]{text, html};
    }

    public void markAsRead(String imapHost, int imapPort,
                           String username, String encryptedPassword,
                           String messageId) {
        flagMessage(imapHost, imapPort, username, encryptedPassword, messageId, true);
    }

    public void deleteMessage(String imapHost, int imapPort,
                              String username, String encryptedPassword,
                              String messageId) {
        flagMessage(imapHost, imapPort, username, encryptedPassword, messageId, false);
    }

    private void flagMessage(String imapHost, int imapPort,
                             String username, String encryptedPassword,
                             String messageId, boolean readOnly) {
        String password = encryptionService.decrypt(encryptedPassword);

        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", imapHost);
        props.put("mail.imaps.port", String.valueOf(imapPort));
        props.put("mail.imaps.ssl.enable", "true");

        try {
            Session session = Session.getInstance(props);
            Store store = session.getStore("imaps");
            store.connect(imapHost, imapPort, username, password);

            try {
                Folder inbox = store.getFolder("INBOX");
                inbox.open(Folder.READ_WRITE);

                // Search by Message-ID header
                Message[] messages = inbox.search(
                        new jakarta.mail.search.HeaderTerm("Message-ID", messageId));

                for (Message msg : messages) {
                    if (readOnly) {
                        msg.setFlag(Flags.Flag.SEEN, true);
                    } else {
                        // Move to Trash or mark deleted
                        Folder trash = store.getFolder("[Gmail]/Trash");
                        if (trash.exists()) {
                            inbox.copyMessages(new Message[]{msg}, trash);
                        }
                        msg.setFlag(Flags.Flag.DELETED, true);
                    }
                }

                inbox.close(true);
            } finally {
                store.close();
            }
        } catch (Exception e) {
            log.error("Flag operation failed for {}: {}", username, e.getMessage());
            throw new RuntimeException("IMAP flag operation failed: " + e.getMessage(), e);
        }
    }
}
