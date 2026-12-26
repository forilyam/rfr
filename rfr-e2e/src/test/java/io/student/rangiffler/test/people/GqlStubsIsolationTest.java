package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.component.PeopleLogin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;

@UiTest
@Timeout(90)
@DisplayName("Изоляция GraphQL-стабов между браузерными контекстами")
final class GqlStubsIsolationTest {
    @Test
    @DisplayName("Стаб сессии Bob не подменяет друзей Alice в основном контексте")
    void sessionStubStaysInSession(Page page, @User(friends = 1) TestUser alice,
                                  @Session(useStubs = true) @User(friends = 1) UserSession bob) {
        bob.stubs().orElseThrow().shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
        assertAll("Bob должен видеть gql_stub_friend, Alice — своего друга " + alice.friends().getFirst().username(),
                () -> bob.mainPage().clickPeople().table().checkThatPeople(List.of("gql_stub_friend")),
                () -> new PeopleLogin(page).open(alice).table()
                        .checkThatPeople(List.of(alice.friends().getFirst().username())));
    }

    @Test
    @DisplayName("Стаб основного контекста Alice не подменяет друзей Bob в сессии")
    void mainStubStaysInMainContext(Page page, GqlStubs stubs, @User(friends = 1) TestUser alice,
                                   @Session(useStubs = true) @User(friends = 1) UserSession bob) {
        stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
        assertAll("Alice должна видеть gql_stub_friend, Bob — своего друга " + bob.user().friends().getFirst().username(),
                () -> new PeopleLogin(page).open(alice).table().checkThatPeople(List.of("gql_stub_friend")),
                () -> bob.mainPage().clickPeople().table()
                        .checkThatPeople(List.of(bob.user().friends().getFirst().username())));
    }
}
