package com.example.demo.repository;

import com.example.demo.entity.RecognitionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecognitionRecordRepository extends JpaRepository<RecognitionRecord, Long> {
    List<RecognitionRecord> findAllByOrderByCreatedAtDesc();
    List<RecognitionRecord> findByUserIdOrderByCreatedAtDesc(Long userId);
}
