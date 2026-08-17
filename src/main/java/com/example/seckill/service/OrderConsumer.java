package com.example.seckill.service;

import com.example.seckill.dto.OrderMessage;
import com.example.seckill.entity.Order;
import com.example.seckill.entity.Product;
import com.example.seckill.repository.OrderRepository;
import com.example.seckill.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderConsumer {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;


    @Transactional
    @RabbitListener(queues = "${seckill.order-queue}")
    public void handleOrder(OrderMessage message) {
        boolean alreadyExists = orderRepository
                .findByUserIdAndProductId(message.getUserId(), message.getProductId())
                .isPresent();

        if (alreadyExists) {
            log.info("Duplicate message: order already exists. Skipping. userId={}, productId={}",
                    message.getUserId(), message.getProductId());
            return;
        }

        Product product = productRepository.findById(message.getProductId())
                .orElseThrow(() -> new IllegalStateException("商品不存在: " + message.getProductId()));

        Order order = new Order();
        order.setUserId(message.getUserId());
        order.setProductId(message.getProductId());
        order.setPrice(product.getPrice());
        order.setStatus(Order.OrderStatus.CREATED);
        order.setCreatedAt(LocalDateTime.now());

        try {
            orderRepository.save(order);
        } catch (DataIntegrityViolationException e) {

            log.info("Duplicate order blocked by unique constraint. userId={}, productId={}",
                    message.getUserId(), message.getProductId());
        }
    }
}
