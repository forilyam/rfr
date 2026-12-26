package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertAll;

@UiTest
@Timeout(90)
@DisplayName("Точечная подмена лайков в настоящем ответе ленты")
final class FeedLikesPatchTest {
    @Test
    void patchedLikesStayOnTheirCard(Page page, GqlStubs stubs, @User TestUser user) {
        int likes = ThreadLocalRandom.current().nextInt(11, 9973);
        stubs.shouldPatchBody("GetFeed", "$.data.feed.photos.edges[?(@.node.description == '"
                + MockPhoto.PARIS.description() + "')].node.likes.total", likes);
        new LandingPage(page).open().clickLogin()
                .fillLoginForm(user.username(), user.password()).clickSignIn();
        MyTravelsPage travels = new MyTravelsPage(page);
        assertAll("Париж должен показывать " + likes + " лайков, Нью-Йорк — " + MockPhoto.NEW_YORK.likes(),
                () -> travels.photo(MockPhoto.PARIS.description()).checkThatLikes(likes),
                () -> travels.photo(MockPhoto.NEW_YORK.description()).checkThatLikes(MockPhoto.NEW_YORK.likes()));
    }
}
