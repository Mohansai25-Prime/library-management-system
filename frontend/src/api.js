export async function api(path, method = "GET", body) {
  const response = await fetch("/api" + path, {
    method,
    ...(body && {
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    })
  });
  if (!response.ok) {
    const messages = {
      400: "Check your details and try again.",
      401: "Sign in again and check your email and password.",
      403: "A librarian account is required.",
      409: path === "/readers/register" ? "This email is already registered."
        : "The loan or availability has changed. Refresh the list and try again."
    };
    throw new Error(messages[response.status] || "Could not complete the request. Check the API.");
  }
  const text = await response.text();
  return text ? JSON.parse(text) : null;
}
