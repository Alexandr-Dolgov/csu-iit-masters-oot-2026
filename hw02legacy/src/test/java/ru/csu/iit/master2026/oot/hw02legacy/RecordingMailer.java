package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.ArrayList;
import java.util.List;

final class RecordingMailer implements Mailer {

    record Message(String to, String text) {
    }

    private final List<Message> messages = new ArrayList<>();

    @Override
    public void send(String to, String text) {
        messages.add(new Message(to, text));
    }

    List<Message> messages() {
        return List.copyOf(messages);
    }
}
