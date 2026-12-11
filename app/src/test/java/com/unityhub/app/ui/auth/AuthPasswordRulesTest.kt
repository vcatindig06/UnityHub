package com.unityhub.app.ui.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthPasswordRulesTest {
    @Test
    fun acceptsPasswordsAtTheMinimumLength() {
        assertTrue(isValidUnityHubPassword("UnityHubPass1"))
    }

    @Test
    fun rejectsPasswordsShorterThanTwelveCharacters() {
        assertFalse(isValidUnityHubPassword("ShortPass1"))
    }

    @Test
    fun rejectsPasswordsOverSeventyTwoUtf8Bytes() {
        assertFalse(isValidUnityHubPassword("あ".repeat(25)))
    }

    @Test
    fun acceptsMultibytePasswordsWithinTheByteLimit() {
        assertTrue(isValidUnityHubPassword("あ".repeat(12)))
    }

    @Test
    fun rejectsEmptyPasswords() {
        assertFalse(isValidUnityHubPassword(""))
    }

    @Test
    fun leavesValidFieldsNeutralUntilThereIsAValidationError() {
        val errors = authInputErrors(
            emailIsValid = true,
            passwordIsValid = true,
            emailValidationAttempted = false,
            passwordValidationAttempted = false,
            emailCredentialsRejected = false,
            passwordCredentialsRejected = false
        )

        assertFalse(errors.email)
        assertFalse(errors.password)
    }

    @Test
    fun marksOnlyTheInvalidEmailFieldRed() {
        val errors = authInputErrors(
            emailIsValid = false,
            passwordIsValid = true,
            emailValidationAttempted = true,
            passwordValidationAttempted = true,
            emailCredentialsRejected = false,
            passwordCredentialsRejected = false
        )

        assertTrue(errors.email)
        assertFalse(errors.password)
    }

    @Test
    fun keepsBackendCredentialErrorsOnEachFieldUntilThatFieldChanges() {
        val afterEmailChanged = authInputErrors(
            emailIsValid = true,
            passwordIsValid = true,
            emailValidationAttempted = true,
            passwordValidationAttempted = true,
            emailCredentialsRejected = false,
            passwordCredentialsRejected = true
        )

        assertFalse(afterEmailChanged.email)
        assertTrue(afterEmailChanged.password)
    }

    @Test
    fun givesClearFeedbackForInvalidEmailOrPassword() {
        val message = authFailureMessage("Invalid login credentials", creatingAccount = false)
        assertTrue(message.contains("email or password is incorrect", ignoreCase = true))
        assertTrue(isInvalidCredentialsFailure(IllegalStateException("Invalid login credentials")))
    }

    @Test
    fun explainsWhenEmailConfirmationIsRequired() {
        val message = authFailureMessage("Email not confirmed", creatingAccount = false)
        assertTrue(message.contains("has not been confirmed", ignoreCase = true))
    }

    @Test
    fun handlesRateLimitsWithAUsefulRetryMessage() {
        val message = authFailureMessage("Too many requests", creatingAccount = false)
        assertTrue(message.contains("wait", ignoreCase = true))
    }

    @Test
    fun identifiesSupabaseStorageQuotaRestrictionAsAServiceIssueNotBadCredentials() {
        val failure = IllegalStateException(
            "HTTP 402",
            IllegalStateException("exceed_storage_size_quota")
        )
        val message = authFailureMessage(
            errorMessage = authExceptionText(failure),
            creatingAccount = false
        )

        assertTrue(message.contains("storage limit", ignoreCase = true))
        assertFalse(isInvalidCredentialsFailure(failure))
    }

    @Test
    fun explainsWhenAnOAuthProviderIsNotEnabled() {
        val message = authFailureMessage(
            errorMessage = "provider is not enabled",
            creatingAccount = false,
            providerLabel = "Facebook"
        )

        assertTrue(message.contains("Facebook", ignoreCase = true))
        assertTrue(message.contains("OAuth client credentials", ignoreCase = true))
    }

    @Test
    fun givesSignupSpecificFeedback() {
        val message = authFailureMessage("Unknown registration error", creatingAccount = true)
        assertTrue(message.contains("create your account", ignoreCase = true))
    }
}
