import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.stream.Collectors;

public class SimpleRagApp {

    static List<String> DOCUMENTS = List.of(
            "To reset your password, go to Settings, click Security, and choose Reset Password.",
            "A NullPointerException happens when you access a method or field on a null object.",
            "To deploy a Spring Boot app, build a JAR and run it using java -jar."
    );

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Ask a question:");
        String question = scanner.nextLine();

        List<String> relevantDocs = retrieveDocs(question);
        String prompt = buildPrompt(question, relevantDocs);
        String answer = callLlm(prompt);

        System.out.println("\n--- Answer ---");
        System.out.println(answer);
    }

    static List<String> retrieveDocs(String question) {
        Set<String> words = Arrays.stream(question.toLowerCase().split("\\s+"))
                .collect(Collectors.toSet());

        return DOCUMENTS.stream()
                .filter(doc ->
                        words.stream().anyMatch(w -> doc.toLowerCase().contains(w))
                )
                .collect(Collectors.toList());
    }

    static String buildPrompt(String question, List<String> docs) {
        String context = docs.isEmpty()
                ? "No relevant context found."
                : String.join("\n", docs);

        return """
        You are a helpful assistant.
        Answer the question using ONLY the context below.
        If the answer is not in the context, say "I don't know".

        Context:
        %s

        Question:
        %s
        """.formatted(context, question);
    }

    static String callLlm(String prompt) {
        try {
            // 🔑 Proper JSON escaping
            String escapedPrompt = prompt
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "");

            String body = """
        {
          "model": "phi",
          "prompt": "%s",
          "stream": false
        }
        """.formatted(escapedPrompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:11434/api/generate"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            return response.body();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
