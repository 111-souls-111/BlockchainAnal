package ru.sfedu.blockchain.service;

import java.time.LocalDateTime;
import java.util.Objects;

public class TimeRange {

    private final LocalDateTime from;
    private final LocalDateTime to;

    public TimeRange(LocalDateTime from, LocalDateTime to) {
        if (from == null) {
            throw new IllegalArgumentException("Time range start cannot be null");
        }
        if (to == null) {
            throw new IllegalArgumentException("Time range end cannot be null");
        }
        if (!from.isBefore(to)) {
            throw new IllegalArgumentException(
                    "Time range start must be before end: " + from + " >= " + to);
        }
        this.from = from;
        this.to = to;
    }

    public LocalDateTime getFrom() {
        return from;
    }

    public LocalDateTime getTo() {
        return to;
    }

    public boolean contains(LocalDateTime moment) {
        if (moment == null) {
            return false;
        }
        return !moment.isBefore(from) && !moment.isAfter(to);
    }

    public long durationMillis() {
        return java.time.Duration.between(from, to).toMillis();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof TimeRange)) {
            return false;
        }
        TimeRange that = (TimeRange) object;
        return Objects.equals(from, that.from) && Objects.equals(to, that.to);
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, to);
    }

    @Override
    public String toString() {
        return "TimeRange{from=" + from + ", to=" + to + '}';
    }
}
