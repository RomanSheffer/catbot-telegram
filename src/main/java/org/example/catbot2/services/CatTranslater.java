package org.example.catbot2.services;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class CatTranslater {

    private final MeterRegistry meterRegistry;

    private static final Map<Character, String> CAT_MORSE = Map.ofEntries(

            Map.entry('А', "МяфМя"),
            Map.entry('Е', "Мяф"),
            Map.entry('Ё', "МяфМяяу"),
            Map.entry('И', "МяфМяф"),
            Map.entry('О', "Мяяу"),
            Map.entry('У', "МяфМяфМя"),
            Map.entry('Ы', "МяМяфМяяу"),
            Map.entry('Э', "МяфМяяуМяф"),
            Map.entry('Ю', "МяфМяфМяяу"),
            Map.entry('Я', "МяфМяМяяу"),

            Map.entry('Б', "МяМяфМяф"),
            Map.entry('В', "МяфМяМя"),
            Map.entry('Г', "МяяуМяф"),
            Map.entry('Д', "МяМяфМя"),
            Map.entry('Ж', "МяфМяфМяфМя"),
            Map.entry('З', "МяяуМяфМяф"),
            Map.entry('Й', "МяфМяМяМя"),
            Map.entry('К', "МяМяф"),
            Map.entry('Л', "МяфМяМяф"),
            Map.entry('М', "МяМя"),
            Map.entry('Н', "Мя"),
            Map.entry('П', "МяфМяМяфМяф"),
            Map.entry('Р', "МяфМяМяфМя"),
            Map.entry('С', "МяфМяфМяф"),
            Map.entry('Т', "МяяуМя"),
            Map.entry('Ф', "МяфМяфМяМяф"),
            Map.entry('Х', "МяфМяфМяфМяф"),
            Map.entry('Ц', "МяМяфМяМяф"),
            Map.entry('Ч', "МяяуМяяуМяф"),
            Map.entry('Ш', "МяяуМяяу"),
            Map.entry('Щ', "МяяуМяяуМя"),
            Map.entry('Ъ', "МяМяяуМяМяяу"),
            Map.entry('Ь', "МяМяфМяфМя"),

            Map.entry('0', "МяяуМяяуМяяу"),
            Map.entry('1', "МяфМяяуМяяу"),
            Map.entry('2', "МяфМяфМяяуМяяу"),
            Map.entry('3', "МяфМяфМяфМяяу"),
            Map.entry('4', "МяфМяфМяфМяфМяяу"),
            Map.entry('5', "МяфМяфМяфМяфМяф"),
            Map.entry('6', "МяяуМяфМяфМяф"),
            Map.entry('7', "МяяуМяяуМяфМяф"),
            Map.entry('8', "МяяуМяяуМяяуМяф"),
            Map.entry('9', "МяяуМяяуМяяуМяяу"),

            Map.entry('?', "Мямиу"),
            Map.entry('!', "Мямииу"),
            Map.entry(',', "Мямиииу"),
            Map.entry('.', "Мямииииу"),
            // Разделитель слов
            Map.entry(' ', "*мур*")
    );
    private static final char REGEX = '#';
    private static final String UNKNOWN_LETTER = "пшш";


    private static final Map<String, Character> DECODE_CAT_MORSE = CAT_MORSE.entrySet()
            .stream()
            .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));

    private String humanToCat(String message) {

        log.info("запускаем метод humanToCat, шифрование ");
        if (message == null || message.isBlank()) {
            return "";
        }

        String upperMessage = message.toUpperCase();
        StringBuilder answer = new StringBuilder();

        for (int i = 0; i < upperMessage.length(); i++) {

            char letter = upperMessage.charAt(i);

            if (CAT_MORSE.containsKey(letter)) {
                answer.append(CAT_MORSE.get(letter)).append(REGEX);

            } else {
                answer.append(UNKNOWN_LETTER).append(REGEX);
                meterRegistry.counter("catbot.hiss_to_unknown_letter").increment();
            }
        }
        return answer.toString();
    }

    private String catToHuman(String message) {

        log.info("запускаем метод catToHuman, дешифровка ");

        if (message == null || message.isBlank()) {
            return "";
        }
        int index = 0;
        StringBuilder answer = new StringBuilder();

        for (int i = 0; i < message.length(); i++) {

            if (REGEX == message.charAt(i)) {

                char foundChar = DECODE_CAT_MORSE.getOrDefault(message.substring(index, i), '?');
                answer.append(foundChar);
                index = i + 1;
            }

        }
        return answer.toString();
    }

    public  String directionTranslateAnalyze(String message) {

        log.info("запускаем метод directionTranslateAnalyze, анализ направления перевода ");


        if (message == null || message.isBlank()) {
            return "";
        }

        if (message.startsWith("Мя") && message.endsWith(Character.toString(REGEX))) {
            meterRegistry.counter("catbot.translations", "direction", "cat_to_human").increment();
            return catToHuman(message);
        }
        meterRegistry.counter("catbot.translations", "direction", "human_to_cat").increment();
        return humanToCat(message);
    }


}
