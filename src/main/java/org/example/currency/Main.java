
package org.example.currency;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            ConverterWindow window = new ConverterWindow();

            window.setVisible(true);

        });
    }
}
