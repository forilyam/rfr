package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.Notification;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class Snackbar {
    private final Locator alert;

    public Snackbar(Page page) {
        this.alert = page.getByRole(AriaRole.ALERT);
    }

    @Step("Проверить показ уведомления: {notification}")
    public Snackbar checkThatShown(Notification notification) {
        assertAll("Не показано ожидаемое уведомление: " + notification,
                () -> assertThat(alert).isVisible(),
                () -> assertThat(alert).hasText(notification.toString()));
        return this;
    }

    @Step("Проверить уведомление с текстом сервера: {text}")
    public Snackbar checkThatShown(String text) {
        assertAll("Не показано уведомление с текстом сервера: " + text,
                () -> assertThat(alert).isVisible(),
                () -> assertThat(alert).hasText(text));
        return this;
    }
}
