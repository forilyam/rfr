package io.student.rangiffler.domain;

import java.util.List;

import static io.student.rangiffler.domain.PeopleAction.ACCEPT;
import static io.student.rangiffler.domain.PeopleAction.ADD;
import static io.student.rangiffler.domain.PeopleAction.CANCEL;
import static io.student.rangiffler.domain.PeopleAction.DECLINE;
import static io.student.rangiffler.domain.PeopleAction.REMOVE;

public enum FriendStatus {
    NOT_FRIEND(List.of(ADD), false),
    FRIEND(List.of(REMOVE), false),
    INVITATION_SENT(List.of(CANCEL), true),
    INVITATION_RECEIVED(List.of(ACCEPT, DECLINE), false);

    private final List<PeopleAction> actions;
    private final boolean waiting;

    FriendStatus(List<PeopleAction> actions, boolean waiting) {
        this.actions = actions;
        this.waiting = waiting;
    }

    public List<PeopleAction> actions() {
        return actions;
    }

    public boolean waiting() {
        return waiting;
    }

    @Override
    public String toString() {
        return name() + "[actions=" + actions + ", waiting=" + waiting + "]";
    }
}
