package com.tus.daihinmin.ws.support;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Component;

import com.tus.daihinmin.engine.GameEngine;

/**
 * ルームIDごとのGameContextを管理するストア。
 */
@Component
public class GameStateStore {

    private final ConcurrentMap<String, GameEngine.GameContext> contexts = new ConcurrentHashMap<>();

    public GameEngine.GameContext get(String roomId) {
        return contexts.get(roomId);
    }

    public void put(String roomId, GameEngine.GameContext context) {
        contexts.put(roomId, context);
    }

    public void remove(String roomId) {
        contexts.remove(roomId);
    }
}
