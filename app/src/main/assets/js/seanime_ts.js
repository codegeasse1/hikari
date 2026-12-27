/*
 * Hikari — Clean-room lightweight TypeScript type-stripper for extensions.
 * Handles common Seanime extension TS syntax (`interface`, `type`, `declare`,
 * `import type`, `as T`, modifiers, parameter/return/variable type annotations,
 * generic parameters, and non-null assertions) without altering string or
 * comment contents.
 */
(function (G) {
  "use strict";

  function skipString(src, i) {
    var q = src[i++];
    while (i < src.length) {
      var c = src[i++];
      if (c === "\\") { i++; continue; }
      if (c === q) break;
    }
    return i;
  }

  function skipBlock(src, i) {
    var depth = 0;
    while (i < src.length) {
      var c = src[i];
      if (c === '"' || c === "'" || c === "`") { i = skipString(src, i); continue; }
      if (c === "/" && src[i + 1] === "/") { while (i < src.length && src[i] !== "\n") i++; continue; }
      if (c === "/" && src[i + 1] === "*") { i += 2; while (i < src.length && !(src[i] === "*" && src[i + 1] === "/")) i++; i += 2; continue; }
      if (c === "{") depth++;
      else if (c === "}") {
        depth--;
        i++;
        if (depth <= 0) break;
        continue;
      }
      i++;
    }
    return i;
  }

  function stripTypeDecls(src) {
    var out = "";
    var i = 0;
    var n = src.length;
    while (i < n) {
      var c = src[i];
      if (c === '"' || c === "'" || c === "`") {
        var end = skipString(src, i);
        out += src.slice(i, end);
        i = end;
        continue;
      }
      if (c === "/" && src[i + 1] === "/") {
        var nl = src.indexOf("\n", i);
        var e1 = nl === -1 ? n : nl;
        out += src.slice(i, e1);
        i = e1;
        continue;
      }
      if (c === "/" && src[i + 1] === "*") {
        var close = src.indexOf("*/", i + 2);
        var e2 = close === -1 ? n : close + 2;
        out += src.slice(i, e2);
        i = e2;
        continue;
      }
      var atLineStart = (i === 0 || src[i - 1] === "\n" || /[ \t]/.test(src[i - 1]));
      if (atLineStart) {
        var rest = src.slice(i);
        // Strip `export interface ... { ... }` or `interface ... { ... }`
        var mIface = /^(?:export\s+)?interface\s+[A-Za-z0-9_$]+(?:\s*<[^>]*>)?(?:\s+extends\s+[^{]+)?\s*\{/.exec(rest);
        if (mIface) {
          i = skipBlock(src, i + mIface[0].length - 1);
          continue;
        }
        // Strip `export type Foo = ...;` (block or single-line)
        var mType = /^(?:export\s+)?type\s+[A-Za-z0-9_$]+(?:\s*<[^>]*>)?\s*=/.exec(rest);
        if (mType) {
          var j = i + mType[0].length;
          var brace = 0;
          while (j < n) {
            var tc = src[j];
            if (tc === '"' || tc === "'" || tc === "`") { j = skipString(src, j); continue; }
            if (tc === "{") brace++;
            else if (tc === "}") brace = Math.max(0, brace - 1);
            else if ((tc === ";" || (tc === "\n" && brace === 0 && !/[|&=<>,]\s*$/.test(src.slice(i, j)))) && brace === 0) {
              j++;
              break;
            }
            j++;
          }
          i = j;
          continue;
        }
        // Strip `declare ...;` and `import type ...;`
        var mDecl = /^(?:declare\s+[^\n;]*(?:\{[^}]*\}|;)?|import\s+type\s+[^\n;]*;?)/.exec(rest);
        if (mDecl) {
          i += mDecl[0].length;
          continue;
        }
      }
      out += c;
      i++;
    }
    return out;
  }

  function stripInlineTypes(src) {
    // Preserve strings & comments by tokenizing into code vs literal chunks.
    var parts = [];
    var i = 0, n = src.length, start = 0;
    while (i < n) {
      var c = src[i];
      if (c === '"' || c === "'" || c === "`") {
        if (i > start) parts.push({ code: true, s: src.slice(start, i) });
        var end = skipString(src, i);
        parts.push({ code: false, s: src.slice(i, end) });
        i = start = end;
      } else if (c === "/" && src[i + 1] === "/") {
        if (i > start) parts.push({ code: true, s: src.slice(start, i) });
        var nl = src.indexOf("\n", i);
        var e1 = nl === -1 ? n : nl;
        parts.push({ code: false, s: src.slice(i, e1) });
        i = start = e1;
      } else if (c === "/" && src[i + 1] === "*") {
        if (i > start) parts.push({ code: true, s: src.slice(start, i) });
        var close = src.indexOf("*/", i + 2);
        var e2 = close === -1 ? n : close + 2;
        parts.push({ code: false, s: src.slice(i, e2) });
        i = start = e2;
      } else {
        i++;
      }
    }
    if (start < n) parts.push({ code: true, s: src.slice(start) });

    var typeExpr = "(?:\\{[^\\n{}]*\\}|[A-Za-z0-9_$.\\[\\]<>|&\\s,]+)";
    return parts.map(function (p) {
      if (!p.code) return p.s;
      var s = p.s;
      // Access / TS-only class modifiers
      s = s.replace(/\b(?:private|public|protected|readonly|override)\s+(?=[A-Za-z_$#])/g, "");
      // Generic arguments on declarations & calls: `<Foo, Bar>(`, `new Map<string, number>(`
      s = s.replace(/([A-Za-z0-9_$])<[A-Za-z0-9_$,.\s\[\]|&]+>(\s*\()/g, "$1$2");
      // Parameter type annotations inside (...) : `name?: string` -> `name`
      s = s.replace(/(\(|,\s*)([A-Za-z_$][A-Za-z0-9_$]*)\??\s*:\s*(?:Promise<[^>()]*>|Record<[^>()]*>|Array<[^>()]*>|Map<[^>()]*>|Set<[^>()]*>|\([^)]*\)\s*=>\s*[A-Za-z0-9_$.\[\]<>]+|[A-Za-z0-9_$.\[\]<>|&]+)(?=\s*[,)=])/g, "$1$2");
      // Return type annotations before `{` or `=>`
      s = s.replace(/\)\s*:\s*(?:Promise<[^>{]*>|Record<[^>{]*>|Array<[^>{]*>|\{[^}]*\}|[A-Za-z0-9_$.\[\]<>|&\s]+)(?=\s*(?:\{|=>))/g, ")");
      // Variable type annotations: `const x: Foo =` / `let y: string[] =`
      s = s.replace(/\b(const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*:\s*(?:[A-Za-z0-9_$.\[\]<>|&]+)\s*(?==|;|\n)/g, "$1 $2 ");
      // `as Type` assertions (e.g. `foo as string`, `bar as any`)
      s = s.replace(/\s+as\s+(?:const|any|unknown|never|string|number|boolean|object|[A-Z][A-Za-z0-9_$.<>[\]|&]*)\b/g, "");
      // Strip non-null assertion `!` immediately before `.`, `[`, `(`, `,`, `;`, `)`
      s = s.replace(/([A-Za-z0-9_$)\]])!(?=[.\[(,;\s)])/g, "$1");
      // Keep unused variable note silent
      void typeExpr;
      return s;
    }).join("");
  }

  G.__seaStripTypes = function (code) {
    return stripInlineTypes(stripTypeDecls(String(code || "")));
  };
})(globalThis);
