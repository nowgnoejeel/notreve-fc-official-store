package com.notrevefc.store.notification.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EmailRepository extends JpaRepository<Email, Long> {

    /** 보낼 시각이 지난 메일을 오래된 순서로 찾는다. */
    @Query("select e.id from Email e where e.status = :status and e.nextAttemptAt <= :now order by e.nextAttemptAt")
    List<Long> findIdsToSend(EmailStatus status, Instant now, Limit limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Email e where e.id = :id")
    Optional<Email> findByIdForUpdate(long id);
}
