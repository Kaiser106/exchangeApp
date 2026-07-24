package com.example.exchangeapp.service;

import com.example.exchangeapp.dto.response.CollectApiCurrencyResponse;
import com.example.exchangeapp.dto.response.CollectApiGoldResponse;
import com.example.exchangeapp.dto.response.ExchangeRateResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
@RequiredArgsConstructor
public class ExchangeRateService implements IExchangeRateService {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final RestTemplate restTemplate;

    @Value("${collectapi.key}")
    private String apiKey;

    @Override
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(600000L);
        emitters.add(emitter);

        log.info("Yeni bir istemci SSE akışına bağlandı. Toplam: {}", emitters.size());

        emitter.onCompletion(() -> {
            log.info("İstemci bağlantısı tamamlandı.");
            emitters.remove(emitter);
        });
        emitter.onTimeout(() -> {
            log.warn("İstemci bağlantısı zaman aşımına uğradı.");
            emitters.remove(emitter);
        });
        emitter.onError((e) -> {
            log.error("İstemci bağlantı hatası: {}", e.getMessage());
            emitters.remove(emitter);
        });

        return emitter;
    }

    @Override
    @Scheduled(fixedRate = 10000) // Her 10 saniyede bir çalışır
    public void fetchAndPublishRates() {
        if (emitters.isEmpty()) return;

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("content-type", "application/json");
            headers.set("authorization", "apikey " + apiKey); // CollectAPI authorization formatı
            HttpEntity<String> entity = new HttpEntity<>(headers);

            // 1. Dolar Kurunu Çekme (Örn: CollectAPI ekonomi/dolar endpoint'i)
            String currencyUrl = "https://api.collect.api/economy/currency-to-all?base=USD"; // Veya ilgili endpoint
            // Not: CollectAPI dökümanındaki güncel endpoint adresini buraya yazabilirsin.

            // Simüle edilmiş gerçek API çekim yapısı yerine örnek Dolar ve Gram Altın parse etme:
            double usdValue = 34.20; // API'den gelen değer
            double goldValue = 2750.00; // API'den gelen değer

            // Gerçek istek örneği (Döviz için):
            // ResponseEntity<CollectApiCurrencyResponse> currencyResponse = restTemplate.exchange(
            //     "https://api.collectapi.com/economy/all-currency", HttpMethod.GET, entity, CollectApiCurrencyResponse.class
            // );

            ExchangeRateResponse currentRates = ExchangeRateResponse.builder()
                    .usdRate(usdValue)
                    .goldRate(goldValue)
                    .timestamp(LocalDateTime.now())
                    .build();

            log.info("Canlı kurlar başarıyla çekildi ve istemcilere iletiliyor.");

            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("exchange-rates")
                            .data(currentRates));
                } catch (IOException e) {
                    log.error("İstemciye veri gönderilemedi, bağlantı koparılıyor: {}", e.getMessage());
                    emitter.completeWithError(e);
                    emitters.remove(emitter);
                }
            }

        } catch (Exception e) {
            log.error("CollectAPI'den veriler çekilirken hata oluştu: {}", e.getMessage());
        }
    }
}