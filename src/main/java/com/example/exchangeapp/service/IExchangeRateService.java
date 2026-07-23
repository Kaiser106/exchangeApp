package com.exchangeApp.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface IExchangeRateService {
    SseEmitter subscribe();
    void fetchAndPublishRates();
}