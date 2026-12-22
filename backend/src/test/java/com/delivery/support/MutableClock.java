package com.delivery.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 테스트가 시간을 옮길 수 있는 시계. 30초 칸의 가운데에서 시작하고, 읽을 때마다 1마이크로초씩 흘러
 * 이력의 앞뒤 순서가 지켜진다.
 */
public class MutableClock extends Clock {

    private final AtomicLong ticks = new AtomicLong();
    private volatile Instant base = start();

    private static Instant start() {
        return Instant.ofEpochSecond(Instant.now().getEpochSecond() / 30 * 30 + 10);
    }

    public void reset() {
        base = start();
    }

    public void advance(Duration duration) {
        base = base.plus(duration);
    }

    @Override
    public Instant instant() {
        return base.plusNanos(ticks.incrementAndGet() * 1_000);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant(), zone);
    }
}
