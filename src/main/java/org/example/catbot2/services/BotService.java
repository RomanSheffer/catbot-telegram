package org.example.catbot2.services;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.catbot2.model.ChatIdEntity;
import org.example.catbot2.repository.ChatIdRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor

public class BotService {

    private final ChatIdRepository chatIdRepository;
    private final MeterRegistry meterRegistry;

    private final Set<Long> waitingForReview = ConcurrentHashMap.newKeySet();

    @Transactional
    public String saveReview(Long chatId, String text) {

        log.info("запуск метода сохранения отзыва saveReview");

        Optional<ChatIdEntity> foundChatEntity = chatIdRepository.findByChatId(chatId);
          if ( foundChatEntity.isEmpty()){
              return "сначала необходимо зарегестрироваться в боте ";
          }

        foundChatEntity.get().setReview(text);
        return "ваш отзыв сохранен :)";
    }

    @Transactional
    public String tryRegistration(Long chatId){

        if(chatIdRepository.existsByChatId(chatId)){
            return "вы уже зарегестрированы в нашем боте!";
        }
        ChatIdEntity newChatEntity = new ChatIdEntity();
        newChatEntity.setChatId(chatId);

        chatIdRepository.save(newChatEntity);
        meterRegistry.counter("catbot.registration_in_cat_bot").increment();

        return "Поздравляем, Вы успешно зарегестрированы !";

    }

    @Transactional(readOnly = true)
    public boolean isRegistered(Long chatId){
        return chatIdRepository.existsByChatId(chatId);
    }

    @Transactional(readOnly = true)
    public String startReviewMode(Long chatId){
        if(!chatIdRepository.existsByChatId(chatId)){
            return "для начала необходимо зарегестрироваться";
        }
        waitingForReview.add(chatId);
        return "Напиши текст своего отзыва следующим сообщением:";
    }


    public boolean isWaitingForReview(Long chatId){

        return waitingForReview.remove(chatId);
    }
}
