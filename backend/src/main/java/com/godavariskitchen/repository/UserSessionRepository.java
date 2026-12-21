package com.godavariskitchen.repository;

import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.UserSession;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {

    // Find a session using the hashed refresh token
    // and load the associated User at the same time.
    @EntityGraph(attributePaths = "user")
    Optional<UserSession> findByRefreshTokenHash(String refreshTokenHash);

    // Find all sessions belonging to a user
    List<UserSession> findByUser(User user);

    // Find all active sessions belonging to a user
    List<UserSession> findByUserAndRevokedFalse(User user);

    // Find an active session using refresh token hash
    // and load the associated User at the same time.
    @EntityGraph(attributePaths = "user")
    Optional<UserSession> findByRefreshTokenHashAndRevokedFalse(
            String refreshTokenHash
    );

    // Delete/revoke support
    long deleteByUser(User user);
}