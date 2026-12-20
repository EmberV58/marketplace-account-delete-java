package example;

import java.net.http.HttpClient;

public final class AccountDeletionExample {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("account id required");
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        String accountId = args[0];
        String accountKeyId = "key-for-" + accountId;
        MarketplaceAccountDeletionService service = new MarketplaceAccountDeletionService();
        MarketplaceAccountDeletionService.DeletionPlan plan = service.deleteAccount(
                accountId, accountKeyId,
                new MarketplaceAccountDeletionService.InfraiGateway(HttpClient.newHttpClient(), key));
        System.out.println(plan);
    }
}
