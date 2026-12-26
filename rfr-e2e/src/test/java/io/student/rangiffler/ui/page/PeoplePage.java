package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.HeaderComponent;
import io.student.rangiffler.ui.component.PeopleTable;
import io.student.rangiffler.ui.component.Snackbar;

import java.util.List;

public final class PeoplePage {
    public static final String URL = TestConfig.frontUrl() + "/people";
    private final Page page;
    private final Locator tabs;
    private final HeaderComponent header;
    private final PeopleTable table;

    public PeoplePage(Page page) {
        this.page = page;
        this.tabs = page.getByRole(AriaRole.TABLIST,
                new Page.GetByRoleOptions().setName("People tabs").setExact(true));
        this.header = new HeaderComponent(page);
        this.table = new PeopleTable(page);
    }

    @Step("Открыть список людей")
    public PeoplePage open() {
        page.navigate(URL);
        return this;
    }

    @Step("Открыть список друзей")
    public PeoplePage clickFriends() {
        clickTab("Friends");
        return this;
    }

    @Step("Открыть список всех людей")
    public PeoplePage clickAllPeople() {
        tabs.getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName("All People").setExact(true)).click();
        return this;
    }

    @Step("Открыть входящие приглашения")
    public PeoplePage clickIncomeInvitations() {
        clickTab("Income invitations");
        return this;
    }

    @Step("Открыть исходящие приглашения")
    public PeoplePage clickOutcomeInvitations() {
        clickTab("Outcome invitations");
        return this;
    }

    @Step("Найти пользователя: {username}")
    public PeoplePage searchPeople(String username) {
        page.getByRole(AriaRole.TABPANEL).getByRole(AriaRole.TEXTBOX,
                new Locator.GetByRoleOptions().setName("search people").setExact(true)).fill(username);
        page.getByRole(AriaRole.TABPANEL).getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("search").setExact(true)).click();
        return this;
    }

    @Step("Отправить приглашение пользователю: {username}")
    public PeoplePage clickAdd(String username) {
        table.row(username).clickAdd();
        return this;
    }

    @Step("Принять приглашение пользователя: {username}")
    public PeoplePage clickAccept(String username) {
        table.row(username).clickAccept();
        return this;
    }

    @Step("Отклонить приглашение пользователя: {username}")
    public PeoplePage clickDecline(String username) {
        table.row(username).clickDecline();
        return this;
    }

    @Step("Нажать Cancel у пользователя {username}")
    public PeoplePage clickCancel(String username) {
        table.row(username).clickCancel();
        return this;
    }

    @Step("Удалить друга: {username}")
    public PeoplePage clickRemove(String username) {
        table.row(username).clickRemove();
        return this;
    }

    @Step("Получить компонент уведомлений страницы")
    public Snackbar snackbar() {
        return new Snackbar(page);
    }

    @Step("Проверить уведомление: {notification}")
    public PeoplePage checkThatNotification(Notification notification) {
        snackbar().checkThatShown(notification);
        return this;
    }

    @Step("Проверить уведомление с текстом сервера: {text}")
    public PeoplePage checkThatNotification(String text) {
        snackbar().checkThatShown(text);
        return this;
    }

    @Step("Получить таблицу людей")
    public PeopleTable table() {
        return table;
    }

    @Step("Проверить число людей в списке: {count}")
    public PeoplePage checkPeopleCount(int count) {
        table.checkPeopleCount(count);
        return this;
    }

    @Step("Проверить пустой список людей")
    public PeoplePage checkNoPeople() {
        table.checkNoPeople();
        return this;
    }

    @Step("Проверить наличие пользователя в списке: {username}")
    public PeoplePage checkUser(String username) {
        table.row(username).checkThatVisible();
        return this;
    }

    @Step("Проверить отсутствие пользователя в списке: {username}")
    public PeoplePage checkNoUser(String username) {
        table.row(username).checkThatAbsent();
        return this;
    }

    @Step("Проверить кнопку Remove у друга: {username}")
    public PeoplePage checkFriendActions(String username) {
        table.row(username).checkFriendActions();
        return this;
    }

    @Step("Проверить кнопки Accept и Decline у отправителя приглашения: {username}")
    public PeoplePage checkIncomeInvitationActions(String username) {
        table.row(username).checkIncomeInvitationActions();
        return this;
    }

    @Step("Проверить статус Waiting и кнопку Cancel у приглашённого: {username}")
    public PeoplePage checkOutcomeInvitationActions(String username) {
        table.row(username).checkOutcomeInvitationActions();
        return this;
    }

    @Step("Проверить пользователей в списке: {usernames}")
    public PeoplePage checkUsers(List<String> usernames) {
        table.checkUsers(usernames);
        return this;
    }

    @Step("Выйти из учётной записи")
    public LandingPage clickLogout() {
        return header.clickLogout();
    }

    private void clickTab(String name) {
        tabs.getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(name).setExact(true)).click();
    }
}
