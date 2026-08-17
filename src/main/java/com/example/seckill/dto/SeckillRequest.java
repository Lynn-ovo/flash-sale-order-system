package com.example.seckill.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeckillRequest {

    @NotNull
    private Long userId;

    @NotNull
    private Long productId;
}
