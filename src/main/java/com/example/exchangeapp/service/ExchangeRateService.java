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

    // application.properties dosyasındaki API anahtarımızı buraya çekiyoruz
    @Value("${collectapi.key}")
    private String apiKey;

    @Override
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(600000L); // 10 Dakika timeout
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
        // SSE akışını dinleyen kimse yoksa boşuna API'ye istek atıp limitlerimizi tüketmiyoruz!
        if (emitters.isEmpty()) return;

        try {
            // CollectAPI için zorunlu Header (Başlık) ayarları
            HttpHeaders headers = new HttpHeaders();
            headers.set("content-type", "application/json");
            // API key'in başında "apikey " ifadesi zaten application.properties içinde olduğu için direkt veriyoruz[cite: 5].
            headers.set("authorization", apiKey);
            HttpEntity<String> entity = new HttpEntity<>(headers);

            // 1. DOLAR KURU İÇİN İSTEK ATILIYOR
            ResponseEntity<CollectApiCurrencyResponse> currencyResponse = restTemplate.exchange(
                    "https://api.collectapi.com/economy/allCurrency",
                    HttpMethod.GET,
                    entity,
                    CollectApiCurrencyResponse.class
            );

            double usdValue = 0.0;
            if (currencyResponse.getBody() != null && currencyResponse.getBody().isSuccess()) {
                // Listeden USD olanı bulup değerini çekiyoruz
                usdValue = currencyResponse.getBody().getResult().stream()
                        .filter(c -> "USD".equals(c.getCode()))
                        .findFirst()
                        .map(CollectApiCurrencyResponse.CurrencyItem::getBuying)
                        .orElse(0.0);
            }

            // 2. GRAM ALTIN KURU İÇİN İSTEK ATILIYOR
            ResponseEntity<CollectApiGoldResponse> goldResponse = restTemplate.exchange(
                    "https://api.collectapi.com/economy/goldPrice",
                    HttpMethod.GET,
                    entity,
                    CollectApiGoldResponse.class
            );

            double goldValue = 0.0;
            if (goldResponse.getBody() != null && goldResponse.getBody().isSuccess()) {
                // Listeden Gram Altın'ı bulup değerini çekiyoruz
                goldValue = goldResponse.getBody().getResult().stream()
                        .filter(g -> "Gram Altın".equals(g.getName()))
                        .findFirst()
                        .map(g -> {
                            try {
                                // CollectAPI String olarak döndüğü için ondalıklı sayıya dönüştürüyoruz (Gerekirse virgülü noktaya çevirerek)
                                return Double.parseDouble(g.getBuying().replace(",", "."));
                            } catch (Exception e) {
                                return 0.0;
                            }
                        })
                        .orElse(0.0);
            }

            // Çekilen canlı veriler ile yanıt objemizi hazırlıyoruz
            ExchangeRateResponse currentRates = ExchangeRateResponse.builder()
                    .usdRate(usdValue)
                    .goldRate(goldValue)
                    .timestamp(LocalDateTime.now())
                    .build();

            log.info("Canlı kurlar çekildi! USD: {}, Altın: {}", usdValue, goldValue);

            // Bağlı olan tüm istemcilere (Postman, Frontend) veriyi fırlat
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
            log.error("CollectAPI'den veriler çekilirken ağ/sunucu hatası oluştu: {}", e.getMessage());
        }
    }
}