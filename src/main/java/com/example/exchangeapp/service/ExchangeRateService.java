package com.example.exchangeapp.service;

import com.example.exchangeapp.dto.response.ExchangeRateResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class ExchangeRateService implements IExchangeRateService {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @Override
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(600000L);
        emitters.add(emitter);

        log.info("Yeni bir istemci SSE akışına bağlandı. Toplam istemci sayısı: {}", emitters.size());

        // Callback'lerin içerisine loglar eklendi
        emitter.onCompletion(() -> {
            log.info("İstemci bağlantısı normal bir şekilde tamamlandı/kapatıldı.");
            emitters.remove(emitter);
        });

        emitter.onTimeout(() -> {
            log.warn("İstemci bağlantısı zaman aşımına (timeout) uğradı.");
            emitters.remove(emitter);
        });

        emitter.onError((e) -> {
            log.error("İstemci bağlantısında beklenmeyen bir hata oluştu: {}", e.getMessage());
            emitters.remove(emitter);
        });

        return emitter;
    }

    @Override
    @Scheduled(fixedRate = 10000)
    public void fetchAndPublishRates() {
        if (emitters.isEmpty()) return;

        ExchangeRateResponse currentRates = ExchangeRateResponse.builder()
                .usdRate(33.50 + (Math.random() * 0.1))
                .goldRate(2450.00 + (Math.random() * 5))
                .timestamp(LocalDateTime.now())
                .build();

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("exchange-rates")
                        .data(currentRates));
            } catch (IOException e) {

                log.error("İstemciye veri gönderilirken hata oluştu. Bağlantı koparılıyor. Hata: {}", e.getMessage());


                emitter.completeWithError(e);


                emitters.remove(emitter);
            }
        }
    }
}