package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import org.junit.jupiter.api.function.Executable;

import java.util.List;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleTable {
    private final Page page;
    private final Locator panel;
    private final Locator rows;

    public PeopleTable(Page page) {
        this.page = page;
        this.panel = page.getByRole(AriaRole.TABPANEL);
        this.rows = panel.getByTestId("people-row");
    }

    public PeopleRow row(String username) {
        return new PeopleRow(rows.filter(new Locator.FilterOptions().setHas(
                page.getByText(username, new Page.GetByTextOptions().setExact(true)))));
    }

    @Step("Проверить число людей в таблице: {count}")
    public PeopleTable checkPeopleCount(int count) {
        assertThat(rows).hasCount(count);
        return this;
    }

    @Step("Проверить пустую таблицу людей")
    public PeopleTable checkNoPeople() {
        return checkThatEmpty();
    }

    @Step("Проверить пустую таблицу людей")
    public PeopleTable checkThatEmpty() {
        assertThat(panel.getByText("There are no users yet", new Locator.GetByTextOptions().setExact(true))).isVisible();
        return this;
    }

    @Step("Проверить пользователей в таблице: {usernames}")
    public PeopleTable checkUsers(List<String> usernames) {
        return checkThatPeople(usernames);
    }

    @Step("Проверить полный список людей: {usernames}")
    public PeopleTable checkThatPeople(List<String> usernames) {
        assertAll("Список людей не соответствует ожидаемым пользователям: " + usernames, Stream.concat(
                Stream.<Executable>of(() -> checkPeopleCount(usernames.size())),
                usernames.stream().map(username -> () -> row(username).checkThatVisible())));
        return this;
    }

    @Step("Проверить загрузку списка людей")
    public PeopleTable checkThatLoading() {
        assertThat(panel.getByRole(AriaRole.PROGRESSBAR,
                new Locator.GetByRoleOptions().setName("Loading people").setExact(true))).isVisible();
        return this;
    }

    @Step("Проверить отсутствие индикатора загрузки списка людей")
    public PeopleTable checkThatLoadingAbsent() {
        assertThat(panel.getByRole(AriaRole.PROGRESSBAR,
                new Locator.GetByRoleOptions().setName("Loading people").setExact(true))).isHidden();
        return this;
    }

    @Step("Проверить отсутствие пустого состояния во время загрузки")
    public PeopleTable checkThatEmptyAbsent() {
        assertThat(panel.getByText("There are no users yet", new Locator.GetByTextOptions().setExact(true))).hasCount(0);
        return this;
    }
}
