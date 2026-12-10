package com.example.flymestatusbarsizer.status;

import com.example.flymestatusbarsizer.config.ModuleConfig;

import java.util.function.Predicate;

public final class HookStatusReporter {
    @FunctionalInterface
    public interface Installer<E extends Throwable> {
        void run() throws E;
    }

    private HookStatusReporter() {}

    public static <E extends Throwable> void installIf(String id, ModuleConfig startup,
            Predicate<ModuleConfig> enabled, Installer<E> installer) throws E {
        if (enabled.test(startup)) {
            installer.run();
        }
    }

    public static <E extends Throwable> void installTracked(String id, Installer<E> installer) throws E {
        installer.run();
    }
}
