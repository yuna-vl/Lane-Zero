package com.lanezero.car.dao;

import com.lanezero.car.CarStats;
import com.lanezero.car.CarType;

/** PERSON 2. One row of the Car catalogue table. */
public record CarRecord(int carId, String name, CarType type, CarStats stats, int price, String modelId) {
}
