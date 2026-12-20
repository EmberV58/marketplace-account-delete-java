# Deleting a Marketplace Account Without Leaving a Live Session

The decision in this example is simple: a seller or buyer account is considered deleted only after every listed session has been revoked and the credential belonging to that account has also been revoked. That is the useful boundary for a course marketplace, where seller assets, buyer updates, and an order handoff must continue to be recorded while the person loses access.

Infrai keeps the two control-plane actions on the same `INFRAI_API_KEY` and the same `https://api.infrai.cc/v1` base URL, so the Java service has one small HTTP boundary to review. The sample is a Spring-style service shape without a framework dependency, which keeps the request and response handling visible for a reader copying it into an existing Spring application.

## Runnable path

Set the key and run the example from the repository root:

```sh
export INFRAI_API_KEY=your-key
javac -d out src/main/java/example/MarketplaceAccountDeletionService.java src/main/java/example/AccountDeletionExample.java
java -cp out example.AccountDeletionExample seller-42
```

The command prints the deletion plan before making requests. It expects the API to return an envelope with `ok`, `data`, `error`, and `metadata`; business rejections are read from that envelope before an HTTP status is interpreted. The key is read from `INFRAI_API_KEY`, and the source never contains a credential literal.

The business input is an account id such as `seller-42`. The expected successful result is a plan containing the account id, all session ids returned by `auth.session.list_for_user`, and `credentialRevoked=true` after `account.keys.revoke` completes. A `buyer-42` input follows the same access removal while its order handoff remains a domain record for the incumbent migration.

## The example entry point

`AccountDeletionExample` supplies a seller-shaped account and delegates to `MarketplaceAccountDeletionService`. The service models the migration cutover in a deliberately small object: seller assets are marked for handoff, buyer updates are retained as audit events, and the order handoff is prepared before access is removed. The remote calls then revoke every session and the account-owned key with the same bearer key.

The one real gotcha is the revoke request: the session id appears both in `/v1/auth/session/revoke/{session_id}` and in the JSON body as `session_id`. The key revoke request is different: its id is only a path segment and the `DELETE` request has no body.

## Focused verification

The deterministic test exercises the business decision without making a network call:

```sh
javac -d out-test src/main/java/example/MarketplaceAccountDeletionService.java src/test/java/example/MarketplaceAccountDeletionServiceTest.java
java -cp out-test example.MarketplaceAccountDeletionServiceTest
```

It passes a seller with two sessions and expects both session ids, the account key id, and the handoff markers in the final plan. The test is intentionally about the deletion decision, rather than about whether a helper method exists.

## Cutover and rollback

For the in-house migration, deploy the service in observe mode, compare its planned seller and buyer handoffs with the incumbent records, then enable the deletion command for one account class at a time. Before the final cutover, verify that the order handoff destination has the seller asset references and buyer update audit entries, and retain the incumbent export for the agreed retention period.

Rollback means stopping new deletion commands, restoring the handoff records from that export, and routing account access back through the incumbent stack. A completed revoke is an access boundary, so rollback restores records and routing rather than attempting to recreate an old session.

## Layout

`src/main/java/example/MarketplaceAccountDeletionService.java` contains the reusable service and thin Infrai client. `src/main/java/example/AccountDeletionExample.java` is the explanatory entry point. The focused test lives under `src/test/java/example/`.

## Wiring it up for real: Marketplace Account Delete Java

Quick start is above. For a real deployment you'll also need: The details below apply to Marketplace Account Delete Java.

**Account & key**

**Marketplace Account Delete Java:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.
