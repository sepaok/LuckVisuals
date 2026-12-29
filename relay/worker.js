// Luck Visuals relay: przekazuje emotki i kosmetyki między graczami z modem na tym samym serwerze.
import { DurableObject } from "cloudflare:workers";

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const int = (v, min, max, def) => (Number.isInteger(v) && v >= min && v <= max ? v : def);
const num = (v, min, max, def) => (Number.isFinite(v) && v >= min && v <= max ? v : def);

function clean(m) {
  if (!m || typeof m.u !== "string" || !UUID.test(m.u)) return null;
  const n = Array.isArray(m.n) ? m.n : [];
  return {
    u: m.u,
    e: int(m.e, -1, 31, -1),
    w: num(m.w, -1e6, 1e6, 0),
    x: num(m.x, -3.1e7, 3.1e7, 0), y: num(m.y, -4096, 4096, 0), z: num(m.z, -3.1e7, 3.1e7, 0),
    n: [0, 1, 2, 3, 4, 5, 6, 7].map((i) => int(n[i], 0, 63, 0)),
    c: int(m.c, 0, 1, 0),
    at: Date.now() - num(m.a, 0, 86400000, 0),
  };
}

const wire = (s) => JSON.stringify({ u: s.u, e: s.e, w: s.w, x: s.x, y: s.y, z: s.z, n: s.n, c: s.c, a: Date.now() - s.at });

export class Room extends DurableObject {
  async fetch() {
    if (this.ctx.getWebSockets().length >= 100) return new Response("full", { status: 503 });
    const [client, server] = Object.values(new WebSocketPair());
    this.ctx.acceptWebSocket(server);
    server.serializeAttachment({ s: null, win: 0, count: 0 });
    for (const ws of this.ctx.getWebSockets()) {
      const s = ws !== server && ws.deserializeAttachment()?.s;
      if (s) server.send(wire(s));
    }
    return new Response(null, { status: 101, webSocket: client });
  }

  webSocketMessage(ws, data) {
    if (typeof data !== "string" || data.length > 600) return;
    const att = ws.deserializeAttachment();
    const win = Math.floor(Date.now() / 1000);
    att.count = att.win === win ? att.count + 1 : 1;
    att.win = win;
    if (att.count > 6) return ws.serializeAttachment(att);
    let s = null;
    try { s = clean(JSON.parse(data)); } catch {}
    if (!s || (att.s && att.s.u !== s.u)) return ws.serializeAttachment(att); // jedno połączenie = jeden gracz
    att.s = s;
    ws.serializeAttachment(att);
    this.broadcast(ws, wire(s));
  }

  webSocketClose(ws) { this.gone(ws); }
  webSocketError(ws) { this.gone(ws); }

  gone(ws) {
    const u = ws.deserializeAttachment()?.s?.u;
    if (u) this.broadcast(ws, JSON.stringify({ u, gone: 1 }));
    try { ws.close(1000); } catch {}
  }

  broadcast(from, text) {
    for (const ws of this.ctx.getWebSockets()) if (ws !== from) try { ws.send(text); } catch {}
  }
}

export default {
  async fetch(request, env) {
    const room = new URL(request.url).pathname.match(/^\/r\/([0-9a-f]{64})$/);
    if (!room) return new Response("Luck Visuals relay");
    if (request.headers.get("Upgrade") !== "websocket") return new Response("websocket only", { status: 426 });
    return env.ROOM.get(env.ROOM.idFromName(room[1])).fetch(request);
  },
};
