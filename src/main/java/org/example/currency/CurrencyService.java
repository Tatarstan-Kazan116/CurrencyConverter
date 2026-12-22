
package org.example.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public class CurrencyService {

    private final HttpClient client;
    private final ObjectMapper mapper;

    // Путь к файлу кэша на компьютере
    private final Path cachePath = Path.of(
            System.getProperty("user.home"),
            ".currencyconverter",
            "rates-cache.json"
    );

    public CurrencyService() {
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        mapper = new ObjectMapper();
    }

    public ExchangeRate getRate(String from, String to)
            throws Exception {

        try {
            // 1. Получаем актуальные курсы через REST API
            String url =
                    "https://open-rates.currencyfreaks.com/rates?base=USD";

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
                        "Ошибка API: " + response.statusCode()
                );
            }

            // Проверяем полученные данные
            JsonNode json = mapper.readTree(response.body());

            double rate = calculateRate(json, from, to);
            String date = json.get("date").asText();

            // 2. Сохраняем успешный ответ в кэш
            saveCache(response.body());

            return new ExchangeRate(rate, date, false);

        } catch (Exception onlineError) {

            // 3. Если интернет недоступен, читаем кэш
            try {
                if (!Files.exists(cachePath)) {
                    throw new Exception("Файл кэша отсутствует");
                }

                String cachedData = Files.readString(cachePath);

                JsonNode json = mapper.readTree(cachedData);

                double rate = calculateRate(json, from, to);
                String date = json.get("date").asText();

                // Возвращаем сохранённый курс
                return new ExchangeRate(rate, date, true);

            } catch (Exception cacheError) {

                throw new Exception(
                        "Не удалось получить курс через интернет "
                                + "и найти сохранённый курс.",
                        onlineError
                );
            }
        }
    }

    // Расчёт курса через базовую валюту USD
    private double calculateRate(
            JsonNode json,
            String from,
            String to
    ) throws Exception {

        JsonNode rates = json.get("rates");

        if (rates == null ||
                rates.get(from) == null ||
                rates.get(to) == null) {

            throw new Exception("Курс валют не найден");
        }

        double fromRate = rates.get(from).asDouble();
        double toRate = rates.get(to).asDouble();

        if (!Double.isFinite(fromRate) ||
                !Double.isFinite(toRate) ||
                fromRate <= 0 ||
                toRate <= 0) {

            throw new Exception("Некорректные данные курса");
        }

        return toRate / fromRate;
    }

    // Сохранение ответа API в файл
    private void saveCache(String data) throws Exception {

        Files.createDirectories(cachePath.getParent());

        Files.writeString(cachePath, data);
    }

    public record ExchangeRate(
            double rate,
            String date,
            boolean fromCache
    ) {
    }
}
