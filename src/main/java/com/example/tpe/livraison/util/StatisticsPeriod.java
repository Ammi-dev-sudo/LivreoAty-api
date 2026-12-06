package com.example.tpe.livraison.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Raccourci de filtrage temporel des statistiques (jour, semaine, mois).
 * Permet d'exprimer "par jour / semaine / mois" sans calculer explicitement
 * les bornes {@code from} et {@code to}.
 */
public enum StatisticsPeriod {
    JOUR,
    SEMAINE,
    MOIS;

    /**
     * Borne inférieure effective : {@code from} s'il est fourni, sinon le début de
     * la période demandée (le jour même, le lundi de la semaine, le 1er du mois).
     */
    public static LocalDate resolveFrom(StatisticsPeriod period, LocalDate from, LocalDate reference) {
        if (from != null || period == null) {
            return from;
        }
        return switch (period) {
            case JOUR -> reference;
            case SEMAINE -> reference.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MOIS -> reference.withDayOfMonth(1);
        };
    }

    /**
     * Borne supérieure effective : {@code to} s'il est fourni, sinon la date de
     * référence (aujourd'hui) lorsque une période est demandée.
     */
    public static LocalDate resolveTo(StatisticsPeriod period, LocalDate to, LocalDate reference) {
        if (to != null || period == null) {
            return to;
        }
        return reference;
    }
}
