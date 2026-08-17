package com.example.seckill.service;

import com.example.seckill.dto.OrderMessage;
import com.example.seckill.entity.Product;
import com.example.seckill.exception.SeckillException;
import com.example.seckill.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SeckillService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> seckillStockScript;
    private final RabbitTemplate rabbitTemplate;
    private final ProductRepository productRepository;

    @Value("${seckill.stock-key-prefix}")
    private String stockKeyPrefix;

    @Value("${seckill.user-limit-seconds}")
    private long userLimitSeconds;

    @Value("${seckill.order-exchange}")
    private String orderExchange;

    @Value("${seckill.order-routing-key}")
    private String orderRoutingKey;


    public void warmUpStock(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new SeckillException("商品不存在"));
        String stockKey = stockKeyPrefix + productId;
        redisTemplate.opsForValue().set(stockKey, String.valueOf(product.getStock()));
    }


    public SeckillResult doSeckill(Long userId, Long productId) {
        String stockKey = stockKeyPrefix + productId;
        String userKey = "seckill:user:" + productId + ":" + userId;

        Long result = redisTemplate.execute(
                seckillStockScript,
                List.of(stockKey, userKey),
                String.valueOf(userLimitSeconds)
        );

        if (result == null) {
            return SeckillResult.fail("System is busy. Please try again.");
        }
        if (result == -1) {
            return SeckillResult.fail("Insufficient stock. The product is sold out.");
        }
        if (result == -2) {
            return SeckillResult.fail("You have already participated in this flash sale.");
        }
        if (result == -3) {
            return SeckillResult.fail("The flash sale has not started or has already ended.");
        }

        rabbitTemplate.convertAndSend(orderExchange, orderRoutingKey,
                new OrderMessage(userId, productId));

        return SeckillResult.success("Purchase successful. Your order is being processed. Remaining stock: " + result);
    }

    public record SeckillResult(boolean success, String message) {
        static SeckillResult success(String message) {
            return new SeckillResult(true, message);
        }
        static SeckillResult fail(String message) {
            return new SeckillResult(false, message);
        }
    }
}
