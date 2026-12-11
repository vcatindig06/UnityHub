package com.unityhub.app.ui.auth

internal data class AuthInputErrors(
    val email: Boolean,
    val password: Boolean
)

internal fun authInputErrors(
    emailIsValid: Boolean,
    passwordIsValid: Boolean,
    emailValidationAttempted: Boolean,
    passwordValidationAttempted: Boolean,
    emailCredentialsRejected: Boolean,
    passwordCredentialsRejected: Boolean
): AuthInputErrors = AuthInputErrors(
    email = emailCredentialsRejected || (emailValidationAttempted && !emailIsValid),
    password = passwordCredentialsRejected || (passwordValidationAttempted && !passwordIsValid)
)

internal fun isValidUnityHubPassword(password: String): Boolean =
    password.length >= 12 && password.encodeToByteArray().size <= 72

internal fun authExceptionText(exception: Throwable): String =
    generateSequence(exception) { it.cause }
        .take(8)
        .mapNotNull { it.message?.takeIf(String::isNotBlank) }
        .joinToString(" | ")
        .ifBlank { exception.javaClass.simpleName }

internal fun isInvalidCredentialsFailure(exception: Throwable): Boolean {
    val error = authExceptionText(exception).lowercase()
    return error.contains("invalid login credentials") ||
        error.contains("invalid_credentials") ||
        error.contains("invalid email or password") ||
        error.contains("invalid password")
}

internal fun authFailureMessage(
    errorMessage: String,
    creatingAccount: Boolean,
    providerLabel: String? = null
): String {
    val error = errorMessage.lowercase()

    return when {
        error.contains("exceed_storage_size_quota") ||
            error.contains("storage_size_quota") ||
            error.contains("service is restricted") ||
            error.contains("service for this project is restricted") ||
            error.contains("payment required") ||
            error.contains("http 402") ||
            error.contains("status code 402") ||
            Regex("""\\b402\\b""").containsMatchIn(error) ->
            "UnityHub authentication is temporarily unavailable because the connected Supabase project has reached a storage limit. Please contact the project administrator to restore the service. Your email and password have not been changed."

        error.contains("provider is not enabled") ||
            error.contains("provider_not_enabled") ||
            error.contains("unsupported provider") ->
            if (providerLabel.isNullOrBlank()) {
                "This sign-in provider is not enabled in the UnityHub Supabase project. Ask a project administrator to configure it under Auth → Providers."
            } else {
                "$providerLabel sign-in is not enabled in the UnityHub Supabase project yet. A project administrator must add its OAuth client credentials under Auth → Providers."
            }

        error.contains("email_not_confirmed") ||
            error.contains("email not confirmed") ||
            error.contains("email is not confirmed") ->
            "Your email address has not been confirmed yet. Open the confirmation email we sent, then try signing in again."

        isInvalidCredentialsError(error) ->
            "The email or password is incorrect. Check both details and try again. New accounts must confirm their email before signing in."

        error.contains("too many requests") ||
            error.contains("rate limit") ||
            error.contains("over_email_send_rate_limit") ->
            "Too many attempts were made. Please wait a little while before trying again."

        error.contains("network") ||
            error.contains("timeout") ||
            error.contains("unable to resolve host") ||
            error.contains("failed to connect") ->
            "UnityHub could not reach the server. Check your internet connection and try again."

        creatingAccount ->
            "We couldn't create your account with those details. Check your email and password, or sign in if you already have an account."

        else ->
            "We couldn't sign you in. Check your email and password, confirm your email if this is a new account, and try again."
    }
}

private fun isInvalidCredentialsError(error: String): Boolean =
    error.contains("invalid login credentials") ||
        error.contains("invalid_credentials") ||
        error.contains("invalid email or password") ||
        error.contains("invalid password")
