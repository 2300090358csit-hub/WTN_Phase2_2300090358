package com.rentwheels.user.repository;

import com.rentwheels.user.entity.UserDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserDocumentRepository extends JpaRepository<UserDocument, Long> {
    List<UserDocument> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<UserDocument> findByVerificationStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<UserDocument> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
