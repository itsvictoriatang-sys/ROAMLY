import axios from "axios";

export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    if (!error.response) {
      return "Unable to connect to the server. Please try again.";
    }

    const data = error.response.data;

    if (typeof data === "string" && data.trim()) {
      return data;
    }

    if (data && typeof data === "object") {
      if (typeof data.message === "string") {
        return data.message;
      }

      if (typeof data.error === "string") {
        return data.error;
      }

      const messages = Object.values(data).filter(
        (value): value is string => typeof value === "string",
      );

      if (messages.length > 0) {
        return messages.join(", ");
      }
    }

    switch (error.response.status) {
      case 400:
        return "Invalid request. Please check your input.";

      case 401:
        return "Authentication failed. Please sign in again.";

      case 403:
        return "You do not have permission to perform this action.";

      case 404:
        return "The requested resource was not found.";

      case 409:
        return "A conflict occurred. Please refresh and try again.";

      case 500:
        return "An unexpected server error occurred.";

      default:
        return "Something went wrong. Please try again.";
    }
  }

  if (error instanceof Error) {
    return error.message;
  }

  return "An unexpected error occurred.";
}
