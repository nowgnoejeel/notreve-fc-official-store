package com.notrevefc.store.catalog.application;

import java.util.List;

import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.BadgeRepository;
import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.ConstraintViolations;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 이름이 겹치는지는 동시 요청에도 맞도록 DB의 고유 제약으로 판단한다.
 * 배지를 바꾸는 작업은 서로 교착되지 않도록 모두 목록을 먼저 잠근다.
 */
@Service
public class BadgeService {

    private static final String NAME_UNIQUE_KEY = "uk_badge_name";

    private final BadgeRepository badges;

    BadgeService(BadgeRepository badges) {
        this.badges = badges;
    }

    /** 등록한 순서로 반환한다. */
    @Transactional(readOnly = true)
    public List<Badge> list() {
        return badges.findAllByOrderById();
    }

    @Transactional
    public Badge add(String name, int price) {
        badges.lockList();
        return save(new Badge(name, price));
    }

    @Transactional
    public Badge change(long badgeId, String name, int price) {
        Badge badge = lockBadge(badgeId);
        badge.change(name, price);
        return save(badge);
    }

    /** 상품에 연결할 때도 배지 행을 잠그므로, 확인한 뒤에 연결이 생기지 않는다. */
    @Transactional
    public void delete(long badgeId) {
        Badge badge = lockBadge(badgeId);
        if (badges.isUsedByProduct(badgeId)) {
            throw new BusinessException(CatalogErrorCode.BADGE_IN_USE);
        }
        badges.delete(badge);
    }

    private Badge save(Badge badge) {
        try {
            return badges.saveAndFlush(badge);
        } catch (DataIntegrityViolationException exception) {
            if (ConstraintViolations.isViolationOf(exception, NAME_UNIQUE_KEY)) {
                throw new BusinessException(CatalogErrorCode.BADGE_NAME_DUPLICATED);
            }
            throw exception;
        }
    }

    private Badge lockBadge(long badgeId) {
        badges.lockList();
        return badges.findByIdForUpdate(badgeId)
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.BADGE_NOT_FOUND));
    }
}
