# FakeFrames Party — Optional 1-Tap In-App Feedback Relay

When you deploy this free Cloudflare Worker and configure `FEEDBACK_ENDPOINT_URL`, the **Send report** button in **Feedback & Bugs** sends reports straight from the app into GitHub Issues without requiring players to have a GitHub account, and without ever embedding a GitHub token in the APK.

## Setup (~2 minutes, free Cloudflare Workers plan)

1. Push `Aayushedu/FakeFrame` to GitHub (so Issues can be opened there).
2. Create a fine-grained GitHub Personal Access Token with **Issues: Read and write** permission scoped only to `Aayushedu/FakeFrame`.
3. Deploy `feedback-worker.js` to Cloudflare Workers (`npx wrangler deploy feedback-worker.js --name fakeframes-feedback`), then set the secret:
   ```bash
   npx wrangler secret put GITHUB_TOKEN
   ```
4. Configure either `local.properties` or environment variables before building the APK:
   ```properties
   FEEDBACK_ENDPOINT_URL=https://fakeframes-feedback.<your-subdomain>.workers.dev
   FEEDBACK_SUPPORT_EMAIL=you@example.com
   ```
   If `FEEDBACK_ENDPOINT_URL` is blank, **Send report** automatically opens the player's Email app / Android share sheet instead so reports always stay functional.
