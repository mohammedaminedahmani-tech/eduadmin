package org.sid.dto;

import java.math.BigDecimal;
import java.util.List;

/** Tableau de bord adapté au rôle : des chiffres clés et des graphiques. */
public record DashboardDto(String academicYear, List<Indicator> indicators, List<Chart> charts) {

    public enum ChartType { BAR, DOUGHNUT }

    /** unit : "MAD" pour un montant, null pour un simple nombre. */
    public record Indicator(String label, BigDecimal value, String unit) {
    }

    public record Chart(String title, ChartType type, String unit, List<Point> points) {
    }

    public record Point(String label, BigDecimal value) {
    }
}
