// Cloudflare Worker: Receives JSON feedback from FakeFrames Party and opens a GitHub Issue.
// Keep GITHUB_TOKEN strictly in Cloudflare Worker Secrets (never inside the Android APK).
export default {
  async fetch(request, env) {
    if (request.method !== "POST") {
      return new Response(JSON.stringify({ error: "Method not allowed" }), {
        status: 405,
        headers: { "Content-Type": "application/json" }
      });
    }

    let payload;
    try {
      payload = await request.json();
    } catch {
      return new Response(JSON.stringify({ error: "Invalid JSON" }), {
        status: 400,
        headers: { "Content-Type": "application/json" }
      });
    }

    const title = String(payload.title || "").trim().slice(0, 120);
    const body = String(payload.body || "").trim().slice(0, 2000);
    const rawLabel = payload.label === "bug" ? "bug" : "enhancement";

    if (!title || !body) {
      return new Response(JSON.stringify({ error: "Title and body are required" }), {
        status: 400,
        headers: { "Content-Type": "application/json" }
      });
    }

    const owner = env.GITHUB_OWNER || "Aayushedu";
    const repo = env.GITHUB_REPO || "FakeFrame";

    const ghResp = await fetch(`https://api.github.com/repos/${owner}/${repo}/issues`, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.GITHUB_TOKEN}`,
        "Accept": "application/vnd.github+json",
        "User-Agent": "FakeFramesParty-Feedback-Worker",
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        title,
        body,
        labels: [rawLabel, "in-app-feedback"]
      })
    });

    if (!ghResp.ok) {
      return new Response(JSON.stringify({ error: "GitHub API rejected issue" }), {
        status: 502,
        headers: { "Content-Type": "application/json" }
      });
    }

    const created = await ghResp.json();
    return new Response(JSON.stringify({
      ok: true,
      issueNumber: created.number,
      url: created.html_url
    }), {
      status: 201,
      headers: { "Content-Type": "application/json" }
    });
  }
};
