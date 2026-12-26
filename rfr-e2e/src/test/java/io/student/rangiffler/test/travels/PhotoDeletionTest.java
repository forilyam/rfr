package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static io.student.rangiffler.domain.Notification.POST_DELETED;

@UiTest
@Timeout(90)
@DisplayName("Удаление фотографии")
final class PhotoDeletionTest {
    @Test
    @Disabled("Не реализовано в rfr-api")
    @DisplayName("После удаления фотографии и перезагрузки количество фотографий уменьшается на одну")
    void deletedPhotoCannotRemainAfterReload(Page page, @User TestUser user) {
        new LandingPage(page).open().clickLogin()
                .fillLoginForm(user.username(), user.password()).clickSignIn();
        MyTravelsPage travels = new MyTravelsPage(page).checkPhotoCount(4);
        travels.photo("Париж!").clickActions().clickDelete();
        travels.snackbar().checkThatShown(POST_DELETED);
        new AwaitedGqlOperation(page, "GetFeed", travels::reload).await();
        travels.checkPhotoCount(3);
    }
}
