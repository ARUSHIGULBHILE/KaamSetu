package com.kaamsetu.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

// Database access for registration invite codes.
public interface InviteCodeRepository extends JpaRepository<InviteCode, String> {

    // Atomically consume one invite slot only if the code exists, is unexpired, and has remaining uses.
    @Modifying
    @Query("""
            UPDATE InviteCode i
               SET i.usedCount = i.usedCount + 1
             WHERE i.code = :code
               AND i.usedCount < i.maxUses
               AND (i.expiresAt IS NULL OR i.expiresAt > :now)
            """)
    int tryConsume(@Param("code") String code, @Param("now") LocalDateTime now);
}
