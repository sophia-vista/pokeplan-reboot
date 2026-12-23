const MAX_ITEMS = 100;
const MAX_CHARS = 200000;

const KINDS = {
  "plan.task": "title*, notes, rank (E D C B A), list, planned (date), time, evening, due (date and time), estimateMinutes",
  "plan.event": "title*, date*, time, minutes, lastDate, place, notes",
  "care.routine": "name*, days (weekdays, or 'mon, thu'), time",
  "heal.water": "amount* (ml), drink, date, time",
  "heal.weight": "value*, unit (kg lb), date, time",
  "heal.sleep": "asleep*, woke*, date, note",
  "heal.activity": "type* (WALK RUN CYCLE SWIM STRENGTH STRETCH OTHER), minutes*, km, date, time, note",
  "mint.expense": "amount*, account*, category, payee, note, date",
  "mint.income": "amount*, account*, category, payee, note, date",
  "mint.bill": "payee*, amount, account, category, date, repeats (ONCE WEEKLY MONTHLY SEMI_MONTHLY SEMI_ANNUAL YEARLY)",
  "base.shopping": "name*",
  "base.chore": "name*, day, repeat (once daily weekly monthly yearly)",
  "base.supply": "name*, quantity, unit",
  "link.memory": "title*, text, date, person",
  "link.date": "title*, date*, person",
  "link.followup": "title*, day, person",
};

const TOOL = {
  name: "add_to_pokelife",
  title: "Add to PokéLife",
  description:
    "Prepare new records for the user's PokéLife app. Nothing is saved until the user opens the returned link on their phone, shares to PokéLife and taps Add, so give them the link and never say the items were added. " +
    "Dates are 2027-01-04, times 09:30. Never invent a value: leave optional fields out. Kinds and fields (* is needed): " +
    Object.entries(KINDS).map(([to, fields]) => `${to}: ${fields}`).join("; "),
  inputSchema: {
    type: "object",
    properties: {
      items: {
        type: "array",
        minItems: 1,
        maxItems: MAX_ITEMS,
        items: {
          type: "object",
          properties: {
            to: { type: "string", enum: Object.keys(KINDS) },
            fields: { type: "object" },
          },
          required: ["to", "fields"],
        },
      },
    },
    required: ["items"],
  },
  annotations: { readOnlyHint: true, destructiveHint: false, openWorldHint: false },
};

const SEND_PAGE = `<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Add to PokéLife</title>
<style>
body{font-family:system-ui,sans-serif;margin:0;padding:16px;background:#f6f3ea;color:#222}
li{background:#fff;border:2px solid #222;border-radius:8px;padding:12px;margin:8px 0;list-style:none}
ul{padding:0}small{display:block;color:#555;margin-top:4px;overflow-wrap:anywhere}
button{width:100%;padding:16px;font-size:18px;border:2px solid #222;border-radius:8px;background:#e3350d;color:#fff}
button+button{margin-top:8px;background:#fff;color:#222}
</style></head><body>
<h1>Add to PokéLife</h1><ul id="list"></ul>
<button id="share">Share to PokéLife</button><button id="copy">Copy instead</button>
<p id="note">Nothing is saved until you tap Add in PokéLife.</p>
<script>
const note = document.getElementById("note");
let text = "";
try {
  const bytes = Uint8Array.from(atob(location.hash.slice(1).replace(/-/g, "+").replace(/_/g, "/")), c => c.charCodeAt(0));
  text = new TextDecoder().decode(bytes);
  for (const item of JSON.parse(text).items) {
    const row = document.createElement("li");
    const detail = document.createElement("small");
    row.textContent = item.to;
    detail.textContent = Object.entries(item.fields).map(([k, v]) => k + ": " + v).join(", ");
    row.append(detail);
    document.getElementById("list").append(row);
  }
} catch (e) {
  text = "";
  note.textContent = "This link holds no items.";
}
document.getElementById("share").onclick = async () => {
  if (!text) return;
  try {
    await navigator.share({ text });
  } catch (e) {
    if (e.name !== "AbortError") note.textContent = "Sharing did not work here. Use Copy instead.";
  }
};
document.getElementById("copy").onclick = async () => {
  if (!text) return;
  await navigator.clipboard.writeText(text);
  note.textContent = "Copied. Share or paste it into PokéLife.";
};
</script></body></html>`;

function problem(items) {
  if (!Array.isArray(items) || items.length === 0) return "items must be a list with at least one item.";
  if (items.length > MAX_ITEMS) return `At most ${MAX_ITEMS} items.`;
  for (const [i, item] of items.entries()) {
    if (!item || !Object.hasOwn(KINDS, item.to)) return `Item ${i + 1}: unknown "to".`;
    if (!item.fields || typeof item.fields !== "object" || Array.isArray(item.fields)) return `Item ${i + 1}: "fields" must be an object.`;
  }
  return null;
}

function encode(text) {
  let binary = "";
  for (const byte of new TextEncoder().encode(text)) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function callTool(params, origin) {
  if (params?.name !== TOOL.name) return null;
  const items = params.arguments?.items;
  const wrong = problem(items);
  if (wrong) return { isError: true, content: [{ type: "text", text: wrong }] };
  const answer = JSON.stringify({ pokelife: 1, items: items.map(({ to, fields }) => ({ op: "add", to, fields })) });
  if (answer.length > MAX_CHARS) return { isError: true, content: [{ type: "text", text: "Too big. Send fewer items." }] };
  return {
    content: [{ type: "text", text: `Not saved yet. Give the user this link to open on their phone: ${origin}/send#${encode(answer)}` }],
  };
}

function answerTo(message, origin) {
  const { id, method, params } = message;
  const ok = result => ({ jsonrpc: "2.0", id, result });
  const fail = (code, text) => ({ jsonrpc: "2.0", id, error: { code, message: text } });
  if (method === "initialize") {
    return ok({
      protocolVersion: params?.protocolVersion ?? "2025-06-18",
      capabilities: { tools: {} },
      serverInfo: { name: "pokelife-spike", version: "0.0.1" },
    });
  }
  if (method === "ping") return ok({});
  if (method === "tools/list") return ok({ tools: [TOOL] });
  if (method === "tools/call") {
    const result = callTool(params, origin);
    return result ? ok(result) : fail(-32602, "Unknown tool");
  }
  return fail(-32601, "Method not found");
}

export default {
  async fetch(request) {
    const url = new URL(request.url);
    if (url.pathname === "/send" && request.method === "GET") {
      return new Response(SEND_PAGE, {
        headers: { "content-type": "text/html; charset=utf-8", "referrer-policy": "no-referrer", "cache-control": "no-store" },
      });
    }
    if (url.pathname !== "/mcp") return new Response("Not found", { status: 404 });
    if (request.method !== "POST") return new Response(null, { status: 405, headers: { allow: "POST" } });
    let message;
    try {
      message = await request.json();
    } catch {
      return Response.json({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "Parse error" } }, { status: 400 });
    }
    if (!message || typeof message.method !== "string") {
      return Response.json({ jsonrpc: "2.0", id: null, error: { code: -32600, message: "Invalid request" } }, { status: 400 });
    }
    if (message.id === undefined) return new Response(null, { status: 202 });
    return Response.json(answerTo(message, url.origin));
  },
};
