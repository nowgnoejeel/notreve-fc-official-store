package com.notrevefc.store.catalog;

/**
 * 고른 시점의 이름과 번호.
 *
 * @param playerId 직접 입력했으면 {@code null}
 */
public record Marking(Long playerId, String name, int number) {
}
