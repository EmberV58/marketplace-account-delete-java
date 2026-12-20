package example;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public final class MarketplaceAccountDeletionService {
    static final String BASE_URL = "https://api.infrai.cc/v1";

    public interface Gateway {
        List<String> listSessions(String userId) throws Exception;
        void revokeSession(String sessionId) throws Exception;
        void revokeAccountKey(String keyId) throws Exception;
    }

    public record DeletionPlan(String accountId, List<String> sellerAssets,
                               List<String> buyerUpdates, String orderHandoff,
                               List<String> revokedSessions, boolean credentialRevoked) {}

    public DeletionPlan deleteAccount(String accountId, String accountKeyId, Gateway gateway) throws Exception {
        List<String> sessions = gateway.listSessions(accountId);
        for (String sessionId : sessions) {
            gateway.revokeSession(sessionId);
        }
        gateway.revokeAccountKey(accountKeyId);
        return new DeletionPlan(accountId,
                List.of("seller-assets:" + accountId),
                List.of("buyer-update:audit:" + accountId),
                "order-handoff:" + accountId,
                List.copyOf(sessions), true);
    }

    public static final class InfraiGateway implements Gateway {
        private final HttpClient client;
        private final String apiKey;

        public InfraiGateway(HttpClient client, String apiKey) {
            this.client = client;
            this.apiKey = apiKey;
        }

        @Override
        public List<String> listSessions(String userId) throws Exception {
            String body = send("GET", "/v1/auth/session/list_for_user/" + encode(userId), "");
            List<String> ids = new ArrayList<>();
            String marker = "\"session_id\":\"";
            int at = 0;
            while ((at = body.indexOf(marker, at)) >= 0) {
                int start = at + marker.length();
                int end = body.indexOf('"', start);
                if (end < 0) break;
                ids.add(body.substring(start, end));
                at = end + 1;
            }
            return ids;
        }

        @Override
        public void revokeSession(String sessionId) throws Exception {
            send("POST", "/v1/auth/session/revoke/" + encode(sessionId),
                    "{\"session_id\":\"" + json(sessionId) + "\"}");
        }

        @Override
        public void revokeAccountKey(String keyId) throws Exception {
            send("DELETE", "/v1/account/keys/revoke/" + encode(keyId), "");
        }

        private String send(String method, String path, String body) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .method(method, body.isEmpty() ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body))
                    .build();
            for (int attempt = 0; attempt < 3; attempt++) {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                String envelope = response.body();
                if (envelope.contains("\"ok\":false")) {
                    throw new IOException("Infrai business rejection: " + envelope);
                }
                if (response.statusCode() == 429) {
                    long retryAfter = response.headers().firstValue("Retry-After")
                            .map(InfraiGateway::seconds).orElse(1L);
                    Thread.sleep(Math.min(8000L, retryAfter * 1000L * (1L << attempt)));
                    continue;
                }
                if (response.statusCode() >= 500) {
                    throw new IOException("Infrai transport response: " + response.statusCode());
                }
                return envelope;
            }
            throw new IOException("Infrai request retry limit reached");
        }

        private static long seconds(String value) {
            try { return Math.max(1L, Long.parseLong(value)); }
            catch (NumberFormatException ignored) { return 1L; }
        }

        private static String encode(String value) { return value.replace(" ", "%20"); }
        private static String json(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    }
}
