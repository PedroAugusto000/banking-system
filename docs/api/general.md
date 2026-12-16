# API Contract - General

## General Rules

- All timestamps follow ISO-8601 in UTC with timezone designator, e.g., `2026-07-07T09:54:57Z`.
- All endpoints are prefixed with `/api`.

## Error Response Payloads

The standard error response contains the following fields:

- **title**: Short and generic summary of the error type.
- **status**: HTTP status code.
- **detail**: Specific description of the error.
- **instance**: Endpoint or resource that generated the error.
- **timestamp**: Date and time when the error occurred.
- **errors[]**: Provides details about validation errors, including the field and an associated message. This field is only present when a validation error occurs.
- **code**: A specific code identifying the business rule violation.

### General Payload for Validation Errors

```json
{
  "title": "Validation error",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "instance": "/user",
  "timestamp": "2026-06-30T14:32:10Z",
  "errors": [
    {
      "field": "name",
      "message": "Name is required."
    },
    {
      "field": "email",
      "message": "Email is not valid."
    }
  ]
}
```

### General Payload for Business Rule Violations

```json
{
  "title": "Insufficient balance",
  "status": 422,
  "detail": "Insufficient balance to complete the transaction.",
  "instance": "/transaction",
  "timestamp": "2026-06-30T14:32:10Z",
  "code": "INSUFFICIENT_BALANCE"
}
```

### HTTP 500: Internal Server Error

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| INTERNAL_ERROR | 500 | An unexpected or unhandled exception occurs (bug, infrastructure failure, unhandled NullPointerException, etc.). | Internal Server Error. | An unexpected error occurred. Please try again later. |
