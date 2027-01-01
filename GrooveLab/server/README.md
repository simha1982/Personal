# Groove Guru AI tips service

Small Python (stdlib only) service on the VM. The app sends anonymous practice numbers and gets 3 tips written by Groq.

- Run as systemd `grooveguru-tips`, listening on 127.0.0.1:8130 (pokersquare 8110, insights 8120).
- Env file (not in git): `GROQ_API_KEY=...` (reuse the PathPulse Groq key), optional `GROQ_MODEL`.
- Caddy: `handle /grooveguru/* { reverse_proxy <host>:8130 }` on apps.ishtahsoft.com.
- Health: https://apps.ishtahsoft.com/grooveguru/api/health
- No data stored; no access logs; 30 requests per IP per hour.
