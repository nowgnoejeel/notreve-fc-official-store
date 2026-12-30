package com.notrevefc.store.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** 유니폼에 마킹할 수 있는 한 시즌의 선수. */
@Entity
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String season;

    private String name;

    private int number;

    protected Player() {
    }

    public Player(String season, String name, int number) {
        this.season = season;
        this.name = name;
        this.number = number;
    }

    public void change(String name, int number) {
        this.name = name;
        this.number = number;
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

    public int getNumber() {
        return number;
    }
}
