package com.mailsort.repository;

import com.mailsort.entity.Email;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface EmailRepository extends JpaRepository<Email, Long> {

    Optional<Email> findByMessageId(String messageId);

    Page<Email> findByAccountIdAndIsDeletedFalse(Long accountId, Pageable pageable);

    Page<Email> findByCategoryAndIsDeletedFalse(String category, Pageable pageable);

    Page<Email> findByIsDeletedFalse(Pageable pageable);

    @Query("SELECT e FROM Email e WHERE e.isDeleted = false AND " +
           "(LOWER(e.subject) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(e.fromAddr) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(e.bodyText) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<Email> search(@Param("q") String q, Pageable pageable);

    @Query("SELECT COUNT(e) FROM Email e WHERE e.isDeleted = false")
    Long countInbox();

    @Query("SELECT COUNT(e) FROM Email e WHERE e.category = :cat AND e.isDeleted = false")
    Long countByCategory(@Param("cat") String category);
}
