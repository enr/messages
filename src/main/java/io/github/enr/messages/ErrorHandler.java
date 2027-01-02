package io.github.enr.messages;

@FunctionalInterface
public interface ErrorHandler {
  /**
   * Handles errors that occur during message retrieval or formatting.
   *
   * @param key The required key.
   * @param throwable The exception or error that occurred.
   * @return A fallback string to use in case of an error.
   */
  String handleError(String key, Throwable throwable);

  /**
   * Factory method for creating a default implementation of ErrorHandler. The details of the error
   * are logged, not returned, because the result is usually shown to the end user.
   *
   * @return A default ErrorHandler that returns a placeholder for the key.
   */
  static ErrorHandler defaultHandler() {
    return (key, throwable) -> String.format("{%s}", key);
  }
}
