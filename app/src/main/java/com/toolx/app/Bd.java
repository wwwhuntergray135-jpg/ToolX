package com.toolx.app;

import java.util.Calendar;
import java.util.GregorianCalendar;

/** Bangladesh-specific calculations. */
public final class Bd {
    public static final String[] LAND_NAMES = {"শতাংশ", "কাঠা", "বিঘা", "একর", "বর্গফুট", "বর্গমিটার"};
    public static final double[] LAND_SQFT = {435.6, 720, 14400, 43560, 1, 10.7639104};
    public static final double GRAM_PER_VORI = 11.664;

    private static final String[] MONTHS = {"বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"};

    // BERC residential LT-A rates, from the June 2026 billing month
    public static final double DEMAND_PER_KW = 42;
    private static final double[] SLAB_END = {75, 200, 300, 400, 600, Double.MAX_VALUE};
    private static final double[] SLAB_RATE = {5.26, 8.50, 9.10, 9.62, 15.01, 17.35};

    public static double energyCharge(double units) {
        if (units <= 50) return units * 4.63; // lifeline rate
        double total = 0, start = 0;
        for (int i = 0; i < SLAB_END.length && units > start; i++) {
            total += (Math.min(units, SLAB_END[i]) - start) * SLAB_RATE[i];
            start = SLAB_END[i];
        }
        return total;
    }

    public static double emi(double loan, double yearlyPercent, double months) {
        double r = yearlyPercent / 1200;
        return r == 0 ? loan / months : loan * r / (1 - Math.pow(1 + r, -months));
    }

    /** Deposit at the start of each month, compounded monthly. */
    public static double savings(double deposit, double yearlyPercent, double months) {
        double r = yearlyPercent / 1200;
        return r == 0 ? deposit * months : deposit * (Math.pow(1 + r, months) - 1) / r * (1 + r);
    }

    public static double zakat(double net, double nisab) { return net >= nisab ? net * 0.025 : 0; }

    /** Revised Bangladesh calendar (2019): 1 Boishakh is 14 April. */
    public static String banglaDate(Calendar date) {
        int y = date.get(Calendar.YEAR), m = date.get(Calendar.MONTH), d = date.get(Calendar.DAY_OF_MONTH);
        boolean before = m < Calendar.APRIL || (m == Calendar.APRIL && d < 14);
        int startYear = before ? y - 1 : y;
        GregorianCalendar day = new GregorianCalendar(startYear, Calendar.APRIL, 14, 12, 0);
        GregorianCalendar target = new GregorianCalendar(y, m, d, 12, 0);
        int passed = 0;
        while (day.before(target) && (day.get(Calendar.YEAR) != y
                || day.get(Calendar.DAY_OF_YEAR) != target.get(Calendar.DAY_OF_YEAR))) {
            day.add(Calendar.DATE, 1);
            passed++;
        }
        boolean leap = new GregorianCalendar().isLeapYear(startYear + 1);
        int[] len = {31, 31, 31, 31, 31, 31, 30, 30, 30, 30, leap ? 30 : 29, 30};
        int month = 0;
        while (passed >= len[month]) passed -= len[month++];
        return digits(passed + 1) + " " + MONTHS[month] + " " + digits(startYear - 593);
    }

    private static String digits(int n) {
        StringBuilder b = new StringBuilder();
        for (char c : String.valueOf(n).toCharArray()) b.append((char) ('০' + c - '0'));
        return b.toString();
    }
}
