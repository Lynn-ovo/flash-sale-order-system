package com.example.seckill.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

// 实现Serializable：RabbitMQ默认用Java序列化传输消息体
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderMessage implements Serializable {
    private Long userId;
    private Long productId;
}
