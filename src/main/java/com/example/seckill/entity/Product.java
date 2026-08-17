package com.example.seckill.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Getter
@Setter
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private BigDecimal price;


    private Integer stock;


    @Enumerated(EnumType.STRING)
    private SeckillStatus status;

    public enum SeckillStatus {
        NOT_STARTED, ONGOING, ENDED
    }
}
