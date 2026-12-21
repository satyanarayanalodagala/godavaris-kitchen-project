package com.godavariskitchen.repository;

import com.godavariskitchen.entity.LoginHistory;
import com.godavariskitchen.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoginHistoryRepository
        extends JpaRepository<LoginHistory, Long> {

    // ==========================================
    // USER LOGIN HISTORY
    // ==========================================

    Page<LoginHistory> findByUserOrderByLoginTimeDesc(
            User user,
            Pageable pageable
    );

    // ==========================================
    // RECENT USER LOGIN HISTORY
    // ==========================================

    List<LoginHistory> findTop10ByUserOrderByLoginTimeDesc(
            User user
    );

    // ==========================================
    // FILTER BY LOGIN STATUS
    // ==========================================

    Page<LoginHistory> findByUserAndLoginStatusOrderByLoginTimeDesc(
            User user,
            String loginStatus,
            Pageable pageable
    );
}