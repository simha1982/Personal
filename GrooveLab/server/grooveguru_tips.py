#!/usr/bin/env python3
"""Groove Guru AI tips service.

POST /grooveguru/api/tips with anonymous practice numbers (no names, no IDs, no video):
  {"style": "Bollywood", "age": "9-12", "score": 72, "offsetMs": 140,
   "limbs": {"left upper arm": 81, ...}, "moves": [{"name": "Thumka", "score": 64}], "lang": "en"}
Returns {"tips": ["...", "...", "..."]} written by Groq for a young dancer.

Nothing is stored or logged except counts. Runs with the Python standard library only.
Env: GROQ_API_KEY (required), GROQ_MODEL (default below), PORT (default 8130).
"""
import json, os, re, time, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

KEY = os.environ.get("GROQ_API_KEY", "")
MODEL = os.environ.get("GROQ_MODEL", "qwen/qwen3.8-27b")
PORT = int(os.environ.get("PORT", "8130"))
STYLES = {"Bollywood", "Bharatanatyam", "Kuchipudi", "Kathak", "Bhangra", "Folk", "Western", "Hip-hop", "Dance Fitness"}
AGES = {"9-12", "13-15", "16-20"}
LIMBS = {f"{s} {p}" for s in ("left", "right") for p in ("upper arm", "forearm", "thigh", "shin")}
NAME = re.compile(r"^[A-Za-z0-9 '&()\-]{1,40}$")
BAD = re.compile(r"\b(kill|die|hate|stupid|fat|ugly|sexy|diet|weight)\b", re.I)
RATE = {}  # ip -> [window start, count]; memory only
stats = {"served": 0, "bad": 0, "ai_fail": 0}

SYSTEM = (
    "You are Guru, a warm, encouraging dance teacher in a children's dance app. "
    "Write exactly 3 short tips (max 18 words each) for the young dancer, based only on the numbers given. "
    "Be positive and specific about body parts, timing and moves. Never mention weight, body shape, looks, "
    "food or diets. No names, no questions, no links, no emojis. Simple English a 9-year-old understands. "
    "Reply as JSON: {\"tips\": [\"...\", \"...\", \"...\"]}"
)


def clean(body):
    d = json.loads(body)
    style = d.get("style") if d.get("style") in STYLES else "Western"
    age = d.get("age") if d.get("age") in AGES else "9-12"
    score = max(0, min(100, int(d.get("score", 0))))
    offset = max(-1000, min(1000, int(d.get("offsetMs", 0))))
    limbs = {k: max(0, min(100, int(v))) for k, v in (d.get("limbs") or {}).items() if k in LIMBS}
    moves = []
    for m in (d.get("moves") or [])[:12]:
        n = str(m.get("name", ""))
        if NAME.match(n):
            moves.append({"name": n, "score": max(0, min(100, int(m.get("score", 0))))})
    return {"style": style, "age": age, "score": score, "offsetMs": offset, "limbs": limbs, "moves": moves}


def ask_groq(facts):
    req = urllib.request.Request(
        "https://api.groq.com/openai/v1/chat/completions",
        data=json.dumps({
            "model": MODEL, "temperature": 0.6, "max_tokens": 220,
            "response_format": {"type": "json_object"},
            "messages": [{"role": "system", "content": SYSTEM},
                         {"role": "user", "content": "Practice results: " + json.dumps(facts)}],
        }).encode(),
        headers={"Authorization": "Bearer " + KEY, "Content-Type": "application/json", "User-Agent": "GrooveGuruTips/1"},
    )
    with urllib.request.urlopen(req, timeout=12) as r:
        out = json.loads(r.read())
    tips = json.loads(out["choices"][0]["message"]["content"]).get("tips", [])
    tips = [re.sub(r"\s+", " ", str(t)).strip()[:140] for t in tips if isinstance(t, str)]
    tips = [t for t in tips if t and not BAD.search(t) and "http" not in t]
    return tips[:3]


class H(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass  # no access logs

    def send(self, code, obj):
        b = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(b)))
        self.end_headers()
        self.wfile.write(b)

    def do_GET(self):
        if self.path.rstrip("/").endswith("/health"):
            return self.send(200, {"ok": True, "model": MODEL, **stats})
        self.send(404, {"error": "not found"})

    def do_POST(self):
        if not self.path.rstrip("/").endswith("/tips"):
            return self.send(404, {"error": "not found"})
        ip = self.headers.get("X-Forwarded-For", self.client_address[0]).split(",")[0].strip()
        now = time.time()
        w = RATE.get(ip)
        if not w or now - w[0] > 3600:
            w = RATE[ip] = [now, 0]
        w[1] += 1
        if w[1] > 30:
            return self.send(429, {"error": "slow down"})
        if len(RATE) > 50000:
            RATE.clear()
        try:
            n = int(self.headers.get("Content-Length", "0"))
            if n <= 0 or n > 4000:
                raise ValueError("size")
            facts = clean(self.rfile.read(n))
        except Exception:
            stats["bad"] += 1
            return self.send(400, {"error": "bad request"})
        try:
            tips = ask_groq(facts)
            if not tips:
                raise ValueError("empty")
            stats["served"] += 1
            return self.send(200, {"tips": tips})
        except Exception:
            stats["ai_fail"] += 1
            return self.send(503, {"error": "AI busy"})


if __name__ == "__main__":
    if not KEY:
        raise SystemExit("GROQ_API_KEY is not set")
    ThreadingHTTPServer(("127.0.0.1", PORT), H).serve_forever()
