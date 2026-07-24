package com.example.exchangeapp.dto.response;

import lombok.Data;
import java.util.List;

@Data
public class CollectApiGoldResponse {
    private boolean success;
    private List<GoldItem> result;

    @Data
    public static class GoldItem {
        private String name;       // Örn: "Gram Altın"
        private String buying;     // Alış fiyatı
        private String selling;    // Satış fiyatı
        private String time;
    }
}