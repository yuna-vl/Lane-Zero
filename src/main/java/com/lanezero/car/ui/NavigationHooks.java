package com.lanezero.car.ui;

/**
 * PERSON 2 - integration hook, NOT a navigation manager.
 *
 * <p>My three screens never switch scenes themselves. They ask this hook to go to a screen id, and Person 4's
 * ScreenManager implements it, e.g. {@code NavigationHooks nav = id -> ScreenManager.getInstance().show(id);}
 * (adjust to the real method name). See {@link ScreenIds} for the ids and PERSON2_INTEGRATION_GUIDE.md.</p>
 */
@FunctionalInterface
public interface NavigationHooks {

    void navigateTo(String screenId);
}
