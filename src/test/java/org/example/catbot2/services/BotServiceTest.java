package org.example.catbot2.services;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.example.catbot2.bot.TelegramSenderService;
import org.example.catbot2.model.ChatIdEntity;
import org.example.catbot2.model.ReviewEntity;
import org.example.catbot2.repository.ChatIdRepository;
import org.example.catbot2.repository.ReviewEntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BotServiceTest {

    @Mock
    private ChatIdRepository chatIdRepository;

    @Mock
    private ReviewEntityRepository reviewEntityRepository;

    @Mock
    private TelegramSenderService senderService;

    @Spy
    private MeterRegistry meterRegistry = new SimpleMeterRegistry();

    @InjectMocks
    private BotService botService;

    private static final Long USER_CHAT_ID = 1001L;
    private static final Long ADMIN_CHAT_ID = 9999L;
    private static final String SAY_TO_ALL_CMD = "/sayall ";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(botService, "sayToAllCommand", SAY_TO_ALL_CMD);
        ReflectionTestUtils.setField(botService, "adminId", ADMIN_CHAT_ID);
    }

    // --- 1. Регистрация ---

    @Test
    @DisplayName("Регистрирует нового пользователя, сохраняет сущность и увеличивает метрику")
    void tryRegistration_whenNewUser_shouldSaveAndIncrementMetric() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(false);

        String result = botService.tryRegistration(USER_CHAT_ID);

        assertEquals("Поздравляем, Вы успешно зарегестрированы !", result);

        ArgumentCaptor<ChatIdEntity> captor = ArgumentCaptor.forClass(ChatIdEntity.class);
        verify(chatIdRepository).save(captor.capture());
        assertEquals(USER_CHAT_ID, captor.getValue().getChatId());

        assertEquals(1.0, meterRegistry.counter("catbot.registration_in_cat_bot").count());
    }

    @Test
    @DisplayName("Не регистрирует повторно, если пользователь уже есть в БД")
    void tryRegistration_whenAlreadyRegistered_shouldReturnWarningAndNotSave() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(true);

        String result = botService.tryRegistration(USER_CHAT_ID);

        assertEquals("вы уже зарегестрированы в нашем боте!", result);
        verify(chatIdRepository, never()).save(any());
        assertEquals(0.0, meterRegistry.counter("catbot.registration_in_cat_bot").count());
    }

    @Test
    @DisplayName("Проверяет статус регистрации пользователя")
    void isRegistered_shouldDelegateToRepository() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(true);

        assertTrue(botService.isRegistered(USER_CHAT_ID));
        verify(chatIdRepository).existsByChatId(USER_CHAT_ID);
    }

    // --- 2. Режимы ожидания отзывов и одноразовые флаги ---

    @Test
    @DisplayName("Включает режим отзыва о боте для зарегистрированного пользователя и сбрасывает флаг при проверке")
    void startReviewMode_whenRegistered_shouldEnableFlagOnce() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(true);

        String response = botService.startReviewMode(USER_CHAT_ID);

        assertEquals("Напиши текст своего отзыва следующим сообщением:", response);
        assertTrue(botService.isWaitingForReview(USER_CHAT_ID));
        // Второй вызов должен вернуть false, так как remove() очистил состояние
        assertFalse(botService.isWaitingForReview(USER_CHAT_ID));
    }

    @Test
    @DisplayName("Не включает режим отзыва о боте для незарегистрированного пользователя")
    void startReviewMode_whenNotRegistered_shouldAskToRegister() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(false);

        String response = botService.startReviewMode(USER_CHAT_ID);

        assertEquals("для начала необходимо зарегестрироваться", response);
        assertFalse(botService.isWaitingForReview(USER_CHAT_ID));
    }

    @Test
    @DisplayName("Включает режим отзыва о проектах и сбрасывает флаг после первого чтения")
    void startProjectsReviewMode_whenRegistered_shouldEnableFlagOnce() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(true);

        String response = botService.startProjectsReviewMode(USER_CHAT_ID);

        assertEquals("Напиши текст своего отзыва о  других моего создателя проетах следующим сообщением:", response);
        assertTrue(botService.isWaitingForProjectReview(USER_CHAT_ID));
        assertFalse(botService.isWaitingForProjectReview(USER_CHAT_ID));
    }

    @Test
    @DisplayName("Не включает режим отзыва о проектах для незарегистрированного пользователя")
    void startProjectsReviewMode_whenNotRegistered_shouldAskToRegister() {
        when(chatIdRepository.existsByChatId(USER_CHAT_ID)).thenReturn(false);

        String response = botService.startProjectsReviewMode(USER_CHAT_ID);

        assertEquals("для начала необходимо зарегестрироваться", response);
        assertFalse(botService.isWaitingForProjectReview(USER_CHAT_ID));
    }

    // --- 3. Сохранение отзывов ---

    @Test
    @DisplayName("Сохраняет отзыв о боте в сущность пользователя")
    void saveReview_whenUserExists_shouldUpdateReviewField() {
        ChatIdEntity entity = new ChatIdEntity();
        entity.setChatId(USER_CHAT_ID);
        when(chatIdRepository.findByChatId(USER_CHAT_ID)).thenReturn(Optional.of(entity));

        String result = botService.saveReview(USER_CHAT_ID, "Отличный бот!");

        assertEquals("ваш отзыв сохранен :)", result);
        assertEquals("Отличный бот!", entity.getReview());
    }

    @Test
    @DisplayName("Возвращает ошибку при сохранении отзыва о боте, если пользователь не найден")
    void saveReview_whenUserNotFound_shouldAskToRegister() {
        when(chatIdRepository.findByChatId(USER_CHAT_ID)).thenReturn(Optional.empty());

        String result = botService.saveReview(USER_CHAT_ID, "Текст");

        assertEquals("сначала необходимо зарегестрироваться в боте ", result);
    }

    @Test
    @DisplayName("Сохраняет отзыв о других проектах в ReviewEntityRepository")
    void saveProjectReview_whenUserExists_shouldSaveReviewEntity() {
        ChatIdEntity chatEntity = new ChatIdEntity();
        chatEntity.setChatId(USER_CHAT_ID);
        when(chatIdRepository.findByChatId(USER_CHAT_ID)).thenReturn(Optional.of(chatEntity));

        String result = botService.saveProjectReview(USER_CHAT_ID, "Супер проекты!");

        assertEquals("ваш отзыв сохранен =^..^=", result);

        ArgumentCaptor<ReviewEntity> captor = ArgumentCaptor.forClass(ReviewEntity.class);
        verify(reviewEntityRepository).save(captor.capture());
        assertEquals(chatEntity, captor.getValue().getChatIdEntity());
        assertEquals("Супер проекты!", captor.getValue().getReview());
    }

    @Test
    @DisplayName("Не сохраняет отзыв о проектах, если пользователь не зарегистрирован")
    void saveProjectReview_whenUserNotFound_shouldAskToRegister() {
        when(chatIdRepository.findByChatId(USER_CHAT_ID)).thenReturn(Optional.empty());

        String result = botService.saveProjectReview(USER_CHAT_ID, "Текст");

        assertEquals("сначала необходимо зарегестрироваться в боте ", result);
        verifyNoInteractions(reviewEntityRepository);
    }

    // --- 4. Административная рассылка (sayToAll) ---

    @Test
    @DisplayName("Запрещает рассылку, если команду вызвал не администратор")
    void sayToAll_whenNotAdmin_shouldDenyAccess() {
        String result = botService.sayToAll(USER_CHAT_ID, SAY_TO_ALL_CMD + "Привет!");

        assertEquals("мяф ? так может только мой создатель =^..^=", result);
        verifyNoInteractions(chatIdRepository, senderService);
    }

    @Test
    @DisplayName("Отправляет сообщение всем пользователям, вырезая префикс команды")
    void sayToAll_whenAdmin_shouldBroadcastCleanTextToAllChats() {
        when(chatIdRepository.findAllChatIds()).thenReturn(List.of(101L, 102L, 103L));

        String result = botService.sayToAll(ADMIN_CHAT_ID, SAY_TO_ALL_CMD + "Важное объявление!");

        assertEquals("готово, создатель =^..^=", result);
        verify(senderService).sendMessage(101L, "Важное объявление!");
        verify(senderService).sendMessage(102L, "Важное объявление!");
        verify(senderService).sendMessage(103L, "Важное объявление!");
    }

    @Test
    @DisplayName("Продолжает рассылку остальным пользователям при ошибке отправки одному из них")
    void sayToAll_whenOneSendFails_shouldContinueToNextUsers() {
        when(chatIdRepository.findAllChatIds()).thenReturn(List.of(101L, 102L));
        doThrow(new RuntimeException("Bot was blocked by the user"))
                .when(senderService).sendMessage(101L, "Всем привет");

        String result = botService.sayToAll(ADMIN_CHAT_ID, SAY_TO_ALL_CMD + "Всем привет");

        assertEquals("готово, создатель =^..^=", result);
        verify(senderService).sendMessage(101L, "Всем привет");
        verify(senderService).sendMessage(102L, "Всем привет");
    }

    @Test
    @DisplayName("Корректно прерывает цикл рассылки и восстанавливает флаг прерывания при InterruptedException")
    @SuppressWarnings("ResultOfMethodCallIgnored")
    void sayToAll_whenThreadInterrupted_shouldStopBroadcastAndRestoreInterruptFlag() {
        when(chatIdRepository.findAllChatIds()).thenReturn(List.of(101L, 102L, 103L));
        doAnswer(invocation -> {
            Thread.currentThread().interrupt();
            return null;
        }).when(senderService).sendMessage(101L, "Тест");
        try {
            String result = botService.sayToAll(ADMIN_CHAT_ID, SAY_TO_ALL_CMD + "Тест");
            assertEquals("готово, создатель =^..^=", result);
            assertTrue(Thread.currentThread().isInterrupted());
            verify(senderService, times(1)).sendMessage(anyLong(), anyString());
            verify(senderService, never()).sendMessage(102L, "Тест");
        } finally {

            Thread.interrupted();
        }
    }
}