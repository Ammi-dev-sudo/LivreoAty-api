package com.example.tpe.livraison.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class StatisticsPeriodTest {

    @Test
    void resolvesDayWeekMonthRanges() {
        LocalDate reference = LocalDate.of(2026, 10, 14);

        assertThat(StatisticsPeriod.resolveFrom(StatisticsPeriod.JOUR, null, reference)).isEqualTo(reference);
        assertThat(StatisticsPeriod.resolveFrom(StatisticsPeriod.SEMAINE, null, reference))
                .isEqualTo(LocalDate.of(2026, 10, 12));
        assertThat(StatisticsPeriod.resolveFrom(StatisticsPeriod.MOIS, null, reference))
                .isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(StatisticsPeriod.resolveTo(StatisticsPeriod.MOIS, null, reference)).isEqualTo(reference);
    }

    @Test
    void explicitBoundsTakePrecedence_overPeriod() {
        LocalDate reference = LocalDate.of(2026, 10, 14);
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);

        assertThat(StatisticsPeriod.resolveFrom(StatisticsPeriod.JOUR, from, reference)).isEqualTo(from);
        assertThat(StatisticsPeriod.resolveTo(StatisticsPeriod.JOUR, to, reference)).isEqualTo(to);
        assertThat(StatisticsPeriod.resolveFrom(null, null, reference)).isNull();
        assertThat(StatisticsPeriod.resolveTo(null, null, reference)).isNull();
    }
}
