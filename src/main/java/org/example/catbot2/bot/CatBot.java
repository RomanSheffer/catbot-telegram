package org.example.catbot2.bot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.catbot2.services.BotService;
import org.example.catbot2.services.CatTranslater;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;

@Component
@Slf4j
@RequiredArgsConstructor
public class CatBot implements LongPollingSingleThreadUpdateConsumer {

    private final TelegramSenderService telegramSenderService;

    private final BotService botService;
    private final CatTranslater catTranslater;

    @Value("${sayToAllCommand}")
    private String sayToAllCommand;


    @Override
    public void consume(Update update) {

        log.info("запускаем метод работы с полученным сообщением - consume ");

        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        Long chatId = update.getMessage().getChatId();
        String text = update.getMessage().getText();
        String answer;

        if (botService.isWaitingForReview(chatId)) {
            answer = botService.saveReview(chatId, text);
            telegramSenderService.sendMessage(chatId, answer);
            return;
        }
        if (botService.isWaitingForProjectReview(chatId)) {
            answer = botService.saveProjectReview(chatId, text);
            telegramSenderService.sendMessage(chatId, answer);
            return;
        }
        if (text.startsWith(sayToAllCommand)) {
            answer = botService.sayToAll(chatId, text);
            telegramSenderService.sendMessage(chatId, answer);
            return;
        }

        switch (text) {
            case "/start" -> answer = botService.tryRegistration(chatId);

            case "отправить отзыв" -> answer = botService.startReviewMode(chatId);

            case "об авторе" -> answer = "Роман Шеффер и забавный проект котячного переводчика ";

            case "перевести" -> answer = "отправь мне текст и я пришлю перевод :)";

            case "отзыв о др проектах" -> answer = botService.startProjectsReviewMode(chatId);

            default -> {

                if (!botService.isRegistered(chatId)) {
                    answer = "для начала необходимо зарегестрироваться ";
                } else {
                    answer = catTranslater.directionTranslateAnalyze(text);
                }
            }
        }
        telegramSenderService.sendMessage(chatId, answer);

    }
}







