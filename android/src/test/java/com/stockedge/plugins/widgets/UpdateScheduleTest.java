package com.stockedge.plugins.widgets;

import static org.junit.Assert.assertEquals;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.Test;

public class UpdateScheduleTest {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    // 2026-12-31 is a Thursday, 2027-01-02 a Saturday.
    private static long millis(String time) {
        return LocalDateTime.parse(time).atZone(INDIA).toInstant().toEpochMilli();
    }

    private static void assertStocks(String expected, String lastTry, String now) {
        assertTime(expected, UpdateSchedule.nextStocksUpdate(millis(lastTry), millis(now)));
    }

    private static void assertFiiDii(String expected, String figures, String lastTry, String now) {
        assertTime(expected, UpdateSchedule.nextFiiDiiUpdate(
            LocalDate.parse(figures), millis(lastTry), millis(now)));
    }

    private static void assertTime(String expected, long actual) {
        assertEquals(LocalDateTime.parse(expected),
            Instant.ofEpochMilli(actual).atZone(INDIA).toLocalDateTime());
    }

    @Test
    public void stocksUpdateEvery5MinutesInMarketTime() {
        assertStocks("2026-12-31T11:05:00", "2026-12-31T11:00:00", "2026-12-31T11:00:00");
        assertStocks("2026-12-31T11:05:00", "2026-12-31T11:00:00", "2026-12-31T11:03:00");
        assertStocks("2026-12-31T09:20:00", "2026-12-31T09:15:00", "2026-12-31T09:15:00");
    }

    @Test
    public void stocksUpdateForTheLastTimeWhenTheMarketCloses() {
        assertStocks("2026-12-31T15:30:00", "2026-12-31T15:27:00", "2026-12-31T15:27:00");
        assertStocks("2027-01-01T09:15:00", "2026-12-31T15:30:00", "2026-12-31T15:30:00");
        assertStocks("2027-01-01T09:15:00", "2026-12-31T15:30:04", "2026-12-31T15:30:04");
    }

    @Test
    public void stocksDoNotUpdateOutsideMarketTime() {
        assertStocks("2027-01-01T09:15:00", "2026-12-31T13:00:00", "2026-12-31T18:00:00");
        assertStocks("2026-12-31T09:15:00", "2026-12-30T15:30:00", "2026-12-31T03:00:00");
        assertStocks("2027-01-04T09:15:00", "2027-01-01T15:30:00", "2027-01-01T15:31:00");
        assertStocks("2027-01-04T09:15:00", "2027-01-01T15:30:00", "2027-01-02T11:00:00");
    }

    @Test
    public void fiiDiiWaitsForTheNextDayOnceItHasTheFigures() {
        assertFiiDii("2026-12-31T16:00:00", "2026-12-30", "2026-12-30T19:00:00", "2026-12-31T11:00:00");
        assertFiiDii("2027-01-01T16:00:00", "2026-12-31", "2026-12-31T19:00:00", "2026-12-31T19:00:00");
        assertFiiDii("2027-01-04T16:00:00", "2027-01-01", "2027-01-01T19:00:00", "2027-01-02T12:00:00");
    }

    @Test
    public void fiiDiiLooksForTheFiguresUntilTheyArePublished() {
        assertFiiDii("2026-12-31T17:00:00", "2026-12-30", "2026-12-30T19:00:00", "2026-12-31T17:00:00");
        assertFiiDii("2026-12-31T17:30:00", "2026-12-30", "2026-12-31T17:00:00", "2026-12-31T17:00:00");
        assertFiiDii("2027-01-01T00:10:00", "2026-12-30", "2026-12-31T23:50:00", "2027-01-01T00:10:00");
        assertFiiDii("2027-01-01T16:00:00", "2026-12-30", "2027-01-01T00:10:00", "2027-01-01T00:10:00");
    }

    @Test
    public void downloadsAtOnceWhenThereIsNoData() {
        long now = millis("2027-01-02T03:00:00");
        assertEquals(now, UpdateSchedule.nextStocksUpdate(0, now));
        assertEquals(now, UpdateSchedule.nextFiiDiiUpdate(null, 0, now));
    }
}
