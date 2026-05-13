# Secondary Email Module

This module handles **secondary email verification** for Keycloak users.

## Purpose

Allows users to register and verify an alternative email address that can be used during authentication or in applications.

## Package Structure

```
it.poit.keycloak.secondaryEmail/
├── SecondaryEmailRequiredAction.java        - Required Action for email verification
└── SecondaryEmailRequiredActionFactory.java - SPI Factory
```

## Features

- ✅ **Email Verification** - 6-digit code sent via email
- ✅ **Time-Limited Codes** - Codes expire after 10 minutes
- ✅ **Uniqueness Validation** - Prevents duplicate emails across users
- ✅ **Email Ownership** - Confirms user owns the email address

## Integration with Hide My Email

This module is **independent** from the Hide My Email feature. However, the `HideMyEmailAuthenticator` can read the `secondaryEmail` attribute to offer it as a choice during login.

### Shared Attributes

Both modules use these user attributes:
- `secondaryEmail` - The verified secondary email address
- `secondaryEmailVerified` - Boolean flag ("true" or missing)

The Secondary Email module **writes** these attributes.  
The Hide My Email authenticator **reads** these attributes.

## User Flow

1. Admin or user triggers "Secondary Email Verification" Required Action
2. User enters secondary email address
3. Verification code sent to that email
4. User enters code
5. If valid, `secondaryEmail` and `secondaryEmailVerified` attributes are saved
6. During next login, user can choose between:
   - Primary email
   - Secondary email (if verified)
   - Hide My Email (masked)

## Configuration

### Enable Required Action

```
Authentication → Required Actions
→ "Secondary Email Verification"
→ Enable
```

### Trigger for User

```
Users → Select User → Required User Actions
→ Check "Secondary Email Verification"
```

## Templates

Uses these FreeMarker templates (in `theme-resources/templates/`):
- `secondary-email-add.ftl` - Email input form
- `secondary-email-verify-code.ftl` - Verification code form

Email templates (in `theme-resources/email/`):
- `secondary-email-verification.ftl` - Verification email (HTML + text)

## SPI Registration

Registered in:
```
META-INF/services/org.keycloak.authentication.RequiredActionFactory
```

Points to: `it.poit.keycloak.secondaryEmail.SecondaryEmailRequiredActionFactory`

## Related Documentation

- [SECONDARY_EMAIL.md](../../../../../../../../../SECONDARY_EMAIL.md) - Complete guide
- [USER_PROFILE_SETUP.md](../../../../../../../../../USER_PROFILE_SETUP.md) - User Profile integration
