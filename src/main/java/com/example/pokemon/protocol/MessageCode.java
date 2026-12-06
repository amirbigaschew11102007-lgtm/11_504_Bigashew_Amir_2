package com.example.pokemon.protocol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class MessageCode {
    public static final ObjectMapper objectMapper = new ObjectMapper();

    public static String encode(Message message) throws JsonProcessingException {
        return objectMapper.writeValueAsString(message);
    }

    public static Message decoder(String json) throws JsonProcessingException {
        return objectMapper.readValue(json, Message.class);
    }
}
