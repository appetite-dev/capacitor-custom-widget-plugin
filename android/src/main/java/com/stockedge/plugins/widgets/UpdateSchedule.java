package com.stockedge.plugins.widgets;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Tells when a widget has to download next. Times are in milliseconds, and a time in the past means
 * now. Holidays of the exchange are not known here, they count as normal weekdays.
 */
final class UpdateSchedule {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final LocalTime MARKET_OPEN = LocalTime.of(9, 15);
    private static final LocalTime MARKET_CLOSE = LocalTime.of(15, 30);
    private static final LocalTime FII_DII_START = LocalTime.of(16, 0);
    private static final long STOCKS_INTERVAL = 5 * 60 * 1000;
    private static final long FII_DII_RETRY_INTERVAL = 30 * 60 * 1000;

    private UpdateSchedule() {}

    /**
     * Every 5 minutes while the market is open, with the last update when it closes.
     *
     * @param lastTry time of the last download, 0 when there was none
     */
    static long nextStocksUpdate(long lastTry, long now) {
        if (lastTry == 0) {
            return now;
        }
        ZonedDateTime time = at(now);
        long open = millis(time.with(MARKET_OPEN));
        long close = millis(time.with(MARKET_CLOSE));
        if (!isWeekday(time) || now < open || now > close || lastTry >= close) {
            return nextStart(time, MARKET_OPEN);
        }
        return Math.min(lastTry + STOCKS_INTERVAL, close);
    }

    /**
     * Once a day. The time at which the figures are published differs, so this looks for them from
     * 4 pm until they are there. After midnight it looks one more time, and then the next weekday.
     *
     * @param figuresDate day of the figures that the widget has, null when it has none
     * @param lastTry time of the last download, 0 when there was none
     */
    static long nextFiiDiiUpdate(LocalDate figuresDate, long lastTry, long now) {
        if (lastTry == 0) {
            return now;
        }
        ZonedDateTime time = at(now);
        ZonedDateTime lastStart = time.with(FII_DII_START);
        while (lastStart.isAfter(time) || !isWeekday(lastStart)) {
            lastStart = lastStart.minusDays(1);
        }
        LocalDate expectedDate = lastStart.toLocalDate();
        if (figuresDate != null && !figuresDate.isBefore(expectedDate)) {
            return nextStart(time, FII_DII_START);
        }
        if (lastTry < millis(lastStart)) {
            return now;
        }
        if (time.toLocalDate().equals(expectedDate)) {
            return lastTry + FII_DII_RETRY_INTERVAL;
        }
        long midnight = millis(expectedDate.plusDays(1).atStartOfDay(INDIA));
        return lastTry < midnight ? now : nextStart(time, FII_DII_START);
    }

    /** The first download failed, so the widget is empty. Tries again soon, also outside market time. */
    static long retryWithoutData(long now) {
        return now + STOCKS_INTERVAL;
    }

    private static long nextStart(ZonedDateTime time, LocalTime start) {
        ZonedDateTime next = time.with(start);
        while (!next.isAfter(time) || !isWeekday(next)) {
            next = next.plusDays(1);
        }
        return millis(next);
    }

    private static boolean isWeekday(ZonedDateTime time) {
        return time.getDayOfWeek() != DayOfWeek.SATURDAY && time.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    private static ZonedDateTime at(long millis) {
        return Instant.ofEpochMilli(millis).atZone(INDIA);
    }

    private static long millis(ZonedDateTime time) {
        return time.toInstant().toEpochMilli();
    }
}
