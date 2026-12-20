package example;

import java.util.List;

public final class MarketplaceAccountDeletionServiceTest {
    public static void main(String[] args) throws Exception {
        RecordingGateway gateway = new RecordingGateway();
        MarketplaceAccountDeletionService.DeletionPlan plan =
                new MarketplaceAccountDeletionService().deleteAccount("seller-42", "key-7", gateway);
        check(plan.revokedSessions().equals(List.of("session-a", "session-b")), "all sessions are revoked");
        check(gateway.revoked.equals(List.of("session-a", "session-b")), "revoke order is preserved");
        check(gateway.key.equals("key-7"), "account key is revoked");
        check(plan.credentialRevoked(), "credential state is visible");
        check(plan.orderHandoff().equals("order-handoff:seller-42"), "order handoff is prepared");
        System.out.println("PASS");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class RecordingGateway implements MarketplaceAccountDeletionService.Gateway {
        private final List<String> revoked = new java.util.ArrayList<>();
        private String key;
        public List<String> listSessions(String userId) { return List.of("session-a", "session-b"); }
        public void revokeSession(String sessionId) { revoked.add(sessionId); }
        public void revokeAccountKey(String keyId) { key = keyId; }
    }
}
