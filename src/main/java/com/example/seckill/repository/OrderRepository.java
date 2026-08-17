package com.example.seckill.repository;

import com.example.seckill.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // 消费MQ消息时用来做幂等性检查：这条消息是不是已经处理过了
    Optional<Order> findByUserIdAndProductId(Long userId, Long productId);
}
