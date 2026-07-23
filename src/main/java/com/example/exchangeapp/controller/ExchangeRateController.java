package com.example.exchangeapp.controller;

import com.example.exchangeapp.service.IExchangeRateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/exchange-rates")
@RequiredArgsConstructor
@Slf4j
public class ExchangeRateController {

    private final IExchangeRateService exchangeRateService;

    // Token zorunlu olduğu için Postman'dan istek atarken Bearer Token'ı girmelisin.
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamExchangeRates() {
        return exchangeRateService.subscribe();
    }
}