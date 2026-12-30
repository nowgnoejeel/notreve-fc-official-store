package com.notrevefc.store.catalog.domain;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    List<Player> findAllByOrderByNumber();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Player p where p.id = :id")
    Optional<Player> findByIdForUpdate(long id);

    /** 선수 명단 전체를 잠근다. */
    @Query(value = "select id from player_roster for update", nativeQuery = true)
    int lockRoster();
}
