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

    // ARTIK SADECE BİR ORKESTRATÖR (YÖNETİCİ) GİBİ ÇALIŞIYOR
    @Override
    @Scheduled(fixedRate = 10000)
    public void fetchAndPublishRates() {
        if (emitters.isEmpty()) return;

        try {
            HttpEntity<String> entity = prepareHttpEntity();

            double usdValue = fetchUsdRate(entity);
            double goldValue = fetchGoldRate(entity);

            ExchangeRateResponse currentRates = ExchangeRateResponse.builder()
                    .usdRate(usdValue)
                    .goldRate(goldValue)
                    .timestamp(LocalDateTime.now())
                    .build();

            broadcastRates(currentRates);

        } catch (Exception e) {
            log.error("CollectAPI'den veriler çekilirken veya dağıtılırken hata oluştu: {}", e.getMessage());
        }
    }

    // 1. SORUMLULUK: Sadece API İstek Başlıklarını (Header) Hazırlar
    private HttpEntity<String> prepareHttpEntity() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("content-type", "application/json");
        headers.set("authorization", apiKey);
        return new HttpEntity<>(headers);



    }


    // 2. SORUMLULUK: Sadece Dolar (USD) Kurunu Çeker ve Parse Eder
    //currencyResponse.getValue("result").get(0).getValue("name")

    private double fetchUsdRate(HttpEntity<String> entity) {
        ResponseEntity<CollectApiCurrencyResponse> currencyResponse = restTemplate.exchange(
                "https://api.collectapi.com/economy/allCurrency",
                HttpMethod.GET,
                entity,
                CollectApiCurrencyResponse.class
        );





        if (currencyResponse.getBody() != null && currencyResponse.getBody().isSuccess()) {
            return currencyResponse.getBody().getResult().stream()
                    .filter(c -> "USD".equals(c.getCode()))
                    .findFirst()
                    .map(CollectApiCurrencyResponse.CurrencyItem::getBuying)
                    .orElse(0.0);
        }
        return 0.0;
    }

    // 3. SORUMLULUK: Sadece Altın Kurunu Çeker ve Parse Eder
    private double fetchGoldRate(HttpEntity<String> entity) {
        ResponseEntity<CollectApiGoldResponse> goldResponse = restTemplate.exchange(
                "https://api.collectapi.com/economy/goldPrice",
                HttpMethod.GET,
                entity,
                CollectApiGoldResponse.class
        );

        if (goldResponse.getBody() != null && goldResponse.getBody().isSuccess()) {
            return goldResponse.getBody().getResult().stream()
                    .filter(g -> "Gram Altın".equals(g.getName()))
                    .findFirst()
                    .map(g -> {
                        try {
                            return Double.parseDouble(g.getBuying().replace(",", "."));
                        } catch (Exception e) {
                            return 0.0;
                        }
                    })
                    .orElse(0.0);
        }
        return 0.0;
    }

    // 4. SORUMLULUK: Sadece Verileri İstemcilere Dağıtır ve Hataları Yönetir
    private void broadcastRates(ExchangeRateResponse currentRates) {
        log.info("Canlı kurlar dağıtılıyor! USD: {}, Altın: {}", currentRates.getUsdRate(), currentRates.getGoldRate());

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
    }
}