package com.suriya.expensetracker;

import java.util.*;

/** Which earlier selection applies to a month, and which credit in that month looks like it. */
final class SalaryRules {
    static final String MODE_PREFIX = "salary_mode_";
    private static final String PERIOD = "[0-9]{4}-(0[1-9]|1[0-2])";
    static String mostRecentPeriod(Set<String> keys, String month) {
        if (month == null || !month.matches(PERIOD))
            throw new IllegalArgumentException("Invalid salary month");
        String result = null;
        for (String key : keys) {
            if (!key.startsWith(MODE_PREFIX)) continue;
            String period = key.substring(MODE_PREFIX.length());
            if (!period.matches(PERIOD) || period.compareTo(month) > 0) continue;
            if (result == null || period.compareTo(result) > 0) result = period;
        }
        return result;
    }

    /** The payer's name without reference numbers; blank when it says too little to compare. */
    static String payer(String title) {
        if (title == null) return "";
        StringBuilder out = new StringBuilder();
        for (String word : title.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
            if (!word.isEmpty() && !word.matches(".*[0-9].*")) out.append(out.length() > 0 ? " " : "").append(word);
        String name = out.toString();
        return name.length() < 6 || name.equals("sms transaction") || name.equals("bank transaction") ? "" : name;
    }

    static final class Credit {
        final long id, amount; final boolean sameMessage; final String payer;
        Credit(long id, long amount, boolean sameMessage, String payer) { this.id = id; this.amount = amount; this.sameMessage = sameMessage; this.payer = payer; }
    }

    /**
     * Credits must already be from the selected bank. Tries the same SMS wording and amount, then the
     * same amount, then the same payer within a quarter of the amount. Two candidates mean no match.
     */
    static long match(List<Credit> credits, long amount, String payer) {
        for (int step = 0; step < 3; step++) {
            long found = -1; int count = 0;
            for (Credit c : credits) {
                boolean fits = step == 0 ? c.sameMessage && c.amount == amount
                    : step == 1 ? c.amount == amount
                    : !payer.isEmpty() && payer.equals(c.payer) && Math.abs(c.amount - amount) * 4 <= amount;
                if (fits) { found = c.id; count++; }
            }
            if (count > 0) return count == 1 ? found : -1;
        }
        return -1;
    }
}
