export function getApiBaseUrl() {
  return import.meta.env.VITE_API_BASE_URL?.replace(/\/+$/, "") || "";
}

export function isApiConfigured() {
  return Boolean(getApiBaseUrl());
}

export class ApiClientError extends Error {
  constructor(message, { status = 0, code = "API_ERROR", fieldErrors = {} } = {}) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

function formatErrorMessage(payload, status, fallback) {
  if (payload?.error) {
    const fieldDetails = payload.error.fieldErrors
      ? Object.entries(payload.error.fieldErrors)
          .map(([field, msg]) => `${field}: ${msg}`)
          .join("; ")
      : "";
    if (fieldDetails) {
      return `${payload.error.message || "Validation failed"} (${fieldDetails})`;
    }
    if (payload.error.message) {
      return payload.error.message;
    }
  }
  if (payload?.message) {
    return payload.message;
  }
  return fallback || `Request failed with status ${status}`;
}

export async function apiRequest(path, options = {}) {
  const apiBaseUrl = getApiBaseUrl();
  if (!apiBaseUrl) {
    throw new ApiClientError(
      "VITE_API_BASE_URL is not configured. Set it in frontend/.env before requesting live plant data.",
      { code: "CONFIG_ERROR" },
    );
  }

  let response;
  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      ...options,
      headers: {
        Accept: "application/json",
        ...(options.body ? { "Content-Type": "application/json" } : {}),
        ...options.headers,
      },
    });
  } catch (networkErr) {
    throw new ApiClientError(
      `Unable to reach PlantGuard backend at ${apiBaseUrl}. Verify Spring Boot is running.`,
      { code: "NETWORK_ERROR" },
    );
  }

  if (response.status === 204) {
    return null;
  }

  const rawText = await response.text();
  let parsed = null;
  if (rawText) {
    try {
      parsed = JSON.parse(rawText);
    } catch {
      if (!response.ok) {
        throw new ApiClientError(rawText || response.statusText, {
          status: response.status,
          code: "HTTP_ERROR",
        });
      }
      throw new ApiClientError("Backend returned an invalid JSON response.", {
        status: response.status,
        code: "INVALID_JSON",
      });
    }
  }

  if (!response.ok || (parsed && parsed.success === false)) {
    throw new ApiClientError(
      formatErrorMessage(parsed, response.status, response.statusText),
      {
        status: response.status,
        code: parsed?.error?.code || "HTTP_ERROR",
        fieldErrors: parsed?.error?.fieldErrors || {},
      },
    );
  }

  if (parsed && typeof parsed === "object" && "data" in parsed && "success" in parsed) {
    return parsed.data;
  }
  return parsed;
}

export const api = {
  get: (path, options) => apiRequest(path, { ...options, method: "GET" }),
  post: (path, body, options) =>
    apiRequest(path, {
      ...options,
      method: "POST",
      ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
    }),
  put: (path, body, options) =>
    apiRequest(path, {
      ...options,
      method: "PUT",
      ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
    }),
  patch: (path, body, options) =>
    apiRequest(path, {
      ...options,
      method: "PATCH",
      ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
    }),
  del: (path, options) => apiRequest(path, { ...options, method: "DELETE" }),
};
