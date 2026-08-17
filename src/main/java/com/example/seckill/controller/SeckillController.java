package com.example.seckill.controller;

import com.example.seckill.dto.SeckillRequest;
import com.example.seckill.service.SeckillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    @PostMapping("/{productId}")
    public SeckillService.SeckillResult seckill(@PathVariable Long productId,
                                                  @Valid @RequestBody SeckillRequest request) {
        return seckillService.doSeckill(request.getUserId(), productId);
    }


    @PostMapping("/warmup/{productId}")
    public String warmUp(@PathVariable Long productId) {
        seckillService.warmUpStock(productId);
        return "Inventory has been warmed up in Redis";
    }
}
