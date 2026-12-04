package org.example.catbot2.bot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class TelegramSenderService {

    private final TelegramClient telegramClient;

    public void sendMessage(Long chatId, String message) {

        KeyboardRow row = new KeyboardRow();
        row.add("отправить отзыв");
        row.add("перевести");
        KeyboardRow row1 = new KeyboardRow();
        row1.add("об авторе");
        row1.add("отзыв о др проектах");

        ReplyKeyboardMarkup keyboard = ReplyKeyboardMarkup.builder()
                .keyboard(List.of(row,row1))
                .resizeKeyboard(true)
                .build();

        log.info("вызываем метод генерации и отправляем сообщение через sendMessage");
        SendMessage sendMessage = SendMessage.builder()
                .chatId(chatId)
                .text(message)
                .replyMarkup(keyboard)
                .build();
        try {
            telegramClient.execute(sendMessage);
        } catch (TelegramApiException e) {
            log.error("ошибка отправки сообщения в чат {} : {}", chatId, e.getMessage());
        }
    }
}
