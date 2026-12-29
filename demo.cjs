const { chromium } = require("playwright");
const assert = require("node:assert/strict");

async function testDemo() {
  const browser = await chromium.launch(process.env.CHROME_BIN
    ? { executablePath: process.env.CHROME_BIN } : { channel: "chrome" });
  const root = "http://127.0.0.1:8820/library-management-system/";
  const errors = [];
  try {
    const context = await browser.newContext();
    for (const width of [1280, 390]) {
      const page = await context.newPage();
      await page.setViewportSize({ width, height: 850 });
      page.setDefaultTimeout(6500);
      page.on("pageerror", e => errors.push(e.message));
      page.on("request", r => {
        if (!r.url().startsWith(root)) errors.push("Unexpected request " + r.url());
      });
      page.on("response", r => { if (!r.ok() && r.status() !== 304) errors.push(r.status() + " " + r.url()); });
      const button = name => page.getByRole("button", { name, exact: true });
      const book = page.getByRole("article").filter({ hasText: "The Odyssey" });
      const loan = page.getByRole("row").filter({ hasText: "The Odyssey" });
      const fits = async () => assert.ok(await page.evaluate(() =>
        document.documentElement.scrollWidth <= innerWidth));
      await page.goto(root);
      await button("Reader").waitFor();
      assert.equal(await page.getByRole("article").count(), 4);
      assert.equal(await page.locator('input[type="password"], summary').count(), 0);
      await fits();
      await page.screenshot({ path: "demo-reader-" + width + ".png", fullPage: true });
      await page.getByLabel("Search books").fill("Homer");
      await button("Request book").click();
      await loan.locator(".REQUESTED").waitFor();
      assert.ok(await book.getByRole("button").isDisabled());
      await page.reload();
      await loan.locator(".REQUESTED").waitFor();
      await button("Librarian").click();
      await loan.getByRole("button", { name: "Approve" }).click();
      await loan.locator(".APPROVED").waitFor();
      await book.getByText("Available copies · 0").waitFor();
      await fits();
      await page.screenshot({ path: "demo-staff-" + width + ".png", fullPage: true });
      await loan.getByRole("button", { name: "Return" }).click();
      await book.getByText("Available copies · 1").waitFor();
      await page.locator("summary").click();
      await page.getByLabel("Title", { exact: true }).fill("A Study in Scarlet");
      await page.getByLabel("Author", { exact: true }).fill("Arthur Conan Doyle");
      await button("Add book").click();
      await button("Reader").click();
      await page.getByRole("heading", { name: "A Study in Scarlet" }).waitFor();
      await loan.locator(".RETURNED").waitFor();
      assert.equal(await page.getByText("#3", { exact: true }).count(), 0);
      await button("Reset demo").click();
      await page.reload();
      await button("Reader").waitFor();
      assert.equal(await page.getByRole("article").count(), 4);
      assert.equal(await loan.count(), 0);
      // A partial save must recover, and a legacy duplicate must not use a second copy.
      await page.evaluate(() => sessionStorage.setItem("library-desk.demo.v1",
        JSON.stringify({ librarian: false, books: [null], requests: [] })));
      await page.reload();
      await book.waitFor();
      await page.evaluate(() => {
        const key = "library-desk.demo.v1";
        const state = JSON.parse(sessionStorage.getItem(key));
        state.librarian = true;
        state.requests.push({ id: 9, readerId: 2, bookId: 2, status: "REQUESTED" });
        sessionStorage.setItem(key, JSON.stringify(state));
      });
      await page.reload();
      const duplicate = page.getByRole("row").filter({ hasText: "The Time Machine" }).filter({ hasText: "REQUESTED" });
      await duplicate.getByRole("button", { name: "Approve" }).click();
      await page.getByRole("alert").filter({ hasText: "already has a copy" }).waitFor();
      await page.getByRole("article").filter({hasText: "The Time Machine"}).getByText("Available copies · 2").waitFor();
      await page.close();
      console.log("Passed the no-sign-up demo flow at " + width + "px.");
    }
    assert.deepEqual(errors, []);
  } finally {
    await browser.close();
  }
}

testDemo().catch(error => { console.error(error); process.exitCode = 1; });
