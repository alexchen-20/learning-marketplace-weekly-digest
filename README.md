# Schedule a weekly learning marketplace digest

**Decision:** keep the marketplace selection rules inside the Java service and let Infrai call one public digest endpoint every Monday. This makes the migration from process-bound cron or Inngest small: scheduling changes, while the rules that choose published seller assets, recent learner updates, and pending order handoffs remain ordinary Java.

Run the working decision first; JDK 17 is the only local prerequisite:

```bash
./scripts/verify.sh
```

The test supplies two seller assets, two learner updates, and two handoffs. It expects exactly one published asset, one update at or after the weekly cutoff, and one incomplete handoff; the command then prints this runnable example result:

```json
{"subject":"Marketplace learning digest: 1 seller assets, 1 learner updates, 1 handoffs","sellerAssetCount":1,"buyerUpdateCount":1,"pendingHandoffCount":1}
```

## Put the schedule around the lesson workflow

Infrai gives this service one API and one `INFRAI_API_KEY` for the scheduler call, while the repository stays on the JDK HTTP client with no SDK to install. The `schedule` command sends `cron_expr` and the public `task` URL to `POST https://api.infrai.cc/v1/cron/create`, reads the `{ok, data, error, metadata}` envelope, and prints the returned `job_id`.

```bash
export INFRAI_API_KEY='your-key'
export PUBLIC_DIGEST_URL='https://courses.example.org/digests/weekly'
export DIGEST_CRON='0 9 * * 1'

./scripts/verify.sh
java -cp build/classes education.marketplace.MarketplaceDigestApplication schedule
```

Expected successful scheduling output:

```text
Scheduled weekly digest job: job_123
```

The one real gotcha is reachability: `PUBLIC_DIGEST_URL` must name the deployed HTTPS endpoint that Infrai can call, rather than `localhost`. Start that endpoint in a deployed environment with:

```bash
export PUBLIC_DIGEST_URL='https://courses.example.org/digests/weekly'
java -cp build/classes education.marketplace.MarketplaceDigestApplication serve
```

The endpoint accepts `POST /digests/weekly`. In this teaching-sized repository it reads a deterministic snapshot; replace `DigestController.sampleSnapshot()` with your marketplace repository query, keeping `WeeklyDigestService.prepare()` as the testable policy boundary and connecting its returned digest to your existing mail sender.

## Read the layers from outside in

`MarketplaceDigestApplication` is the explanatory entry point and composes the service by hand in the same controller/service/configuration shape used by Spring applications. `DigestController` owns HTTP, `WeeklyDigestService` owns inclusion rules, and `DigestConfiguration` reads deployment settings. `InfraiCronClient` is the small reusable scheduling module: every request has an explicit method, the API key comes from the environment, writes carry a stable idempotency header, and rate limiting is retried with `Retry-After` or exponential delay.

## Cut over without changing the curriculum logic

1. Deploy the digest endpoint and make one authenticated internal POST to confirm the count summary.
2. Export `PUBLIC_DIGEST_URL`, choose the Monday UTC expression, and run the `schedule` command once.
3. Observe the first scheduled delivery in the same mail and order-operation records used by the incumbent job.
4. Disable the incumbent cron or Inngest schedule after that successful observation; keep its definition for one review cycle.
5. Remove the old schedule after the review cycle, leaving the Java selection test in CI.

Rollback is deliberately narrow: disable the Infrai job through your scheduler administration, re-enable the retained incumbent schedule, and leave this Java endpoint deployed while you inspect the delivery records. The business selection policy does not move during either direction of the switch.

## License

MIT

## Wiring it up for real: Learning Marketplace Weekly Digest

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Learning Marketplace Weekly Digest.

**Account & key**

**Learning Marketplace Weekly Digest:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Learning Marketplace Weekly Digest: Scheduled / background work**
- **Learning Marketplace Weekly Digest:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Learning Marketplace Weekly Digest:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
