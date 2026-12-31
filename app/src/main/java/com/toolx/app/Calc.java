package com.toolx.app;

/** Small expression evaluator: + - * / % and parentheses. */
public final class Calc {
    private final String s;
    private int i;
    private Calc(String s) { this.s = s.replace(" ", ""); }

    public static double eval(String text) {
        Calc c = new Calc(text);
        double v = c.sum();
        if (c.i != c.s.length()) throw new IllegalArgumentException("Bad input");
        return v;
    }
    private boolean eat(char ch) {
        if (i < s.length() && s.charAt(i) == ch) { i++; return true; }
        return false;
    }
    private double sum() {
        double v = product();
        while (true) {
            if (eat('+')) v += product();
            else if (eat('-')) v -= product();
            else return v;
        }
    }
    private double product() {
        double v = unary();
        while (true) {
            if (eat('*')) v *= unary();
            else if (eat('/')) v /= unary();
            else return v;
        }
    }
    private double unary() {
        if (eat('-')) return -unary();
        if (eat('+')) return unary();
        double v;
        if (eat('(')) {
            v = sum();
            if (!eat(')')) throw new IllegalArgumentException("Missing )");
        } else {
            int start = i;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            v = Double.parseDouble(s.substring(start, i));
        }
        while (eat('%')) v /= 100;
        return v;
    }
}
