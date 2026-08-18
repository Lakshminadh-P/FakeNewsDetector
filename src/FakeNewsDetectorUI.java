import java.awt.*;
import java.awt.event.*;
import java.net.*;
import java.net.http.*;
import javax.swing.*;
import com.google.gson.*;

import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;

public class FakeNewsDetectorUI extends JFrame {

    private JTextArea inputArea, resultArea;
    private JButton analyzeButton;
    private final Gson gson = new Gson();
    private final Color FAKE_RED = new Color(220, 53, 69);
    private final Color REAL_GREEN = new Color(40, 167, 69);
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private static class PredictionRequest {

        String text;

        PredictionRequest(String text) {
            this.text = text;
        }
    }

    public FakeNewsDetectorUI() {
        setupUI();
        setupListeners();
    }

    private void setupUI() {
        setTitle("Fake News Detector");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 900);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Initialize components
        inputArea = new JTextArea(5, 60);
        resultArea = new JTextArea(20, 60);
        analyzeButton = new JButton("Analyze News");
        analyzeButton.setBackground(new Color(200, 123, 255));
        analyzeButton.setForeground(Color.BLACK);
        analyzeButton.setPreferredSize(new Dimension(200, 300)); // Adjust width and height

        Font monoFont = new Font(Font.MONOSPACED, Font.PLAIN, 14);
        inputArea.setFont(monoFont);
        resultArea.setFont(monoFont);
        resultArea.setEditable(false);
        resultArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane inputScroll = new JScrollPane(inputArea);
        JScrollPane resultScroll = new JScrollPane(resultArea);
        inputScroll.setBorder(BorderFactory.createTitledBorder("Enter News/Claim"));
        resultScroll.setBorder(BorderFactory.createTitledBorder("Analysis Report"));

        add(inputScroll, BorderLayout.NORTH);
        add(resultScroll, BorderLayout.CENTER);
        add(analyzeButton, BorderLayout.SOUTH);
    }

    private void setupListeners() {
        analyzeButton.addActionListener((ActionEvent e) -> {
            String text = inputArea.getText().trim();
            if (text.isEmpty()) {
                showError("⚠️ Please enter text to analyze!");
                return;
            }
            analyzeButton.setEnabled(false);
            resultArea.setText("🔍 Analyzing... Please wait...");
            resultArea.setForeground(Color.BLACK);
            analyzeContent(text);
        });
    }

    private void analyzeContent(String text) {
        new Thread(() -> {
            try {
                String jsonPayload = gson.toJson(new PredictionRequest(text));
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:5000/predict"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                        .build();

                HttpResponse<String> response = HttpClient.newHttpClient()
                        .send(request, HttpResponse.BodyHandlers.ofString());

                JsonObject jsonResponse = JsonParser.parseString(response.body()).getAsJsonObject();

                // If backend returned an error field
                if (jsonResponse.has("error")) {
                    String errMsg = jsonResponse.get("error").getAsString();
                    SwingUtilities.invokeLater(() -> showError("⚠️ Server error: " + errMsg));
                } else {
                    String label = jsonResponse.get("label").getAsString();
                    double confidence = jsonResponse.get("confidence").getAsDouble();

                    SwingUtilities.invokeLater(() -> {
                        StringBuilder result = new StringBuilder();
                        // Add timestamp
                        String timestamp = LocalDateTime.now().format(dtf);
                        result.append("⏱ Timestamp: ").append(timestamp).append("\n\n")
                                .append("📊 Analysis Results:\n\n")
                                .append("• Prediction: ").append(label).append("\n")
                                .append(String.format("• Confidence: %.1f%%", confidence * 100));

                        if (confidence < 0.7) {
                            result.append("\n\n⚠️ Verification Advisory:\n")
                                    .append("   - Cross-check with official sources\n")
                                    .append("   - Review multiple perspectives");
                        }

                        resultArea.setText(result.toString());
                        resultArea.setForeground(label.equalsIgnoreCase("FAKE") ? FAKE_RED : REAL_GREEN);
                    });
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> showError("⚠️ Error: " + e.getMessage()));
                e.printStackTrace();
            } finally {
                SwingUtilities.invokeLater(() -> analyzeButton.setEnabled(true));
            }
        }).start();
    }

    private void showError(String message) {
        resultArea.setText(message);
        resultArea.setForeground(FAKE_RED);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                new FakeNewsDetectorUI().setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
