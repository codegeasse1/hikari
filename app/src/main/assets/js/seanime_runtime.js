/*
 * Hikari — Clean-room Seanime extension runtime for QuickJS.
 * Original Hikari implementation based on the public Seanime extension API contract.
 */
(function (G) {
  "use strict";

  var toStr = function (v) { return v === undefined || v === null ? "" : String(v); };
  var hostCall = function (ch, args) { return sendMessage(ch, JSON.stringify(args || [])); };
  var rawFetch = G.fetch;

  // ---- UTF-8 / Base64 / Hex / Latin-1 byte helpers --------------------------
  function utf8ToBytes(s) {
    s = toStr(s);
    var out = [];
    for (var i = 0; i < s.length; i++) {
      var c = s.charCodeAt(i);
      if (c >= 0xd800 && c < 0xdc00 && i + 1 < s.length) {
        var d = s.charCodeAt(i + 1);
        if (d >= 0xdc00 && d < 0xe000) {
          c = 0x10000 + ((c - 0xd800) << 10) + (d - 0xdc00);
          i++;
        }
      }
      if (c < 0x80) out.push(c);
      else if (c < 0x800) out.push(0xc0 | (c >> 6), 0x80 | (c & 63));
      else if (c < 0x10000) out.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 63), 0x80 | (c & 63));
      else out.push(0xf0 | (c >> 18), 0x80 | ((c >> 12) & 63), 0x80 | ((c >> 6) & 63), 0x80 | (c & 63));
    }
    return new Uint8Array(out);
  }

  function bytesToUtf8(b) {
    var s = "", i = 0;
    while (i < b.length) {
      var c = b[i++];
      if (c < 0x80) { s += String.fromCharCode(c); continue; }
      var need = c >= 0xf0 ? 3 : c >= 0xe0 ? 2 : c >= 0xc0 ? 1 : 0;
      if (need === 0) { s += "\ufffd"; continue; }
      var cp = need === 3 ? (c & 7) : need === 2 ? (c & 15) : (c & 31);
      for (var k = 0; k < need && i < b.length; k++) cp = (cp << 6) | (b[i++] & 63);
      if (cp >= 0x10000) {
        cp -= 0x10000;
        s += String.fromCharCode(0xd800 + (cp >> 10), 0xdc00 + (cp & 1023));
      } else {
        s += String.fromCharCode(cp);
      }
    }
    return s;
  }

  function latin1ToBytes(s) {
    s = toStr(s);
    var out = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) out[i] = s.charCodeAt(i) & 0xff;
    return out;
  }

  function bytesToLatin1(b) {
    var out = "";
    for (var i = 0; i < b.length; i++) out += String.fromCharCode(b[i]);
    return out;
  }

  function bytesToHex(b) {
    var out = "";
    for (var i = 0; i < b.length; i++) {
      out += (b[i] < 16 ? "0" : "") + b[i].toString(16);
    }
    return out;
  }

  function hexToBytes(h) {
    h = toStr(h).replace(/[^0-9a-fA-F]/g, "");
    if (h.length % 2) h = "0" + h;
    var out = new Uint8Array(h.length / 2);
    for (var i = 0; i < out.length; i++) out[i] = parseInt(h.substr(i * 2, 2), 16);
    return out;
  }

  function bytesToBase64(b) { return G.btoa(bytesToLatin1(b)); }

  function base64ToBytes(s) {
    s = toStr(s).replace(/\s+/g, "").replace(/-/g, "+").replace(/_/g, "/");
    while (s.length % 4) s += "=";
    return latin1ToBytes(G.atob(s));
  }

  function asBytes(v) {
    if (v instanceof Uint8Array) return v;
    if (v instanceof ArrayBuffer) return new Uint8Array(v);
    if (v && v.__raw instanceof Uint8Array) return v.__raw;
    if (Array.isArray(v)) return new Uint8Array(v);
    if (v && typeof v === "object" && typeof v.length === "number") {
      return new Uint8Array(Array.prototype.slice.call(v));
    }
    return utf8ToBytes(toStr(v));
  }

  function joinBytes(a, b) {
    var out = new Uint8Array(a.length + b.length);
    out.set(a, 0);
    out.set(b, a.length);
    return out;
  }

  function encodeBytes(b, enc) {
    switch (toStr(enc || "utf8").toLowerCase()) {
      case "base64": return bytesToBase64(b);
      case "base64url": return bytesToBase64(b).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
      case "hex": return bytesToHex(b);
      case "latin1":
      case "binary": return bytesToLatin1(b);
      default: return bytesToUtf8(b);
    }
  }

  function decodeBytes(s, enc) {
    switch (toStr(enc || "utf8").toLowerCase()) {
      case "base64":
      case "base64url": return base64ToBytes(s);
      case "hex": return hexToBytes(s);
      case "latin1":
      case "binary": return latin1ToBytes(s);
      default: return utf8ToBytes(s);
    }
  }

  function wrapBuffer(bytes) {
    var buf = new Uint8Array(bytes);
    buf.toString = function (enc) { return encodeBytes(this, enc); };
    buf.equals = function (other) {
      var o = asBytes(other);
      if (o.length !== this.length) return false;
      for (var i = 0; i < o.length; i++) if (o[i] !== this[i]) return false;
      return true;
    };
    buf.toJSON = function () { return { type: "Buffer", data: Array.prototype.slice.call(this) }; };
    return buf;
  }

  G.$toBytes = function (v) { return asBytes(v); };
  G.$toString = function (v) { return typeof v === "string" ? v : bytesToUtf8(asBytes(v)); };
  G.Buffer = G.Buffer || {
    from: function (v, enc) { return wrapBuffer(typeof v === "string" ? decodeBytes(v, enc) : asBytes(v)); },
    alloc: function (n) { return wrapBuffer(new Uint8Array(n | 0)); },
    concat: function (list) {
      var out = new Uint8Array(0);
      (list || []).forEach(function (part) { out = joinBytes(out, asBytes(part)); });
      return wrapBuffer(out);
    },
    isBuffer: function (v) { return v instanceof Uint8Array; },
    byteLength: function (s, enc) { return decodeBytes(toStr(s), enc).length; },
  };

  // ---- Core utility globals -------------------------------------------------
  G.$clone = function (v) { return v === undefined ? undefined : JSON.parse(JSON.stringify(v)); };
  G.$replace = function (target, val) {
    if (target && typeof target === "object") {
      Object.keys(target).forEach(function (k) { delete target[k]; });
      Object.assign(target, val);
    }
  };
  G.$arrayOf = function () { return []; };
  G.$unmarshalJSON = function (data, dst) {
    var parsed = typeof data === "string" ? JSON.parse(data) : data;
    if (dst && typeof dst === "object") Object.assign(dst, parsed);
    return parsed;
  };
  G.$await = function (v) { return v; };
  G.$sleep = function (ms) {
    var limit = Date.now() + Math.min(Math.max(0, Number(ms) || 0), 2000);
    while (Date.now() < limit) { /* busy wait capped to 2s */ }
  };
  G.$getUserPreference = function (key) {
    var v = (G.__SEA_PREFS || {})[toStr(key)];
    return (v === undefined || v === null) ? undefined : String(v);
  };

  // Per-extension persistent KV store bridged to SharedPreferences.
  function readKv(k) {
    var raw = hostCall("kv_get", ["sea:" + toStr(k)]);
    if (!raw) return undefined;
    try { return JSON.parse(raw); } catch (_) { return undefined; }
  }
  G.$store = {
    get: readKv,
    getUnsafe: readKv,
    set: function (k, v) { hostCall("kv_set", ["sea:" + toStr(k), JSON.stringify(v === undefined ? null : v)]); },
    has: function (k) { return readKv(k) !== undefined; },
    remove: function (k) { hostCall("kv_delete", ["sea:" + toStr(k)]); },
    getOrSet: function (k, fn) {
      var cur = readKv(k);
      if (cur !== undefined) return cur;
      var next = typeof fn === "function" ? fn() : fn;
      G.$store.set(k, next);
      return next;
    },
    keys: function () {
      var all = JSON.parse(hostCall("kv_keys", []) || "[]");
      return all.filter(function (k) { return k.indexOf("sea:") === 0; }).map(function (k) { return k.slice(4); });
    },
    values: function () { return G.$store.keys().map(readKv); },
    watch: function () { return function () {}; },
  };

  G.ChromeDP = {
    newBrowser: function () {
      return Promise.reject(new Error("This extension requires desktop Chrome (ChromeDP), which is unavailable on Android."));
    },
  };

  // ---- FormData & fetch wrapper --------------------------------------------
  function FormData() { this._entries = []; }
  FormData.prototype = {
    append: function (k, v, name) { this._entries.push([toStr(k), v, name]); },
    set: function (k, v, name) { this.delete(k); this.append(k, v, name); },
    get: function (k) {
      var key = toStr(k);
      for (var i = 0; i < this._entries.length; i++) if (this._entries[i][0] === key) return this._entries[i][1];
      return null;
    },
    getAll: function (k) {
      var key = toStr(k);
      return this._entries.filter(function (e) { return e[0] === key; }).map(function (e) { return e[1]; });
    },
    has: function (k) { return this.get(k) !== null; },
    delete: function (k) {
      var key = toStr(k);
      this._entries = this._entries.filter(function (e) { return e[0] !== key; });
    },
    forEach: function (fn) {
      var self = this;
      this._entries.forEach(function (e) { fn(e[1], e[0], self); });
    },
    entries: function () {
      return this._entries.map(function (e) { return [e[0], e[1]]; })[Symbol.iterator]();
    },
  };
  FormData.prototype[Symbol.iterator] = FormData.prototype.entries;
  G.FormData = G.FormData || FormData;

  function buildMultipart(fd, headers) {
    var boundary = "----HikariForm" + Math.random().toString(36).slice(2) + Date.now().toString(36);
    var out = "";
    fd._entries.forEach(function (e) {
      var isBin = e[1] instanceof Uint8Array || e[1] instanceof ArrayBuffer;
      out += "--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + e[0].replace(/"/g, "%22") + "\"";
      if (isBin || e[2]) {
        out += "; filename=\"" + toStr(e[2] || "blob").replace(/"/g, "%22") + "\"\r\nContent-Type: application/octet-stream";
      }
      out += "\r\n\r\n" + (isBin ? bytesToUtf8(asBytes(e[1])) : toStr(e[1])) + "\r\n";
    });
    out += "--" + boundary + "--\r\n";
    Object.keys(headers).forEach(function (k) { if (k.toLowerCase() === "content-type") delete headers[k]; });
    headers["Content-Type"] = "multipart/form-data; boundary=" + boundary;
    return out;
  }

  function extractHeadersMap(h) {
    var map = {};
    if (h && typeof h.forEach === "function") h.forEach(function (v, k) { map[k] = v; });
    return map;
  }

  function parseSetCookies(headers) {
    var out = {};
    var raw = headers["set-cookie"];
    if (!raw) return out;
    toStr(raw).split(/,(?=\s*[^;,=\s]+=)/).forEach(function (chunk) {
      var kv = chunk.split(";")[0];
      var idx = kv.indexOf("=");
      if (idx > 0) out[kv.slice(0, idx).trim()] = kv.slice(idx + 1).trim();
    });
    return out;
  }

  G.fetch = function (url, opts) {
    opts = opts || {};
    var method = toStr(opts.method || "GET").toUpperCase();
    var headers = {};
    var h = opts.headers || {};
    if (h && typeof h.forEach === "function" && !Array.isArray(h)) {
      h.forEach(function (v, k) { headers[k] = toStr(v); });
    } else {
      Object.keys(h).forEach(function (k) { headers[k] = toStr(h[k]); });
    }
    var init = { method: method, headers: headers };
    var body = opts.body;
    if (body !== undefined && body !== null && method !== "GET" && method !== "HEAD") {
      if (typeof body === "string") init.body = body;
      else if (body instanceof FormData) init.body = buildMultipart(body, headers);
      else if (G.URLSearchParams && body instanceof G.URLSearchParams) {
        if (!Object.keys(headers).some(function (k) { return k.toLowerCase() === "content-type"; })) {
          headers["Content-Type"] = "application/x-www-form-urlencoded";
        }
        init.body = body.toString();
      } else if (body instanceof Uint8Array || body instanceof ArrayBuffer) {
        init.body = bytesToLatin1(asBytes(body));
      } else {
        if (!Object.keys(headers).some(function (k) { return k.toLowerCase() === "content-type"; })) {
          headers["Content-Type"] = "application/json";
        }
        init.body = JSON.stringify(body);
      }
    }
    return rawFetch(toStr(url), init).then(function (resp) {
      return resp.text().then(function (text) {
        var hdrs = extractHeadersMap(resp.headers);
        var rawHdrs = {};
        Object.keys(hdrs).forEach(function (k) { rawHdrs[k] = [hdrs[k]]; });
        return {
          ok: resp.ok,
          status: resp.status,
          statusText: resp.statusText,
          method: method,
          url: resp.url,
          redirected: !!resp.redirected,
          headers: hdrs,
          rawHeaders: rawHdrs,
          cookies: parseSetCookies(hdrs),
          contentType: hdrs["content-type"] || "",
          contentLength: Number(hdrs["content-length"] || text.length),
          text: function () { return text; },
          json: function () { return JSON.parse(text); },
          bytes: function () { return latin1ToBytes(text); },
        };
      });
    });
  };

  // ---- LoadDoc over standard JS cheerio ------------------------------------
  function makeLength(n) {
    var fn = function () { return n; };
    fn.valueOf = function () { return n; };
    fn.toString = function () { return String(n); };
    fn.toJSON = function () { return n; };
    return fn;
  }

  function Selection(sel) {
    this._s = sel;
    this.length = makeLength(sel.length);
  }

  function wrapSel(sel) { return new Selection(sel); }

  function iterateSel(d, fn) {
    for (var i = 0; i < d._s.length; i++) {
      var one = wrapSel(d._s.eq(i));
      if (fn.call(one, i, one) === false) break;
    }
  }

  function filterEls(d, pred, keep) {
    var matched = [];
    for (var i = 0; i < d._s.length; i++) {
      var one = wrapSel(d._s.eq(i));
      if (Boolean(pred.call(one, i, one)) === keep) {
        var el = d._s.get ? d._s.get(i) : null;
        if (el) matched.push(el);
      }
    }
    return matched;
  }

  function buildSubset(d, els) {
    var s = d._s.slice(0, 0);
    for (var i = 0; i < els.length; i++) s = s.add(els[i]);
    return wrapSel(s);
  }

  function walkUntil(d, dir, stopSel, filterSel) {
    var out = [];
    for (var i = 0; i < d._s.length; i++) {
      var cur = d._s.eq(i)[dir]();
      var guard = 0;
      while (cur.length && guard++ < 500) {
        if (stopSel && cur.is(stopSel)) break;
        if (!filterSel || cur.is(filterSel)) {
          var el = cur.get ? cur.get(0) : null;
          if (el) out.push(el);
        }
        cur = cur[dir]();
      }
    }
    return buildSubset(d, out);
  }

  var navMethods = ["children", "closest", "find", "next", "nextAll", "parent", "parents", "prev", "prevAll", "siblings", "has"];
  Selection.prototype = {
    attr: function (k) { return this._s.attr(k); },
    attrs: function () {
      var el = this._s.get ? this._s.get(0) : null;
      return (el && el.attribs) ? Object.assign({}, el.attribs) : {};
    },
    data: function (k) { return k === undefined ? undefined : this._s.attr("data-" + k); },
    text: function () { return this._s.text(); },
    html: function () { return this._s.html(); },
    outerHtml: function () { return this._s.toString(); },
    contents: function () { return wrapSel(this._s.contents()); },
    contentsFiltered: function (css) { return wrapSel(this._s.contents().filter(css)); },
    end: function () { return this; },
    eq: function (i) { return wrapSel(this._s.eq(i)); },
    first: function () { return wrapSel(this._s.first()); },
    last: function () { return wrapSel(this._s.last()); },
    slice: function (a, b) { return wrapSel(this._s.slice(a, b)); },
    each: function (fn) { iterateSel(this, fn); return this; },
    map: function (fn) {
      var out = [];
      iterateSel(this, function (i, e) {
        var r = fn.call(e, i, e);
        if (r !== null && r !== undefined) out.push(r);
      });
      out.get = function (i) { return i === undefined ? out.slice() : out[i < 0 ? out.length + i : i]; };
      out.toArray = function () { return out.slice(); };
      return out;
    },
    filter: function (f) { return typeof f === "function" ? buildSubset(this, filterEls(this, f, true)) : wrapSel(this._s.filter(f)); },
    not: function (f) { return typeof f === "function" ? buildSubset(this, filterEls(this, f, false)) : wrapSel(this._s.not(f)); },
    is: function (f) { return typeof f === "function" ? filterEls(this, f, true).length > 0 : this._s.is(f); },
    hasClass: function (c) { return this._s.hasClass(c); },
    nextUntil: function (stop, filter) { return walkUntil(this, "next", stop, filter); },
    prevUntil: function (stop, filter) { return walkUntil(this, "prev", stop, filter); },
    parentsUntil: function (stop, filter) { return walkUntil(this, "parent", stop, filter); },
    toArray: function () { var a = []; iterateSel(this, function (_, e) { a.push(e); }); return a; },
    get: function (i) { var a = this.toArray(); return i === undefined ? a : a[i < 0 ? a.length + i : i]; },
    val: function () { return this._s.attr("value"); },
    toString: function () { return this._s.toString(); },
  };
  navMethods.forEach(function (name) {
    Selection.prototype[name] = function (css) { return wrapSel(this._s[name](css)); };
  });
  Selection.prototype[Symbol.iterator] = function () { return this.toArray()[Symbol.iterator](); };

  G.LoadDoc = function (html) {
    var $ = G.cheerio.load(toStr(html));
    var fn = function (sel) {
      if (sel instanceof Selection) return sel;
      return wrapSel($(sel));
    };
    fn.root = function () { return wrapSel($.root()); };
    fn.html = function () { return $.html(); };
    fn.text = function () { return $.text(); };
    return fn;
  };

  // ---- CryptoJS bridge (uses Android javax.crypto / MessageDigest) ----------
  function makeEncoder(parse, stringify) {
    return {
      parse: parse,
      stringify: function (v) { return stringify(asBytes(v)); },
    };
  }
  var enc = {
    Utf8: makeEncoder(utf8ToBytes, bytesToUtf8),
    Base64: makeEncoder(base64ToBytes, bytesToBase64),
    Hex: makeEncoder(hexToBytes, bytesToHex),
    Latin1: makeEncoder(latin1ToBytes, bytesToLatin1),
  };

  function makeWordBox(bytes, defaultEnc) {
    return {
      __raw: asBytes(bytes),
      sigBytes: asBytes(bytes).length,
      toString: function (e) {
        if (typeof e === "object" && e && typeof e.stringify === "function") return e.stringify(this.__raw);
        return (e || defaultEnc).stringify(this.__raw);
      },
    };
  }

  function runHash(algo, input) {
    var hex = hostCall("crypto_hash", [algo, bytesToHex(asBytes(input))]);
    return makeWordBox(hexToBytes(hex), enc.Hex);
  }

  function runAes(encrypt, input, key, cfg) {
    cfg = cfg || {};
    var keyBytes = typeof key === "string" ? utf8ToBytes(key) : asBytes(key);
    var modeName = (cfg.mode && cfg.mode.name) ? String(cfg.mode.name).toUpperCase() : "CBC";
    var padName = (cfg.padding && cfg.padding.name) ? String(cfg.padding.name) : "Pkcs7";
    var hasIv = cfg.iv !== undefined && cfg.iv !== null;
    var ivBytes = hasIv ? asBytes(cfg.iv) : new Uint8Array(0);
    if (modeName !== "ECB" && !hasIv) {
      if (encrypt) {
        ivBytes = new Uint8Array(16);
        for (var i = 0; i < 16; i++) ivBytes[i] = (Math.random() * 256) | 0;
        var ctHex = hostCall("crypto_cipher", ["enc", "AES", modeName, padName, bytesToHex(keyBytes), bytesToHex(ivBytes), bytesToHex(asBytes(input))]);
        return makeWordBox(joinBytes(ivBytes, hexToBytes(ctHex)), enc.Base64);
      } else {
        var raw = typeof input === "string" ? base64ToBytes(input) : asBytes(input);
        ivBytes = raw.slice(0, 16);
        var ptHex = hostCall("crypto_cipher", ["dec", "AES", modeName, padName, bytesToHex(keyBytes), bytesToHex(ivBytes), bytesToHex(raw.slice(16))]);
        return makeWordBox(hexToBytes(ptHex), enc.Utf8);
      }
    }
    var dataBytes = encrypt
      ? asBytes(input)
      : (typeof input === "string" ? base64ToBytes(input) : asBytes(input));
    var outHex = hostCall("crypto_cipher", [encrypt ? "enc" : "dec", "AES", modeName, padName, bytesToHex(keyBytes), bytesToHex(ivBytes), bytesToHex(dataBytes)]);
    return makeWordBox(hexToBytes(outHex), encrypt ? enc.Base64 : enc.Utf8);
  }

  G.CryptoJS = G.CryptoJS || {
    enc: enc,
    mode: { CBC: { name: "CBC" }, ECB: { name: "ECB" } },
    pad: { Pkcs7: { name: "Pkcs7" }, NoPadding: { name: "NoPadding" } },
    MD5: function (v) { return runHash("MD5", v); },
    SHA1: function (v) { return runHash("SHA1", v); },
    SHA256: function (v) { return runHash("SHA256", v); },
    SHA512: function (v) { return runHash("SHA512", v); },
    AES: {
      encrypt: function (msg, key, cfg) {
        var box = runAes(true, msg, key, cfg);
        box.ciphertext = box;
        return box;
      },
      decrypt: function (ct, key, cfg) {
        var input = (ct && ct.ciphertext) ? ct.ciphertext : ct;
        return runAes(false, input, key, cfg);
      },
    },
  };

  // ---- Release-name parser ($habari) & matching ($scannerUtils) -------------
  function extractNumber(re, text) {
    var m = re.exec(text);
    return m ? (m[1] || m[0]) : "";
  }
  G.$habari = {
    parse: function (name) {
      var s = toStr(name);
      var res = extractNumber(/(\b\d{3,4}p\b|\b4K\b|\bUHD\b)/i, s);
      var ep = extractNumber(/(?:E|EP|Episode[\s._-]*|-\s+)(\d{1,4})(?:\b|v\d)/i, s);
      var season = extractNumber(/(?:S|Season[\s._-]*)(\d{1,2})\b/i, s);
      var grp = extractNumber(/^\s*\[([^\]]+)\]/, s);
      var title = s.replace(/^\s*\[[^\]]+\]\s*/, "").replace(/[\[(].*?[\])]/g, " ")
        .replace(/\bS\d{1,2}E\d{1,4}\b.*$/i, "").replace(/\s+-\s+\d{1,4}.*$/, "")
        .replace(/[._]/g, " ").replace(/\s+/g, " ").trim();
      return {
        title: title,
        episode_number: ep ? [ep] : [],
        season_number: season ? [season] : [],
        video_resolution: res || "",
        release_group: grp || "",
        file_extension: extractNumber(/\.([a-z0-9]{2,4})$/i, s),
      };
    },
  };

  function normTokens(t) {
    return toStr(t).toLowerCase().replace(/[^a-z0-9\s]/g, " ").split(/\s+/).filter(Boolean);
  }
  G.$scannerUtils = {
    buildSeasonQuery: function (t, s) { return normTokens(t).join(" ") + (s > 1 ? " season " + s : ""); },
    buildPartQuery: function (t, p) { return normTokens(t).join(" ") + (p > 1 ? " part " + p : ""); },
    buildSmartSearchTitles: function (titles) {
      var seen = {}, out = [], season = -1, part = -1;
      (titles || []).forEach(function (t) {
        var ms = /\b(?:season|s)\s*(\d{1,2})\b/i.exec(toStr(t));
        if (season < 0 && ms) season = Number(ms[1]);
        var mp = /\b(?:part|cour)\s*(\d{1,2})\b/i.exec(toStr(t));
        if (part < 0 && mp) part = Number(mp[1]);
        var q = normTokens(t).join(" ");
        if (q && !seen[q]) { seen[q] = 1; out.push(q); }
      });
      return { titles: out, season: season, part: part };
    },
  };

  // ---- .torrent bencode info-hash -> magnet ($torrentUtils) ----------------
  function findInfoRange(b) {
    var i = 0;
    function skip() {
      var ch = b[i];
      if (ch === 0x69) { while (b[i] !== 0x65) i++; i++; return; }
      if (ch === 0x6c || ch === 0x64) {
        i++;
        while (b[i] !== 0x65) { if (ch === 0x64) skip(); skip(); }
        i++;
        return;
      }
      var len = 0;
      while (b[i] !== 0x3a) { len = len * 10 + (b[i] - 48); i++; }
      i += 1 + len;
    }
    if (b[0] !== 0x64) throw new Error("Not a valid torrent file");
    i = 1;
    while (i < b.length && b[i] !== 0x65) {
      var start = i, len = 0;
      while (b[i] !== 0x3a) { len = len * 10 + (b[i] - 48); i++; }
      var key = bytesToLatin1(b.slice(i + 1, i + 1 + len));
      i += 1 + len;
      var valStart = i;
      skip();
      if (key === "info") return [valStart, i];
      if (i <= start) break;
    }
    throw new Error("Torrent info dictionary not found");
  }

  G.$torrentUtils = {
    getMagnetLinkFromTorrentData: function (data) {
      var bytes = typeof data === "string"
        ? (/^d\d+:/.test(data) ? latin1ToBytes(data) : base64ToBytes(data))
        : asBytes(data);
      var range = findInfoRange(bytes);
      var sha1 = hostCall("crypto_hash", ["SHA1", bytesToHex(bytes.slice(range[0], range[1]))]);
      return "magnet:?xt=urn:btih:" + sha1;
    },
  };

  // ---- Method invocation entrypoint ----------------------------------------
  G.__invokeSea = function (fnName, argsJson) {
    var settled = false;
    function ok(v) { if (settled) return; settled = true; __result(JSON.stringify(v === undefined ? null : v)); }
    function fail(e) { if (settled) return; settled = true; __error(G.__errText(e)); }
    Promise.resolve().then(function () {
      if (fnName === "__strip") {
        if (typeof G.__seaStripTypes !== "function") throw new Error("TypeScript stripper not loaded");
        return G.__seaStripTypes(toStr(JSON.parse(argsJson || "[]")[0]));
      }
      var P = (typeof Provider === "function") ? Provider : G.Provider;
      if (typeof P !== "function") throw new Error("Extension does not define a Provider class");
      var inst = new P();
      if (typeof inst[fnName] !== "function") throw new Error(fnName + " is not defined by this extension");
      var args = JSON.parse(argsJson || "[]");
      return inst[fnName].apply(inst, Array.isArray(args) ? args : [args]);
    }).then(ok, fail);
  };
})(globalThis);
