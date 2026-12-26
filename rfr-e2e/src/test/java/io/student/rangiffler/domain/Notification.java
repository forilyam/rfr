package io.student.rangiffler.domain;

public enum Notification {
    INVITATION_SENT("Invitation sent"),
    INVITATION_NOT_SENT("Can not send invitation"),
    INVITATION_ACCEPTED("Invitation accepted"),
    INVITATION_DECLINED("Invitation declined"),
    INVITATION_CANCELLED("Invitation cancelled"),
    FRIEND_DELETED("Friend deleted"),
    POST_DELETED("Post deleted");

    private final String text;

    Notification(String text) {
        this.text = text;
    }

    @Override
    public String toString() {
        return text;
    }
}
