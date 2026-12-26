package io.student.rangiffler.domain;

public enum MockPhoto {
    AMSTERDAM("Амстердам!", "Netherlands", true, 0),
    PARIS("Париж!", "France", true, 2),
    SAINT_PETERSBURG("Петербург!", "Russian Federation", true, 0),
    NEW_YORK("Нью-Йорк!", "United States", true, 1),
    PRAGUE("Старая Прага завораживает!", "Czech Republic", false, 0),
    MUNICH("Мюнхен - мой любимый город!", "Germany", false, 0),
    THAILAND("Обожаю Таиланд!", "Thailand", false, 1);

    private final String description;
    private final String country;
    private final boolean owner;
    private final int likes;

    MockPhoto(String description, String country, boolean owner, int likes) {
        this.description = description;
        this.country = country;
        this.owner = owner;
        this.likes = likes;
    }

    public String description() {
        return description;
    }

    public String country() {
        return country;
    }

    public boolean owner() {
        return owner;
    }

    public int likes() {
        return likes;
    }
}
