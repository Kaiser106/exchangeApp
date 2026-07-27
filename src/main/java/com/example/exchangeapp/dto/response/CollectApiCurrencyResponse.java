package com.example.exchangeapp.dto.response;

import lombok.Data;
import java.util.List;

@Data
public class CollectApiCurrencyResponse {
    private boolean success;
    private List<CurrencyItem> result;

    @Data
    public static class CurrencyItem {
        private String name;       // Örn: "US Dollar"
        private String code;       // Örn: "USD"
        private double buying;
        private double selling;
        private double rate;
    }
}