import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TimeStoriesAPI {

    private static final String TIME_URL = "https://time.com";

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8000), 0);
        server.createContext("/getTimeStories", new TimeHandler());
        server.setExecutor(null);
        System.out.println("Server running at http://localhost:8000/getTimeStories");
        server.start();
    }

    static class TimeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String jsonResponse;

            try {
                // Fetch HTML and parse with Jsoup
                Document doc = Jsoup.connect(TIME_URL).get();
                Elements articles = doc.select("a[href^=/20]"); // Links starting with /20 (for year-based news URLs)

                List<String> stories = new ArrayList<>();
                Set<String> seen = new HashSet<>();

                for (Element article : articles) {
                    if (stories.size() >= 6) break; // Limit to 6 stories
                    String link = TIME_URL + article.attr("href");
                    String title = article.text().trim();
                    if (!title.isEmpty() && !seen.contains(link)) {
                        seen.add(link);
                        stories.add("{\"title\":\"" + escapeJson(title) + "\", \"link\":\"" + link + "\"}");
                    }
                }

                jsonResponse = "[" + String.join(",", stories) + "]";

            } catch (Exception e) {
                jsonResponse = "{\"error\":\"" + e.getMessage() + "\"}";
            }

            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, jsonResponse.getBytes().length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(jsonResponse.getBytes());
            }
        }

        private String escapeJson(String str) {
            return str.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }
}
