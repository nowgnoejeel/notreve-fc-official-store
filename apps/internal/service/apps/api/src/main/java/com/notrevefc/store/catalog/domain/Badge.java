package com.notrevefc.store.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** 유니폼 소매에 붙일 수 있는 한 시즌의 배지. */
@Entity
public class Badge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String season;

    private String name;

    private int price;

    protected Badge() {
    }

    /** @param price 추가 금액. 펜스 단위 */
    public Badge(String season, String name, int price) {
        this.season = season;
        this.name = name;
        this.price = price;
    }

    public void change(String name, int price) {
        this.name = name;
        this.price = price;
    }

    public Long getId() {
        return id;
    }

    public String getSeason() {
        return season;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }
}
