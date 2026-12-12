package com.lanezero.car.service;

import java.util.HashMap;
import java.util.Map;

/** PERSON 2. Non-persistent {@link SettingsStore} for tests and standalone demos. Not a replacement for Member 3's file. */
public class InMemorySettingsStore implements SettingsStore {

    private final Map<String, String> values = new HashMap<>();

    @Override
    public String get(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    @Override
    public void put(String key, String value) {
        values.put(key, value);
    }
}
