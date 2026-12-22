
package org.example.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class CurrencyService {

    private final HttpClient client;
    private final ObjectMapper mapper;

    public CurrencyService() {
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        mapper = new ObjectMapper();
    }

    public ExchangeRate getRate(String from, String to)
            throws Exception {

        String url = "https://open-rates.currencyfreaks.com/rates";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new Exception(
                    "Ошибка сервера: " + response.statusCode()
            );
        }

        JsonNode json = mapper.readTree(response.body());

        JsonNode rates = json.get("rates");

        if (rates == null ||
                rates.get(from) == null ||
                rates.get(to) == null) {

            throw new Exception(
                    "Не удалось найти курс валюты: " + from + " или " + to
            );
        }

        double fromRate = rates.get(from).asDouble();
        double toRate = rates.get(to).asDouble();

        if (fromRate <= 0 || toRate <= 0) {
            throw new Exception("Некорректный курс валют");
        }

        // Расчёт курса через USD
        double rate = toRate / fromRate;

        String date = json.get("date").asText();

        return new ExchangeRate(rate, date);
    }

    public record ExchangeRate(double rate, String date) {
    }
}
