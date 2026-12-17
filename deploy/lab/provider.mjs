// Synthetic issuer for the private Compose network only. No upstream requests.
import { createServer } from "node:http";
import { randomUUID, generateKeyPairSync, sign } from "node:crypto";
import { readFileSync } from "node:fs";

const { publicKey, privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const client = "local-lab";
const secret = readFileSync("/run/secrets/GOOGLE_CLIENT_SECRET", "utf8").trim();
const callback = "https://localhost:18443/login/oauth2/code/google";
const codes = new Map();
const b64 = object => Buffer.from(JSON.stringify(object)).toString("base64url");
const now = () => Math.floor(Date.now()/1000);

createServer(async (req, res) => {
  const { pathname, searchParams: q } = new URL(req.url, "http://oidc");
  res.setHeader("Cache-Control", "no-store");
  res.setHeader("Content-Type", "application/json");
  if (pathname === "/keys") {
    return res.end(JSON.stringify({ keys: [{ ...publicKey.export({format:"jwk"}), alg:"RS256", kid:"lab" }] }));
  }
  if (pathname === "/mock/authorize" && q.get("redirect_uri") === callback &&
      q.get("client_id") === client && q.has("state") && q.has("nonce")) {
    const code = randomUUID();
    codes.set(code, { nonce:q.get("nonce"), until:now()+60 });
    setTimeout(() => codes.delete(code), 61000).unref();
    res.writeHead(302, { Location:callback+"?"+new URLSearchParams({code,state:q.get("state")}) });
    return res.end();
  }
  if (pathname === "/token" && req.method === "POST") {
    let body = "";
    for await (const part of req) body += part;
    const form = new URLSearchParams(body);
    const code = form.get("code"), grant = codes.get(code);
    const basic = "Basic " + Buffer.from(client+":"+secret).toString("base64");
    if (grant && grant.until > now() && form.get("redirect_uri") === callback &&
        (req.headers.authorization === basic || (form.get("client_id") === client && form.get("client_secret") === secret))) {
      codes.delete(code);
      const payload = { iss:"https://accounts.google.com", sub:"local-admin", aud:client, iat:now(),
        exp:now()+300, nonce:grant.nonce, email:"lab@example.invalid", email_verified:true, hd:"example.invalid" };
      const input = b64({alg:"RS256",kid:"lab"})+"."+b64(payload);
      const jwt = input+"."+sign("RSA-SHA256",Buffer.from(input),privateKey).toString("base64url");
      return res.end(JSON.stringify({token_type:"Bearer",access_token:randomUUID(),id_token:jwt,expires_in:300}));
    }
  }
  res.writeHead(400);
  res.end("{}");
}).listen(9000);
