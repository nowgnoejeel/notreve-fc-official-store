package com.notrevefc.store.catalog.application;

import java.util.List;

import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.catalog.domain.Player;
import com.notrevefc.store.catalog.domain.PlayerRepository;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.ConstraintViolations;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 번호가 겹치는지는 동시 요청에도 맞도록 DB의 고유 제약으로 판단한다.
 * 선수를 바꾸는 작업은 서로 교착되지 않도록 모두 명단을 먼저 잠근다.
 */
@Service
public class PlayerService {

    private static final String NUMBER_UNIQUE_KEY = "uk_player_number";

    private final PlayerRepository players;

    PlayerService(PlayerRepository players) {
        this.players = players;
    }

    /** 번호순으로 반환한다. */
    @Transactional(readOnly = true)
    public List<Player> list() {
        return players.findAllByOrderByNumber();
    }

    @Transactional
    public Player add(String name, int number) {
        players.lockRoster();
        return save(new Player(name, number));
    }

    @Transactional
    public Player change(long playerId, String name, int number) {
        Player player = lockPlayer(playerId);
        player.change(name, number);
        return save(player);
    }

    @Transactional
    public void delete(long playerId) {
        players.delete(lockPlayer(playerId));
    }

    private Player save(Player player) {
        try {
            return players.saveAndFlush(player);
        } catch (DataIntegrityViolationException exception) {
            if (ConstraintViolations.isViolationOf(exception, NUMBER_UNIQUE_KEY)) {
                throw new BusinessException(CatalogErrorCode.PLAYER_NUMBER_DUPLICATED);
            }
            throw exception;
        }
    }

    private Player lockPlayer(long playerId) {
        players.lockRoster();
        return players.findByIdForUpdate(playerId)
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.PLAYER_NOT_FOUND));
    }
}
