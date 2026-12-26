package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.PeopleAction;
import org.junit.jupiter.api.function.Executable;

import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.domain.PeopleAction.ACCEPT;
import static io.student.rangiffler.domain.PeopleAction.ADD;
import static io.student.rangiffler.domain.PeopleAction.CANCEL;
import static io.student.rangiffler.domain.PeopleAction.DECLINE;
import static io.student.rangiffler.domain.PeopleAction.REMOVE;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleRow {
    private final Locator row;

    public PeopleRow(Locator row) {
        this.row = row;
    }

    @Step("Отправить приглашение пользователю из строки")
    public PeopleRow clickAdd() {
        click(ADD);
        return this;
    }

    @Step("Принять приглашение пользователя из строки")
    public PeopleRow clickAccept() {
        click(ACCEPT);
        return this;
    }

    @Step("Отклонить приглашение пользователя из строки")
    public PeopleRow clickDecline() {
        click(DECLINE);
        return this;
    }

    @Step("Нажать Cancel у пользователя из строки")
    public PeopleRow clickCancel() {
        click(CANCEL);
        return this;
    }

    @Step("Удалить друга из строки")
    public PeopleRow clickRemove() {
        click(REMOVE);
        return this;
    }

    @Step("Проверить наличие строки пользователя")
    public PeopleRow checkThatVisible() {
        assertThat(row).isVisible();
        return this;
    }

    @Step("Проверить отсутствие строки пользователя")
    public PeopleRow checkThatAbsent() {
        assertThat(row).hasCount(0);
        return this;
    }

    @Step("Проверить статус пользователя в строке: {status}")
    public PeopleRow checkThatStatus(FriendStatus status) {
        assertAll("Строка пользователя не соответствует ожидаемому статусу: " + status, Stream.concat(
                Stream.<Executable>of(
                        () -> assertThat(row).isVisible(),
                        () -> assertThat(row.getByRole(AriaRole.BUTTON)).hasCount(status.actions().size()),
                        () -> {
                            if (status.waiting()) {
                                assertThat(row.getByText("Waiting...", new Locator.GetByTextOptions().setExact(true))).isVisible();
                            } else {
                                assertThat(row.getByText("Waiting...", new Locator.GetByTextOptions().setExact(true))).hasCount(0);
                            }
                        }),
                status.actions().stream().map(action -> () -> assertThat(button(action)).isVisible())));
        return this;
    }

    @Step("Проверить кнопку Remove в строке друга")
    public PeopleRow checkFriendActions() {
        assertThat(button(REMOVE)).isVisible();
        return this;
    }

    @Step("Проверить кнопки Accept и Decline в строке отправителя приглашения")
    public PeopleRow checkIncomeInvitationActions() {
        assertAll("У входящего приглашения недоступны принятие или отклонение",
                () -> assertThat(button(ACCEPT)).isVisible(),
                () -> assertThat(button(DECLINE)).isVisible());
        return this;
    }

    @Step("Проверить статус Waiting и кнопку Cancel в строке приглашённого")
    public PeopleRow checkOutcomeInvitationActions() {
        assertAll("Исходящее приглашение не показывает ожидание ответа или возможность отмены",
                () -> assertThat(row.getByText("Waiting...", new Locator.GetByTextOptions().setExact(true))).isVisible(),
                () -> assertThat(button(CANCEL)).isVisible());
        return this;
    }

    private void click(PeopleAction action) {
        button(action).click();
    }

    private Locator button(PeopleAction action) {
        return row.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName(action.toString()).setExact(true));
    }
}
