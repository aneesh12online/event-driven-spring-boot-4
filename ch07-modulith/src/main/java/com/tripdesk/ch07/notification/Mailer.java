package com.tripdesk.ch07.notification;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/** Stands in for an e-mail provider that is sometimes unavailable. */
@Component
public class Mailer {

    private final List<String> sent = new CopyOnWriteArrayList<>();
    private volatile boolean down;

    public void send(String traveller) {
        if (down) {
            throw new IllegalStateException("mail provider unavailable");
        }
        sent.add(traveller);
    }

    public void setDown(boolean down) {
        this.down = down;
    }

    public List<String> sent() {
        return sent;
    }
}
