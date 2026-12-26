package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import java.util.function.Consumer;

public interface GqlOperation extends Consumer<Route>, AutoCloseable {
    @Override
    default void close() {
    }
}
