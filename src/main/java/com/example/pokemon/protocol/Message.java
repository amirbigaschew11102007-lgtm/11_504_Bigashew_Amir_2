package com.example.pokemon.protocol;

import lombok.*;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private MessageType messageType;
    private String username;
    private Map<String,Object> data;

}
