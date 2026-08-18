import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DataPreprocessor {
    private static final List<String> STOPWORDS = Arrays.asList(
        "a", "an", "the", "is", "are", "was", "were", "in", "on", "at", 
        "for", "and", "to", "of", "that", "this", "it", "as", "be", "by"
    );

    public static String cleanText(String text) {
        if (text == null || text.trim().isEmpty()) return null;

        // Simple whitespace tokenization without OpenNLP
        String cleaned = text.replaceAll("<[^>]+>", "")     // Remove HTML
                           .replaceAll("[^a-zA-Z\\s]", "")   // Letters only
                           .replaceAll("\\s+", " ")          // Collapse spaces
                           .trim()
                           .toLowerCase();

        // Split using Java's built-in method
        String[] tokens = cleaned.split("\\s+");
        List<String> filtered = new ArrayList<>();
        
        for (String token : tokens) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty() && 
                !STOPWORDS.contains(trimmed) && 
                trimmed.length() > 1) {
                filtered.add(trimmed);
            }
        }

        return filtered.size() >= 2 ? String.join(" ", filtered) : null;
    }


    public static void preprocessDataset() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("news_dataset.csv"))) {
            int fakeCount = processCSV("Fake.csv", "fake", writer);
            int realCount = processCSV("True.csv", "real", writer);
            System.out.println("✅ Dataset created → fake: " + fakeCount + ", real: " + realCount);
        } catch (IOException e) {
            System.err.println("❌ File error: " + e.getMessage());
        }
    }

    private static int processCSV(String filename, String label, Writer writer) throws IOException {
        System.out.println("🔧 Processing " + filename + " …");
        CSVParser parser = CSVFormat.DEFAULT.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .build()
            .parse(new FileReader(filename));

        int valid = 0, skipped = 0;
        for (CSVRecord rec : parser) {
            if (valid >= 5000) break;                 // limit to 5k each
            String raw = rec.get("text");
            String c = cleanText(raw);
            if (c != null) {
                writer.write(label + " " + c + "\n");
                valid++;
            } else skipped++;
        }
        System.out.printf("   → valid: %d | skipped: %d%n", valid, skipped);
        return valid;
    }

    public static void main(String[] args) {
        System.out.println("🚨 Preprocessing started …");
        preprocessDataset();
    }
}
