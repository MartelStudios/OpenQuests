package com.martelstudios.opendialogues.time;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.validation.Validators;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * A span of days, once or repeated every week, month or year, such as December 1 to January 5.
 * Both ends are whole days: from 00:00 of {@code From} to the end of {@code To}. A {@code To}
 * before {@code From} runs over into the next week, month or year.
 */
// shortcut: copy of OpenQuests core.time.Period, merge into a shared module if a third user appears
public final class Period {

    public static final BuilderCodec<Period> CODEC = BuilderCodec.builder(Period.class, Period::new)
                                                                 .append(new KeyedCodec<>("Repeat", new EnumCodec<>(Repeat.class), true), (period, repeat) -> period.repeat = repeat, period -> period.repeat)
                                                                 .addValidator(Validators.nonNull())
                                                                 .documentation("How the period comes back: None, Weekly, Monthly or Yearly.")
                                                                 .add()
                                                                 .append(new KeyedCodec<>("From", Codec.STRING, true), (period, from) -> period.from = from, period -> period.from)
                                                                 .addValidator(Validators.nonNull())
                                                                 .documentation("First day: a date (2026-12-19), a day of the month (1), a day of the week (Friday) or a month and day (12-01).")
                                                                 .add()
                                                                 .append(new KeyedCodec<>("To", Codec.STRING, true), (period, to) -> period.to = to, period -> period.to)
                                                                 .addValidator(Validators.nonNull())
                                                                 .documentation("Last day, included, written like From.")
                                                                 .add()
                                                                 .validator((period, results) -> {
                                                                     String problem = period.problem();
                                                                     if (problem != null) results.fail(problem);
                                                                 })
                                                                 .documentation("A span of whole days, once or repeated every week, month or year.")
                                                                 .build();

    private Repeat repeat;

    private String from;

    private String to;

    private Period() {}

    /**
     * @return whether that moment falls inside an occurrence of the period, in that time zone.
     */
    public boolean contains(@Nonnull Instant at, @Nonnull ZoneId zone) {
        return occurrenceAt(at, zone) != null;
    }

    /**
     * @return the occurrence holding that moment, or {@code null} when it falls between two.
     */
    @Nullable
    public Occurrence occurrenceAt(@Nonnull Instant at, @Nonnull ZoneId zone) {
        LocalDate day = at.atZone(zone).toLocalDate();

        // An occurrence running over a boundary started in the unit before
        for (int shift = 0; shift >= -1; shift--) {
            LocalDate[] days = repeat.window(day, shift, from, to);
            Occurrence occurrence = new Occurrence(days[0].atStartOfDay(zone).toInstant(), days[1].plusDays(1).atStartOfDay(zone).toInstant());
            if (!at.isBefore(occurrence.start()) && at.isBefore(occurrence.end())) return occurrence;
        }
        return null;
    }

    @Nullable
    private String problem() {
        if (repeat == null || from == null || to == null) return null;

        try {
            LocalDate[] days = repeat.window(LocalDate.of(2000, 1, 1), 0, from, to);
            if (repeat == Repeat.NONE && days[1].isBefore(days[0])) return "To must not be before From";
            return null;
        } catch (RuntimeException e) {
            return "From and To must be written for Repeat " + repeat + ": " + repeat.format;
        }
    }

    /**
     * One run of the period: {@code start} included, {@code end} excluded.
     */
    public record Occurrence(@Nonnull Instant start, @Nonnull Instant end) {}

    /**
     * How a period comes back, each kind reading its own day format.
     */
    public enum Repeat {
        NONE("a date such as 2026-12-19") {
            @Override
            LocalDate[] window(LocalDate day, int shift, String from, String to) {
                return new LocalDate[] {LocalDate.parse(from), LocalDate.parse(to)};
            }
        },
        WEEKLY("a day of the week such as Friday") {
            @Override
            LocalDate[] window(LocalDate day, int shift, String from, String to) {
                LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(shift);
                DayOfWeek first = dayOfWeek(from);
                DayOfWeek last = dayOfWeek(to);
                LocalDate end = monday.plusDays(last.getValue() - 1);

                return new LocalDate[] {monday.plusDays(first.getValue() - 1), last.compareTo(first) < 0 ? end.plusWeeks(1) : end};
            }
        },
        MONTHLY("a day of the month from 1 to 31") {
            @Override
            LocalDate[] window(LocalDate day, int shift, String from, String to) {
                YearMonth month = YearMonth.from(day).plusMonths(shift);
                int first = dayOfMonth(from);
                int last = dayOfMonth(to);
                YearMonth endMonth = last < first ? month.plusMonths(1) : month;

                return new LocalDate[] {clamp(month, first), clamp(endMonth, last)};
            }
        },
        YEARLY("a month and day such as 12-01") {
            @Override
            LocalDate[] window(LocalDate day, int shift, String from, String to) {
                int year = day.getYear() + shift;
                MonthDay first = MonthDay.parse("--" + from);
                MonthDay last = MonthDay.parse("--" + to);

                // atYear turns February 29 into the 28th of a common year
                return new LocalDate[] {first.atYear(year), last.atYear(last.isBefore(first) ? year + 1 : year)};
            }
        };

        private final String format;

        Repeat(String format) {
            this.format = format;
        }

        /**
         * @return first and last day of the occurrence starting in the unit of {@code day}, moved
         * by {@code shift} units; throws on a day written in another format.
         */
        abstract LocalDate[] window(LocalDate day, int shift, String from, String to);

        private static DayOfWeek dayOfWeek(String text) {
            return DayOfWeek.valueOf(text.trim().toUpperCase(Locale.ROOT));
        }

        private static int dayOfMonth(String text) {
            int day = Integer.parseInt(text.trim());
            if (day < 1 || day > 31) throw new IllegalArgumentException("day of month " + day);
            return day;
        }

        private static LocalDate clamp(YearMonth month, int day) {
            return month.atDay(Math.min(day, month.lengthOfMonth()));
        }
    }
}
