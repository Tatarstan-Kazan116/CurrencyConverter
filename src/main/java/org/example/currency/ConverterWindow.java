
package org.example.currency;

import javax.swing.*;
import java.awt.*;
import java.text.DecimalFormat;

public class ConverterWindow extends JFrame {

    private final JTextField amountField;
    private final JComboBox<String> fromCurrency;
    private final JComboBox<String> toCurrency;
    private final JLabel resultLabel;
    private final JLabel rateLabel;
    private final JButton convertButton;

    private final CurrencyService currencyService;

    public ConverterWindow() {

        currencyService = new CurrencyService();

        setTitle("Currency Converter");
        setSize(500, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel panel = new JPanel();
        panel.setLayout(new GridBagLayout());
        panel.setBackground(new Color(240, 244, 250));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 15, 10, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("КОНВЕРТЕР ВАЛЮТ");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        title.setForeground(new Color(35, 55, 90));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1;

        JLabel amountLabel = new JLabel("Сумма:");
        amountLabel.setFont(new Font("Arial", Font.PLAIN, 16));

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(amountLabel, gbc);

        amountField = new JTextField("100");
        amountField.setFont(new Font("Arial", Font.PLAIN, 18));

        gbc.gridx = 1;
        gbc.gridy = 1;
        panel.add(amountField, gbc);

        JLabel fromLabel = new JLabel("Из валюты:");
        fromLabel.setFont(new Font("Arial", Font.PLAIN, 16));

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(fromLabel, gbc);

        String[] currencies = {
                "EUR", "USD", "GBP", "RUB",
                "JPY", "CHF", "CNY", "CAD",
                "AUD", "PLN", "CZK", "TRY",
                "INR", "BRL", "SEK", "NOK"
        };

        fromCurrency = new JComboBox<>(currencies);
        fromCurrency.setSelectedItem("EUR");
        fromCurrency.setFont(new Font("Arial", Font.PLAIN, 16));

        gbc.gridx = 1;
        gbc.gridy = 2;
        panel.add(fromCurrency, gbc);

        JLabel toLabel = new JLabel("В валюту:");
        toLabel.setFont(new Font("Arial", Font.PLAIN, 16));

        gbc.gridx = 0;
        gbc.gridy = 3;
        panel.add(toLabel, gbc);

        toCurrency = new JComboBox<>(currencies);
        toCurrency.setSelectedItem("USD");
        toCurrency.setFont(new Font("Arial", Font.PLAIN, 16));

        gbc.gridx = 1;
        gbc.gridy = 3;
        panel.add(toCurrency, gbc);

        convertButton = new JButton("КОНВЕРТИРОВАТЬ");
        convertButton.setFont(new Font("Arial", Font.BOLD, 16));
        convertButton.setBackground(new Color(45, 105, 190));
        convertButton.setForeground(Color.WHITE);
        convertButton.setFocusPainted(false);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        panel.add(convertButton, gbc);

        resultLabel = new JLabel("Результат появится здесь");
        resultLabel.setFont(new Font("Arial", Font.BOLD, 20));
        resultLabel.setForeground(new Color(30, 120, 70));
        resultLabel.setHorizontalAlignment(SwingConstants.CENTER);

        gbc.gridy = 5;
        panel.add(resultLabel, gbc);

        rateLabel = new JLabel("Курс пока не загружен");
        rateLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        rateLabel.setHorizontalAlignment(SwingConstants.CENTER);

        gbc.gridy = 6;
        panel.add(rateLabel, gbc);

        convertButton.addActionListener(e -> convertCurrency());

        add(panel);
    }

    private void convertCurrency() {

        String amountText = amountField.getText().trim()
                .replace(',', '.');

        double amount;

        try {
            amount = Double.parseDouble(amountText);

            if (!Double.isFinite(amount) || amount <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Введите корректную положительную сумму!",
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        String from = (String) fromCurrency.getSelectedItem();
        String to = (String) toCurrency.getSelectedItem();

        convertButton.setEnabled(false);
        resultLabel.setText("Загрузка курса...");
        rateLabel.setText("Подключение к серверу...");

        SwingWorker<CurrencyService.ExchangeRate, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected CurrencyService.ExchangeRate doInBackground()
                            throws Exception {

                        if (from.equals(to)) {
                            return new CurrencyService.ExchangeRate(
                                    1.0,
                                    "Без конвертации",
                                    false
                            );
                        }

                        return currencyService.getRate(from, to);
                    }

                    @Override
                    protected void done() {

                        try {
                            CurrencyService.ExchangeRate exchangeRate = get();

                            double result = amount * exchangeRate.rate();

                            DecimalFormat format =
                                    new DecimalFormat("#,##0.00");

                            resultLabel.setText(
                                    format.format(result) + " " + to
                            );

                            String status = exchangeRate.fromCache()
                                    ? "ОФЛАЙН: сохранённый курс"
                                    : "ОНЛАЙН: актуальный курс";

                            rateLabel.setText(
                                    "1 " + from + " = "
                                            + exchangeRate.rate()
                                            + " " + to
                                            + " | Дата курса: "
                                            + exchangeRate.date()
                                            + " | " + status
                            );

                        } catch (Exception e) {

                            resultLabel.setText("Ошибка конвертации");

                            rateLabel.setText(
                                    "Не удалось получить курс валют"
                            );

                            JOptionPane.showMessageDialog(
                                    ConverterWindow.this,
                                    "Не удалось получить курс валют.\n"
                                            + "Проверьте интернет-соединение.\n\n"
                                            + e.getMessage(),
                                    "Ошибка подключения",
                                    JOptionPane.ERROR_MESSAGE
                            );

                        } finally {
                            convertButton.setEnabled(true);
                        }
                    }
                };

        worker.execute();
    }
}
