package org.example.catbot2.exceptions;

public class ChatIdNotFoundException extends RuntimeException {
    public ChatIdNotFoundException(String message) {
        super(message);
    }
}
