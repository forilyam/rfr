package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.ui.component.PeopleLogin;
import io.student.rangiffler.ui.component.PeopleTable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@UiTest
@Timeout(90)
@DisplayName("Вкладка All People")
final class PeopleLoaderTest {
    @Test
    @DisplayName("Во время ожидания списка людей показан индикатор загрузки")
    void pendingPeopleRequestCannotHideLoader(Page page, @User TestUser user, GqlStubs stubs) {
        HeldOperation operation = stubs.hold("GetPeople");
        PeopleTable table = new PeopleLogin(page).open(user).clickAllPeople().table();
        table.checkThatLoading();
        operation.release();
        table.checkThatLoadingAbsent();
    }
}
