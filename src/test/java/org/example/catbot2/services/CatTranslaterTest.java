package org.example.catbot2.services;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CatTranslaterTest {


    private MeterRegistry meterRegistry;
    private CatTranslater catTranslater;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        catTranslater = new CatTranslater(meterRegistry);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    @DisplayName("Возвращает пустую строку и не инкрементит метрики для null или пустого текста")
    void directionTranslateAnalyze_whenNullOrBlank_shouldReturnEmptyAndNotIncrementMetrics(String input) {
        String result = catTranslater.directionTranslateAnalyze(input);

        assertEquals("", result);
        assertEquals(0, meterRegistry.getMeters().size());
    }

    @ParameterizedTest(name = "Перевод на кошачий: \"{0}\" -> \"{1}\"")
    @CsvSource({
            "'Кот !', 'МяМяф#Мяяу#МяяуМя#*мур*#Мямииу#'",
            "'Мяу',   'МяМя#МяфМяМяяу#МяфМяфМя#'",
            "'К#',    'МяМяф#пшш#'"
    })
    @DisplayName("Переводит человеческий текст на кошачий (включая пограничные случаи с 'Мя' и '#')")
    void directionTranslateAnalyze_whenHumanText_shouldEncodeToCatMorse(String input, String expected) {
        String result = catTranslater.directionTranslateAnalyze(input);

        assertEquals(expected, result);
        assertEquals(1.0, meterRegistry.counter("catbot.translations", "direction", "human_to_cat").count());
        assertEquals(0.0, meterRegistry.counter("catbot.translations", "direction", "cat_to_human").count());
    }

    @Test
    @DisplayName("Заменяет неизвестные символы на 'пшш#' и увеличивает счетчик шипения")
    void directionTranslateAnalyze_whenUnknownSymbols_shouldReplaceWithHissAndIncrementCounter() {

        String result = catTranslater.directionTranslateAnalyze("A@О");

        assertEquals("пшш#пшш#Мяяу#", result);
        assertEquals(1.0, meterRegistry.counter("catbot.translations", "direction", "human_to_cat").count());
        assertEquals(2.0, meterRegistry.counter("catbot.hiss_to_unknown_letter").count());
    }

    @Test
    @DisplayName("Расшифровывает корректный кошачий текст обратно в верхний регистр")
    void directionTranslateAnalyze_whenValidCatMorse_shouldDecodeToHuman() {
        String catMessage = "МяМяф#Мяяу#МяяуМя#*мур*#Мямииу#";

        String result = catTranslater.directionTranslateAnalyze(catMessage);

        assertEquals("КОТ !", result);
        assertEquals(1.0, meterRegistry.counter("catbot.translations", "direction", "cat_to_human").count());
    }

    @Test
    @DisplayName("Подставляет '?' при расшифровке неизвестного кошачьего слова")
    void directionTranslateAnalyze_whenUnknownCatToken_shouldDecodeAsQuestionMark() {

        String catMessage = "МяМяф#пшш#МяяуМя#";

        String result = catTranslater.directionTranslateAnalyze(catMessage);

        assertEquals("К?Т", result);
        assertEquals(1.0, meterRegistry.counter("catbot.translations", "direction", "cat_to_human").count());
    }

    @Test
    @DisplayName("Считает текст человеческим, если он начинается на 'Мя', но не заканчивается на '#'")
    void directionTranslateAnalyze_whenStartsWithMyaWithoutHashAtEnd_shouldTreatAsHuman() {

        String result = catTranslater.directionTranslateAnalyze("Мяу");

        assertEquals("МяМя#МяфМяМяяу#МяфМяфМя#", result);
        assertEquals(1.0, meterRegistry.counter("catbot.translations", "direction", "human_to_cat").count());
        assertEquals(0.0, meterRegistry.counter("catbot.translations", "direction", "cat_to_human").count());
    }

    @Test
    @DisplayName("Считает текст человеческим, если он заканчивается на '#', но не начинается на 'Мя'")
    void directionTranslateAnalyze_whenEndsWithHashWithoutMyaAtStart_shouldTreatAsHuman() {

        String result = catTranslater.directionTranslateAnalyze("К#");

        assertEquals("МяМяф#пшш#", result);
        assertEquals(1.0, meterRegistry.counter("catbot.translations", "direction", "human_to_cat").count());
        assertEquals(1.0, meterRegistry.counter("catbot.hiss_to_unknown_letter").count());
    }

}