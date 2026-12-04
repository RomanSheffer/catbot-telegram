package org.example.catbot2.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "chat_id_table")
public class ChatIdEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "serial_id")
    private Long id;

    @Column(name = "chat_id")
    private Long chatId;

    @Column(name = "review")
    private String review;

    @OneToMany(mappedBy = "chatIdEntity")
    private List<ReviewEntity> reviewEntityList = new ArrayList<>();

}
