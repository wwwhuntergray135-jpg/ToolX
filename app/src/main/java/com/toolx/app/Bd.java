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
