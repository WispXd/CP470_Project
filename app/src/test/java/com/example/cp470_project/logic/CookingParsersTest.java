package com.example.cp470_project.logic;

import com.example.cp470_project.logic.VoiceCommandParser.Command;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class CookingParsersTest {

    @Test
    public void stepTimer_findsMinutesHoursAndRanges() {
        assertEquals(20, StepTimerParser.parseMinutes("Simmer for 20 minutes until tender."));
        assertEquals(1, StepTimerParser.parseMinutes("Fry for 1 minute."));
        assertEquals(4, StepTimerParser.parseMinutes("Cook 3-4 mins per side."));
        assertEquals(90, StepTimerParser.parseMinutes("Roast for 1.5 hours"));
        assertEquals(15, StepTimerParser.parseMinutes("Bake 10 to 15 minutes"));
    }

    @Test
    public void stepTimer_ignoresStepsWithoutDuration() {
        assertEquals(0, StepTimerParser.parseMinutes("Crack 3 eggs into a bowl."));
        assertEquals(0, StepTimerParser.parseMinutes("Warm the tortillas for 30 seconds."));
        assertEquals(0, StepTimerParser.parseMinutes(null));
    }

    @Test
    public void voice_recognisesCommands() {
        assertEquals(Command.NEXT, VoiceCommandParser.parse("Next step please"));
        assertEquals(Command.PREVIOUS, VoiceCommandParser.parse("go back"));
        assertEquals(Command.REPEAT, VoiceCommandParser.parse("can you repeat that"));
        assertEquals(Command.START_TIMER, VoiceCommandParser.parse("start the timer"));
        assertEquals(Command.STOP, VoiceCommandParser.parse("stop"));
        assertEquals(Command.UNKNOWN, VoiceCommandParser.parse("banana"));
    }

    @Test
    public void voice_usesFirstUnderstoodAlternative() {
        assertEquals(Command.NEXT, VoiceCommandParser.parse(Arrays.asList("text", "next")));
    }
}
