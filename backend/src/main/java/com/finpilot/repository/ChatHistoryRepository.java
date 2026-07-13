package com.finpilot.repository;

import com.finpilot.entity.ChatHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatHistoryRepository extends JpaRepository<ChatHistory, Long> {
    List<ChatHistory> findAllByUserIdOrderByCreatedAtAsc(Long userId);
    void deleteAllByUserId(Long userId);
}
