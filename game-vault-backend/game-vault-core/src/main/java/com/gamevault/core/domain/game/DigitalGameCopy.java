package com.gamevault.core.domain.game;

public record DigitalGameCopy() implements GameCopy {

    @Override
    public GameFormat format() {
        return GameFormat.DIGITAL;
    }
}
