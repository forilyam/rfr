package io.student.rangiffler.domain;

public record Attachment(String name, String mime, byte[] bytes) {
    public Attachment {
        bytes = bytes.clone();
    }

    @Override
    public byte[] bytes() {
        return bytes.clone();
    }

    @Override
    public String toString() {
        return "Attachment[name=" + name + ", mime=" + mime + ", size=" + bytes.length + "]";
    }
}
