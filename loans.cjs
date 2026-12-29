const { chromium } = require("playwright");
const assert = require("node:assert/strict");

async function checkLoans() {
  const browser = await chromium.launch(process.env.CHROME_BIN
    ? { executablePath: process.env.CHROME_BIN } : { channel: "chrome" });
  const staff = await browser.newPage({ viewport: { width: 1280, height: 800 } });
  const readerContext = await browser.newContext({ viewport: { width: 390, height: 844 } });
  const reader = await readerContext.newPage();
  const errors = [];
  const button = (page, name) => page.getByRole("button", { name, exact: true });
  const refresh = async page => {
    const done = page.waitForResponse(r => r.url().endsWith("/borrow/all"));
    await button(page, "Refresh").click();
    await done;
  };
  const register = async (page, name) => {
    page.on("pageerror", error => errors.push(error.message));
    page.setDefaultTimeout(12000);
    await page.goto("http://127.0.0.1:5173");
    await button(page, "Create an account").click();
    await page.getByLabel("Name", { exact: true }).fill(name);
    await page.getByLabel("Email").fill(name.toLowerCase() + "@example.test");
    await page.getByLabel("Password").fill("sample-only");
    await button(page, "Register").click();
    await page.getByRole("heading", { name: "Catalogue" }).waitFor();
  };
  try {
    await register(staff, "Alex");
    await staff.locator("summary").click();
    const books = [
      ["The Odyssey", "Homer", "Classics", 1],
      ["The Time Machine", "H. G. Wells", "Science fiction", 3],
      ["Pride and Prejudice", "Jane Austen", "Fiction", 2],
      ["The Secret Garden", "Frances H. Burnett", "Adventure", 4]
    ];
    for (const [title, author, category, copies] of books) {
      await staff.getByLabel("Title", {exact:true}).fill(title);
      await staff.getByLabel("Author", {exact:true}).fill(author);
      await staff.getByLabel("Category", {exact:true}).fill(category);
      await staff.getByLabel("Copies", {exact:true}).fill(String(copies));
      await button(staff, "Add book").click();
      await staff.getByRole("heading", {name:title}).waitFor();
    }
    await staff.locator("summary").click();
    await register(reader, "Robin");
    assert.equal(await reader.locator("summary").count(), 0);
    await reader.getByLabel("Search books").fill("Odyssey");
    await button(reader, "Request book").click();
    await reader.getByRole("cell", {name:"REQUESTED", exact:true}).waitFor();
    await refresh(staff);
    await button(staff, "Approve").click();
    await staff.getByText("Available copies · 0").waitFor();
    await staff.getByRole("cell", {name:"APPROVED", exact:true}).waitFor();
    await staff.screenshot({path:"library.png", fullPage:true});
    await refresh(reader);
    await reader.getByRole("cell", {name:"APPROVED", exact:true}).waitFor();
    await reader.screenshot({path:"mobile-library.png"});
    assert.ok(await reader.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
    await button(staff, "Return").click();
    await staff.getByRole("cell", {name:"RETURNED", exact:true}).waitFor();
    await refresh(reader);
    await reader.getByText("Available copies · 1").waitFor();
    await button(reader,"Sign out").click();
    await reader.getByLabel("Email").fill("robin@example.test");
    await reader.getByLabel("Password").fill("sample-only");
    await button(reader,"Sign in").click();
    await reader.getByRole("heading", {name:"Catalogue"}).waitFor();
    await reader.reload();
    await reader.getByRole("cell", {name:"RETURNED", exact:true}).waitFor();
    // Two tabs share a session. An old dashboard must not write as a different account.
    const secondTab = await readerContext.newPage();
    await secondTab.goto("http://127.0.0.1:5173");
    await button(secondTab, "Sign out").click();
    await register(secondTab, "Casey");
    await reader.getByLabel("Search books").fill("Odyssey");
    await button(reader, "Request book").click();
    await button(reader, "Sign in").waitFor();
    await refresh(secondTab);
    await secondTab.getByText("No requests yet.").waitFor();
    await secondTab.close();
    assert.deepEqual(errors, []);
    console.log("Passed librarian and reader flows, inventory, sign-in and mobile layout.");
  } catch (error) {
    await staff.screenshot({path:"staff-error.png"});
    await reader.screenshot({path:"reader-error.png"});
    console.error(errors);
    throw error;
  } finally {
    await browser.close();
  }
}

checkLoans().catch(error => { console.error(error); process.exitCode = 1; });
