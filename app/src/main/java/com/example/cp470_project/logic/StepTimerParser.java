package com.example.cp470_project.logic;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds a cooking duration such as "simmer for 20 minutes" in a step so we can offer a timer. */
public final class StepTimerParser {

    private static final String NUMBER = "(\\d+(?:\\.\\d+)?)";
    private static final Pattern DURATION = Pattern.compile(
            NUMBER + "\\s*(?:(?:-|to)\\s*" + NUMBER + ")?\\s*(minutes?|mins?|hours?|hrs?)\\b");

    private StepTimerParser() {
    }

    /** @return minutes for the first duration in the text (upper bound for ranges), or 0. */
    public static int parseMinutes(String step) {
        if (step == null) {
            return 0;
        }
        Matcher m = DURATION.matcher(step.toLowerCase(Locale.ROOT));
        if (!m.find()) {
            return 0;
        }
        String amount = m.group(2) != null ? m.group(2) : m.group(1);
        String unit = m.group(3);
        double value = Double.parseDouble(amount);
        if (unit != null && unit.startsWith("h")) {
            value *= 60;
        }
        return (int) Math.round(value);
    }
}
