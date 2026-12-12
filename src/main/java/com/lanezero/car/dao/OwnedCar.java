package com.lanezero.car.dao;

import com.lanezero.car.UpgradeType;

import java.util.Map;

/**
 * PERSON 2. A Player_Car row joined with its Car row and its Upgrade levels.
 *
 * @param upgrades level per upgrade type; every type is present (0 if never upgraded)
 */
public record OwnedCar(int playerCarId, int playerId, CarRecord car, boolean selected,
                       Map<UpgradeType, Integer> upgrades) {

    public int upgradeLevel(UpgradeType type) {
        return upgrades.getOrDefault(type, 0);
    }
}
