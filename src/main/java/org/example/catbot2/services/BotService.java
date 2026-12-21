package org.example.catbot2.services;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.example.catbot2.bot.TelegramSenderService;
import org.example.catbot2.model.ChatIdEntity;
import org.example.catbot2.model.ReviewEntity;
import org.example.catbot2.repository.ChatIdRepository;
import org.example.catbot2.repository.ReviewEntityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotService {

    private final ChatIdRepository chatIdRepository;
    private final ReviewEntityRepository reviewEntityRepository;
    private final TelegramSenderService senderService;
    private final MeterRegistry meterRegistry;

    private final Set<Long> waitingForReview = ConcurrentHashMap.newKeySet();
    private final Set<Long> waitingForProjectReview = ConcurrentHashMap.newKeySet();

    @Value("${sayToAllCommand}")
    private  String sayToAllCommand;

    @Value("${adminId}")
    private  Long adminId;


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
    public String saveProjectReview(Long chatId, String text) {

        log.info("запуск метода сохранения отзыва о других проектах saveProjectReview ");

        Optional<ChatIdEntity> foundChatEntity = chatIdRepository.findByChatId(chatId);
        if ( foundChatEntity.isEmpty()){
            return "сначала необходимо зарегестрироваться в боте ";
        }
        ReviewEntity review = new ReviewEntity();
        review.setChatIdEntity(foundChatEntity.get());
        review.setReview(text);
        reviewEntityRepository.save(review);

        return "ваш отзыв сохранен =^..^=";
    }


    @Transactional
    public String tryRegistration(Long chatId){

        log.info("запуск метода проверки регистрации tryRegistration ");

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
        log.info("запуск метода входа в режим отзыва  startReviewMode ");
        if(!chatIdRepository.existsByChatId(chatId)){
            return "для начала необходимо зарегестрироваться";
        }
        waitingForReview.add(chatId);
        return "Напиши текст своего отзыва следующим сообщением:";
    }

    @Transactional(readOnly = true)
    public String startProjectsReviewMode(Long chatId){
        log.info("запуск метода входа в режим отзыва  startProjectsReviewMode ");

        if(!chatIdRepository.existsByChatId(chatId)){
            return "для начала необходимо зарегестрироваться";
        }
        waitingForProjectReview.add(chatId);
        return "Напиши текст своего отзыва о  других моего создателя проетах следующим сообщением:";
    }


    public String sayToAll(Long chatId, String text){
        log.info("запуск административной команды обращения ко всем sayToAll");

        if (!chatId.equals(adminId)){
            return "мяф ? так может только мой создатель =^..^=";
        }
        String readyText = text.replaceFirst(sayToAllCommand, "");
        List<Long> allChatIds = chatIdRepository.findAllChatIds();

        for (Long id : allChatIds){
            try {
                senderService.sendMessage(id, readyText);
                Thread.sleep(30);
            }catch (InterruptedException e){
                Thread.currentThread().interrupt();
                log.warn("рассылка была прервана -------");
                break;
            }catch (Exception e){
                log.warn("не удалось отправить сообщение в чат {} {} ", id, e.getMessage());
            }
        }
        return "готово, создатель =^..^=";
    }


    public boolean isWaitingForReview(Long chatId){
        log.info("флаг  режима отзыва  isWaitingForReview ");
        return waitingForReview.remove(chatId);
    }
    public boolean isWaitingForProjectReview(Long chatId){
        log.info("флаг  режима отзыва  isWaitingForProjectReview ");
        return waitingForProjectReview.remove(chatId);
    }

}
