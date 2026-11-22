package org.example.catbot2.config;


import lombok.extern.slf4j.Slf4j;
import org.example.catbot2.bot.CatBot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Slf4j
@Configuration
public class BotConfiguration {

    @Bean
    public TelegramClient telegramClient(@Value("${bot.token}") String botToken) {
        return new OkHttpTelegramClient(botToken);
    }

    @Bean
    TelegramBotsLongPollingApplication telegramBotsLongPollingApplication(@Value("${bot.token}") String botToken, CatBot catBot) throws Exception {
        log.info("запуск бина бота");
        TelegramBotsLongPollingApplication api = new TelegramBotsLongPollingApplication();
        api.registerBot(botToken, catBot);
        return api;
    }

}
