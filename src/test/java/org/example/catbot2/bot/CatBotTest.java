package org.example.catbot2.bot;

import org.example.catbot2.services.BotService;
import org.example.catbot2.services.CatTranslater;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatBotTest {

    @Mock
    private TelegramSenderService telegramSenderService;

    @Mock
    private BotService botService;

    @Mock
    private CatTranslater catTranslater;

    @InjectMocks
    private CatBot catBot;

    private static final Long CHAT_ID = 12345L;
    private static final String SAY_TO_ALL_CMD = "админ говорит";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(catBot, "sayToAllCommand", SAY_TO_ALL_CMD);
    }

    @Test
    @DisplayName("Игнорирует update без сообщения")
    void consume_whenNoMessage_shouldDoNothing() {
        Update update = mock(Update.class);
        when(update.hasMessage()).thenReturn(false);

        catBot.consume(update);

        verifyNoInteractions(botService, catTranslater, telegramSenderService);
    }

    @Test
    @DisplayName("Игнорирует сообщение без текста (например, стикер или фото)")
    void consume_whenMessageHasNoText_shouldDoNothing() {
        Update update = mock(Update.class);
        Message message = mock(Message.class);
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.hasText()).thenReturn(false);

        catBot.consume(update);

        verifyNoInteractions(botService, catTranslater, telegramSenderService);
    }

    @Test
    @DisplayName("Сохраняет отзыв о боте, если включен режим ожидания отзыва")
    void consume_whenWaitingForReview_shouldSaveReviewAndSendReply() {
        String text = "Отличный кот-переводчик!";
        Update update = createTextUpdate(CHAT_ID, text);

        when(botService.isWaitingForReview(CHAT_ID)).thenReturn(true);
        when(botService.saveReview(CHAT_ID, text)).thenReturn("Спасибо за отзыв!");

        catBot.consume(update);

        verify(botService).saveReview(CHAT_ID, text);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Спасибо за отзыв!");
        // Проверяем, что дальше по switch код не пошел
        verify(botService, never()).isWaitingForProjectReview(any());
        verifyNoInteractions(catTranslater);
    }

    @Test
    @DisplayName("Сохраняет отзыв о проектах, если включен режим ожидания отзыва о проектах")
    void consume_whenWaitingForProjectReview_shouldSaveProjectReviewAndSendReply() {
        String text = "Крутые проекты!";
        Update update = createTextUpdate(CHAT_ID, text);

        when(botService.isWaitingForReview(CHAT_ID)).thenReturn(false);
        when(botService.isWaitingForProjectReview(CHAT_ID)).thenReturn(true);
        when(botService.saveProjectReview(CHAT_ID, text)).thenReturn("Отзыв о проектах принят");

        catBot.consume(update);

        verify(botService).saveProjectReview(CHAT_ID, text);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Отзыв о проектах принят");
        verifyNoInteractions(catTranslater);
    }

    @Test
    @DisplayName("Выполняет рассылку, если текст начинается с sayToAllCommand")
    void consume_whenStartsWithSayToAllCommand_shouldBroadcast() {
        String text = SAY_TO_ALL_CMD + " всем мяу!";
        Update update = createTextUpdate(CHAT_ID, text);

        when(botService.isWaitingForReview(CHAT_ID)).thenReturn(false);
        when(botService.isWaitingForProjectReview(CHAT_ID)).thenReturn(false);
        when(botService.sayToAll(CHAT_ID, text)).thenReturn("Рассылка выполнена");

        catBot.consume(update);

        verify(botService).sayToAll(CHAT_ID, text);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Рассылка выполнена");
        verifyNoInteractions(catTranslater);
    }

    @Test
    @DisplayName("Обрабатывает /start и пытается зарегистрировать пользователя")
    void consume_whenStartCommand_shouldTryRegistration() {
        Update update = createTextUpdate(CHAT_ID, "/start");
        when(botService.tryRegistration(CHAT_ID)).thenReturn("Добро пожаловать!");

        catBot.consume(update);

        verify(botService).tryRegistration(CHAT_ID);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Добро пожаловать!");
    }

    @Test
    @DisplayName("Обрабатывает команду 'отправить отзыв'")
    void consume_whenSendReviewCommand_shouldStartReviewMode() {
        Update update = createTextUpdate(CHAT_ID, "отправить отзыв");
        when(botService.startReviewMode(CHAT_ID)).thenReturn("Напишите ваш отзыв:");

        catBot.consume(update);

        verify(botService).startReviewMode(CHAT_ID);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Напишите ваш отзыв:");
    }

    @Test
    @DisplayName("Обрабатывает команду 'отзыв о др проектах'")
    void consume_whenProjectReviewCommand_shouldStartProjectsReviewMode() {
        Update update = createTextUpdate(CHAT_ID, "отзыв о др проектах");
        when(botService.startProjectsReviewMode(CHAT_ID)).thenReturn("Напишите отзыв о проектах:");

        catBot.consume(update);

        verify(botService).startProjectsReviewMode(CHAT_ID);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Напишите отзыв о проектах:");
    }

    @Test
    @DisplayName("Возвращает информацию об авторе на команду 'об авторе'")
    void consume_whenAboutAuthorCommand_shouldSendAuthorInfo() {
        Update update = createTextUpdate(CHAT_ID, "об авторе");

        catBot.consume(update);

        verify(telegramSenderService).sendMessage(
                CHAT_ID,
                "Роман Шеффер и забавный проект котячного переводчика "
        );
    }

    @Test
    @DisplayName("Возвращает инструкцию на команду 'перевести'")
    void consume_whenTranslateCommand_shouldSendInstruction() {
        Update update = createTextUpdate(CHAT_ID, "перевести");

        catBot.consume(update);

        verify(telegramSenderService).sendMessage(
                CHAT_ID,
                "отправь мне текст и я пришлю перевод :)"
        );
    }

    @Test
    @DisplayName("Просит регистрацию, если пользователь не зарегистрирован и прислал обычный текст")
    void consume_whenDefaultTextAndNotRegistered_shouldAskForRegistration() {
        Update update = createTextUpdate(CHAT_ID, "Привет, кот!");
        when(botService.isRegistered(CHAT_ID)).thenReturn(false);

        catBot.consume(update);

        verify(telegramSenderService).sendMessage(
                CHAT_ID,
                "для начала необходимо зарегестрироваться "
        );
        verifyNoInteractions(catTranslater);
    }

    @Test
    @DisplayName("Переводит текст, если пользователь зарегистрирован")
    void consume_whenDefaultTextAndRegistered_shouldTranslateAndSend() {
        String text = "Мяу-мяу";
        Update update = createTextUpdate(CHAT_ID, text);
        when(botService.isRegistered(CHAT_ID)).thenReturn(true);
        when(catTranslater.directionTranslateAnalyze(text)).thenReturn("Привет, человек");

        catBot.consume(update);

        verify(catTranslater).directionTranslateAnalyze(text);
        verify(telegramSenderService).sendMessage(CHAT_ID, "Привет, человек");
    }

    private Update createTextUpdate(Long chatId, String text) {
        Update update = mock(Update.class);
        Message message = mock(Message.class);
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.hasText()).thenReturn(true);
        when(message.getChatId()).thenReturn(chatId);
        when(message.getText()).thenReturn(text);
        return update;
    }

}