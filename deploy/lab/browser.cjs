const { chromium } = require("playwright-core");
const assert = require("node:assert/strict");
const origin = "https://localhost:18443";
(async () => {
  const browser = await chromium.launch({channel:"chrome", headless:true,
    args:["--disable-background-networking"]});
  try {
    const ctx = await browser.newContext({ignoreHTTPSErrors:true, baseURL:origin});
    await ctx.route("**/*", route => new URL(route.request().url()).origin === origin
      ? route.continue() : route.abort());
    const page = await ctx.newPage();
    const errors = [];
    page.on("pageerror", () => errors.push("JS"));
    page.on("response", r => {
      if (r.request().isNavigationRequest()) console.log(new URL(r.url()).pathname, r.status());
    });
    const response = await page.goto("/login");
    assert(response.headers()["content-security-policy"]);
    await page.locator('a[href="/oauth2/authorization/google"]').click();
    await page.waitForURL("**/infracciones");
    const cookie = (await ctx.cookies()).find(c => c.name === "JSESSIONID");
    assert(cookie.secure && cookie.httpOnly && cookie.sameSite === "Lax");
    await page.goto("/dashboard");
    const download = page.waitForEvent("download");
    await page.getByRole("button", {name:/Exportar Excel/}).click();
    assert((await download).suggestedFilename().endsWith(".xlsx"));
    const api = ctx.request;
    const {csrfToken} = await (await api.get("/api/auth/me")).json();
    const logout = "/api/auth/logout";
    assert.equal((await api.post(logout)).status(), 403);
    assert((await api.post(logout, {headers:{"X-CSRF-TOKEN":csrfToken}})).ok());
    assert.equal((await api.get("/api/dashboard")).status(), 401);
    assert.deepEqual(errors, []);
    console.log("OK Chrome, SPA, OIDC, cookie, XLSX, CSRF, logout");
  } finally { await browser.close(); }
})().catch(e => { console.error(e.name, e.stack.match(/browser.cjs:\d+/)?.[0]); process.exitCode = 1; });
