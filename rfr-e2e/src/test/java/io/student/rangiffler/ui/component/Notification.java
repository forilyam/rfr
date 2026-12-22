package io.student.rangiffler.ui.component;

public enum Notification {
    INVITATION_SENT("Invitation sent"),
    INVITATION_ACCEPTED("Invitation accepted"),
    INVITATION_DECLINED("Invitation declined"),
    INVITATION_CANCELLED("Invitation cancelled"),
    FRIEND_DELETED("Friend deleted");

    private final String text;

    Notification(String text) {
        this.text = text;
    }

    @Override
    public String toString() {
        return text;
    }
}
