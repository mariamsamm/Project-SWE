package com.eventsapp.history.repository;

import com.eventsapp.history.model.UserHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHistoryRepository extends JpaRepository<UserHistory, Long> {

    Page<UserHistory> findByUserId(Long userId, Pageable pageable);

    Page<UserHistory> findByUserIdAndAction(Long userId, String action, Pageable pageable);

    Page<UserHistory> findByAction(String action, Pageable pageable);
}
