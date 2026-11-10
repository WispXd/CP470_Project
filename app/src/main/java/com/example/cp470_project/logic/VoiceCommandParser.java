package com.example.cp470_project.logic;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Turns recognised speech into a cooking-mode command. */
public final class VoiceCommandParser {

    public enum Command { NEXT, PREVIOUS, REPEAT, START_TIMER, STOP, UNKNOWN }

    private static final Pattern TIMER = Pattern.compile("\\btimer\\b");
    private static final Pattern PREVIOUS = Pattern.compile("\\b(back|previous|before|last step)\\b");
    private static final Pattern NEXT = Pattern.compile("\\b(next|forward|continue|done|okay next)\\b");
    private static final Pattern REPEAT = Pattern.compile("\\b(repeat|again|what|say that)\\b");
    private static final Pattern STOP = Pattern.compile("\\b(stop|quiet|pause|shut up|be quiet)\\b");

    private VoiceCommandParser() {
    }

    public static Command parse(String spoken) {
        if (spoken == null) {
            return Command.UNKNOWN;
        }
        String s = spoken.toLowerCase(Locale.ROOT);
        if (TIMER.matcher(s).find()) return Command.START_TIMER;
        if (PREVIOUS.matcher(s).find()) return Command.PREVIOUS;
        if (NEXT.matcher(s).find()) return Command.NEXT;
        if (REPEAT.matcher(s).find()) return Command.REPEAT;
        if (STOP.matcher(s).find()) return Command.STOP;
        return Command.UNKNOWN;
    }

    /** Speech recognisers return several guesses; use the first one we understand. */
    public static Command parse(List<String> alternatives) {
        if (alternatives != null) {
            for (String alt : alternatives) {
                Command c = parse(alt);
                if (c != Command.UNKNOWN) {
                    return c;
                }
            }
        }
        return Command.UNKNOWN;
    }
}
