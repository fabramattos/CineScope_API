package br.com.cinescope.api.infra.exception;

public final class ErrorCodes {

    private ErrorCodes() {
    }

    // Fixed messages (no placeholders)
    public static final String MSG_INVALID_PARAMETER = "One or more request parameters are invalid!";
    public static final String MSG_MISSING_REQUIRED_PARAMETER = "Required parameter is missing!";
    public static final String MSG_MALFORMED_REQUEST_BODY = "Malformed JSON request body or invalid field format!";
    public static final String MSG_INTERNAL_SERVER_ERROR = "Unexpected internal server error in CineScope API.";

    // Parameterized templates (require arguments)
    public static final String INVALID_ENUM_VALUE = "Invalid value '%s' for parameter '%s'. Accepted values: %s";
    public static final String INVALID_INTEGER = "Parameter '%s' must be a valid integer!";
    public static final String INVALID_FORMAT = "Parameter '%s' has an invalid format!";
    public static final String INVALID_FIELD_VALUE = "Parameter '%s' has an invalid value!";
    public static final String MISSING_PARAMETER = "Required parameter '%s' was not provided!";
    public static final String EXTERNAL_API_AUTH_ERROR = "%s API authentication failed (HTTP %d). Check TMDB_API_READ_TOKEN environment variable.";
    public static final String EXTERNAL_API_COMMUNICATION_ERROR = "%s request failed on '%s' (HTTP %d).";
    public static final String RESOURCE_NOT_FOUND = "Resource '%s' was not found.";
    public static final String METHOD_NOT_ALLOWED = "HTTP method '%s' is not supported for this endpoint.";

    // Reusable template arguments
    public static final String ARG_TMDB = "TMDB";
    public static final String ARG_REQUEST = "request";
}
