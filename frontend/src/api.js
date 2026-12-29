export async function api(path, method = "GET", body, accountId) {
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (accountId != null) headers["X-Library-Account"] = String(accountId);
  const response = await fetch("/api" + path, {
    method, headers, body: body ? JSON.stringify(body) : undefined
  });
  if (!response.ok) {
    const messages = {
      400: "Check your details and try again.",
      401: "Sign in again and check your email and password.",
      403: "A librarian account is required.",
      409: path === "/readers/register" ? "This email is already registered."
        : "The loan or availability has changed. Refresh the list and try again."
    };
    const error = new Error(messages[response.status] || "Could not complete the request. Check the API.");
    error.status = response.status;
    throw error;
  }
  const text = await response.text();
  return text ? JSON.parse(text) : null;
}
