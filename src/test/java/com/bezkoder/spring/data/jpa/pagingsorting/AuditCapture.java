package com.bezkoder.spring.data.jpa.pagingsorting;

import java.util.logging.*;

final class AuditCapture extends Handler implements AutoCloseable {
    private final Logger audit = Logger.getLogger("security.access");
    private final StringBuilder output = new StringBuilder();

    AuditCapture() {
        audit.addHandler(this);
    }

    public void publish(LogRecord record) {
        output.append(new SimpleFormatter().format(record));
    }

    String text() { return output.toString(); }
    public void flush() {}
    public void close() { audit.removeHandler(this); }
}
