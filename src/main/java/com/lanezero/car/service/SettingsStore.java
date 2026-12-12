package com.lanezero.car.service;

/**
 * PERSON 2 - integration hook. Key/value persistence for the Settings screen.
 * The settings .properties FILE belongs to Member 3, so Member 3 implements this interface on top of it
 * (load/store the same keys). {@link InMemorySettingsStore} is only a stand-in for tests and demos.
 */
public interface SettingsStore {

    String get(String key, String defaultValue);

    void put(String key, String value);
}
