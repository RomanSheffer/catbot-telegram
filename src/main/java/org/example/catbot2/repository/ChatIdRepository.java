package org.example.catbot2.repository;

import org.example.catbot2.model.ChatIdEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatIdRepository extends JpaRepository<ChatIdEntity, Long> {

    boolean existsByChatId(Long chatId);

    Optional<ChatIdEntity> findByChatId(Long chatId);

    @Query("SELECT c.chatId " +
            "FROM ChatIdEntity c ")
    List<Long> findAllChatIds();

}
