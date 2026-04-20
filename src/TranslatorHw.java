import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;


// This program:
// 1. Takes user input (plaintext + API key + shift)
// 2. Uses Google Translate API to convert text to Arabic
// 3. Encrypts the Arabic text using a Caesar Cipher
// 4. Performs frequency analysis on the encrypted Arabic text

public class TranslatorHw {

    // Arabic alphabet array (used for shifting letters manually)
    private static final char[] ARABIC_ALPHABET = {
            'ا','ب','ت','ث','ج','ح','خ','د','ذ','ر','ز','س','ش','ص',
            'ض','ط','ظ','ع','غ','ف','ق','ك','ل','م','ن','ه','و','ي'
    };

    // Given expected frequencies for Arabic letters (from assignment)
    private static final double[] ARABIC_FREQUENCIES = {
            11.6,4.8,3.7,1.1,2.8,2.6,1.1,3.5,1.0,4.7,0.9,6.5,3.0,2.9,
            1.5,1.7,0.7,3.9,1.0,3.0,2.7,3.6,5.3,3.1,7.2,2.5,6.0,6.7
    };

    public static void main(String[] args) {
        // Scanner to read user input from console
        Scanner sc = new Scanner(System.in, StandardCharsets.UTF_8);

        try {
            // Ask user for API key (IMPORTANT: do not print this later)
            System.out.print("Enter the API Key: ");
            String apiKey = sc.nextLine();

            // Ask for plaintext message
            System.out.print("Enter the plaintext message: ");
            String plaintext = sc.nextLine();

            // Ask for Caesar shift value
            System.out.print("Enter the Caesar shift key: ");
            int shift = Integer.parseInt(sc.nextLine());

            // Step 1: Translate plaintext → Arabic using Google API
            String translatedText = translateText(apiKey, plaintext, "ar");

            System.out.println("\nTranslated Arabic text:");
            System.out.println(translatedText);

            // Step 2: Encrypt the Arabic text using Caesar cipher
            String encryptedText = caesarCipherArabic(translatedText, shift);

            System.out.println("\nEncrypted Arabic text:");
            System.out.println(encryptedText);

            // Step 3: Perform frequency analysis on encrypted text
            System.out.println("\nArabic Frequency Analysis:");
            performArabicFrequencyAnalysis(encryptedText);

        } catch (Exception e) {
            // Basic error handling
            System.out.println("Error occurred: " + e.getMessage());
            e.printStackTrace();
        } finally {
            sc.close(); // always close scanner
        }
    }

    // This method sends the text to Google Translate API and gets the translated result
    public static String translateText(String apiKey, String text, String targetLang) throws Exception {

        // API endpoint with key included
        String urlStr = "https://translation.googleapis.com/language/translate/v2?key=" + apiKey;

        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        // Set up request as POST
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);

        // Tell API we are sending JSON
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

        // Escape quotes so JSON doesn't break
        String safeText = text.replace("\"", "\\\"");

        // Build JSON request body
        String jsonInput = "{ \"q\": \"" + safeText + "\", \"target\": \"" + targetLang + "\" }";

        // Send request body to API
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonInput.getBytes(StandardCharsets.UTF_8));
        }

        // Read response from API
        BufferedReader br;

        if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
            br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        } else {
            br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
        }

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = br.readLine()) != null) {
            response.append(line.trim());
        }

        br.close();

        String jsonResponse = response.toString();

        // If API failed, throw error
        if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
            throw new RuntimeException("API request failed: " + jsonResponse);
        }

        // Extract only the translated text from JSON
        String translated = extractTranslatedText(jsonResponse);

        if (translated.isEmpty()) {
            throw new RuntimeException("Could not extract translated text.");
        }

        // Clean up any weird HTML encoding
        return decodeBasicHtmlEntities(translated);
    }

    // Simple way to pull "translatedText" from the JSON string
    public static String extractTranslatedText(String json) {
        String marker = "\"translatedText\":\"";
        int start = json.indexOf(marker);

        if (start == -1) return "";

        start += marker.length();
        int end = json.indexOf("\"", start);

        if (end == -1) return "";

        return json.substring(start, end);
    }

    // Fix some encoded characters like &quot; or &#39;
    public static String decodeBasicHtmlEntities(String text) {
        return text.replace("&#39;", "'")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">");
    }

    // Caesar cipher for Arabic letters only
    // Non-Arabic characters (spaces, punctuation) stay the same
    public static String caesarCipherArabic(String input, int shift) {
        StringBuilder result = new StringBuilder();
        int length = ARABIC_ALPHABET.length;

        // Make sure shift stays within range
        shift = shift % length;
        if (shift < 0) shift += length;

        for (char c : input.toCharArray()) {
            int index = indexOfArabicChar(c);

            if (index != -1) {
                // Shift letter and wrap around
                int newIndex = (index + shift) % length;
                result.append(ARABIC_ALPHABET[newIndex]);
            } else {
                // Keep non-Arabic characters unchanged
                result.append(c);
            }
        }

        return result.toString();
    }

    // Finds index of Arabic character in alphabet array
    public static int indexOfArabicChar(char c) {
        for (int i = 0; i < ARABIC_ALPHABET.length; i++) {
            if (ARABIC_ALPHABET[i] == c) {
                return i;
            }
        }
        return -1;
    }

    // Performs frequency analysis on Arabic ciphertext
    public static void performArabicFrequencyAnalysis(String text) {
        int[] counts = new int[ARABIC_ALPHABET.length];
        int total = 0;

        // Count how many times each Arabic letter appears
        for (char c : text.toCharArray()) {
            int idx = indexOfArabicChar(c);
            if (idx != -1) {
                counts[idx]++;
                total++;
            }
        }

        // Print table header
        System.out.printf("%-5s %-10s %-12s %-12s%n", "Char", "Count", "Observed%", "Expected%");
        System.out.println("------------------------------------------------");

        // Compare observed vs expected frequencies
        for (int i = 0; i < ARABIC_ALPHABET.length; i++) {
            double observed = (total == 0) ? 0 : (counts[i] * 100.0 / total);

            System.out.printf("%-5s %-10d %-12.2f %-12.2f%n",
                    ARABIC_ALPHABET[i],
                    counts[i],
                    observed,
                    ARABIC_FREQUENCIES[i]);
        }

        System.out.println("\nTotal Arabic letters counted: " + total);

        // Note about Arabic direction (important for assignment)
        System.out.println("Note: Arabic is right-to-left visually, but Java still processes characters normally.");
    }
}