# Secondary Email Configuration Guide

This guide explains how to set up and use the secondary email feature in the Hide My Email extension.

## Overview

The secondary email feature allows users to:
- Add a verified secondary email address to their account
- Choose between primary email, secondary email, or masked email during login
- Manage their secondary email from the Account Console

## Architecture

### Components

1. **SecondaryEmailRequiredAction** - Required Action for adding and verifying secondary emails
2. **Modified HideMyEmailAuthenticator** - Authentication flow now offers 3 choices
3. **Account Console Extension** - UI to manage secondary email

### Data Storage

Secondary emails are stored as user attributes:
- `secondaryEmail` - The secondary email address
- `secondaryEmailVerified` - Boolean flag ("true"/"false")

Temporary verification data (cleared after verification):
- `secondaryEmailVerificationCode` - 6-digit verification code
- `secondaryEmailVerificationCodeTimestamp` - When the code was generated
- `pendingSecondaryEmail` - Email being verified

## Installation

### 1. Deploy the Extension

The secondary email feature is included in the Hide My Email extension JAR.

```bash
mvn clean package
cp target/keycloak-hide-my-email-1.0.0.jar $KEYCLOAK_HOME/providers/
$KEYCLOAK_HOME/bin/kc.sh build
```

### 2. Configure Email Provider

Make sure Keycloak's email provider is configured in your realm:

```bash
# In Keycloak Admin Console
Realm Settings → Email
- From: noreply@your-domain.com
- SMTP Host: your-smtp-host
- Port: 587
- Authentication: Enabled
```

### 3. Enable Secondary Email Required Action

1. Go to **Authentication** → **Required Actions**
2. Find **Secondary Email Verification**
3. Enable it
4. Optionally set as **Default Action** if you want all users to add a secondary email

## Usage

### For Users

#### Adding a Secondary Email

1. Log into Keycloak Account Console: `https://your-keycloak.com/realms/{realm}/account`
2. Go to **Personal Info** or trigger the Required Action
3. Enter a secondary email address
4. Click **Send Verification Code**
5. Check your secondary email inbox for a verification code
6. Enter the 6-digit code
7. Click **Verify**

The verification code expires after 10 minutes.

#### Choosing an Email During Login

When logging into an application with Hide My Email enabled:

1. Complete username/password authentication
2. You'll see the Hide My Email consent screen with 3 options:

   **Option 1: Hide My Email** (Selected by default)
   - A randomly generated masked email address
   - Example: `abc123xyz456@privaterelay.example.com`
   - Emails forwarded to your primary address

   **Option 2: Use Secondary Email** (If configured)
   - Your verified secondary email address
   - Example: `work@company.com`

   **Option 3: Share My Email**
   - Your primary email address
   - Example: `john.doe@example.com`

3. Select your preferred option
4. Click **Continue**

### For Administrators

#### Manually Adding Secondary Email (Admin Console)

1. Go to **Users** → Select a user
2. Go to **Attributes** tab
3. Add new attributes:
   - Key: `secondaryEmail`, Value: `user@secondary.com`
   - Key: `secondaryEmailVerified`, Value: `true`
4. Save

⚠️ **Warning**: Manually setting `secondaryEmailVerified=true` bypasses email verification. Only do this if you've verified the email through other means.

#### Requiring Secondary Email

To force users to add a secondary email:

1. Go to **Authentication** → **Required Actions**
2. Find **Secondary Email Verification**
3. Enable **Default Action**
4. Save

Now all new logins will prompt users to add a secondary email if they haven't already.

#### Viewing User's Secondary Email

1. Go to **Users** → Select a user
2. Go to **Attributes** tab
3. Look for `secondaryEmail` and `secondaryEmailVerified`

## API Integration

### Account Console Extension

The Account Console can display and manage the secondary email.

#### Get Current User's Secondary Email

```javascript
// In Account Console extension
const secondaryEmail = user.attributes?.secondaryEmail?.[0];
const isVerified = user.attributes?.secondaryEmailVerified?.[0] === 'true';

if (secondaryEmail && isVerified) {
  console.log('User has  verified secondary email:', secondaryEmail);
}
```

#### Trigger Secondary Email Required Action

```bash
# Via REST API
curl -X POST \
  "https://your-keycloak.com/admin/realms/{realm}/users/{userId}/execute-actions-email" \
  -H "Authorization: Bearer {admin-token}" \
  -H "Content-Type: application/json" \
  -d '["secondary-email-verification"]'
```

## Security Considerations

### Verification Process

1. **Time-limited codes**: Verification codes expire after 10 minutes
2. **One-time use**: Codes are deleted after successful verification
3. **Email uniqueness**: Secondary emails must be unique across all users
4. **Cannot duplicate primary**: Secondary email cannot be the same as primary email

### Email Validation

- Format validation using Keycloak's built-in email validator
- Duplicate checking across both primary and secondary emails
- Verification via email ensures the user owns the address

### Privacy

- No email addresses are logged
- Verification codes are stored temporarily and securely
- Failed verification attempts don't reveal whether an email exists

## Troubleshooting

### User Can't Receive Verification Email

**Symptoms:**
- User clicks "Send Verification Code" but doesn't receive email

**Solutions:**
1. Check Keycloak server logs for email sending errors
2. Verify SMTP configuration in Realm Settings → Email
3. Check spam/junk folder
4. Test SMTP settings with a simple email

**Log Example:**
```
ERROR [it.poit.keycloak.hideMyEmail.SecondaryEmailRequiredAction] Failed to send verification email
```

### Verification Code Expired

**Symptoms:**
- User enters code but gets "Verification code expired" error

**Solutions:**
- Request a new verification code
- Codes expire after 10 minutes for security
- User can click "Cancel" and restart the process

### Secondary Email Already in Use

**Symptoms:**
- User gets "This email is already in use" error

**Reasons:**
1. Another user has this email as primary address
2. Another user has this email as secondary address
3. User is trying to use their own primary email as secondary

**Solutions:**
- Choose a different email address
- Contact administrator if you believe the email should be available

### Secondary Email Not Showing During Login

**Symptoms:**
- User added secondary email but it doesn't appear in Hide My Email screen

**Checklist:**
1. Is the email verified? Check `secondaryEmailVerified` attribute
2. Did the user complete the verification process?
3. Clear browser cache and try again

**Verify in Admin Console:**
```
Users → Select User → Attributes tab
- secondaryEmail: user@example.com
- secondaryEmailVerified: true  ← Must be "true"
```

### Cannot Remove Secondary Email

To remove a secondary email:

1. **Via Account Console** (if implemented):
   - Go to Personal Info
   - Click remove next to secondary email

2. **Via Admin Console**:
   - Users → Select User → Attributes
   - Delete `secondaryEmail` and `secondaryEmailVerified` attributes
   - Save

3. **Via REST API**:
```bash
curl -X DELETE \
  "https://your-keycloak.com/admin/realms/{realm}/users/{userId}/attributes/secondaryEmail" \
  -H "Authorization: Bearer {admin-token}"
```

## Email Templates Customization

### Verification Email Template

Located at:
- HTML: `src/main/resources/theme-resources/email/html/secondary-email-verification.ftl`
- Text: `src/main/resources/theme-resources/email/text/secondary-email-verification.ftl`

#### Customizing the Email

Edit the template files to change:
- Email subject (in messages properties)
- Email body content
- Styling (HTML version)

Example custom HTML template:
```html
<html>
<body>
    <h2>Verify Your Secondary Email</h2>
    <p>Your verification code is: <strong>${code}</strong></p>
    <p>This code expires in ${expiryMinutes} minutes.</p>
</body>
</html>
```

### Internationalization

Add translations in `messages_{locale}.properties`:

```properties
# messages_en.properties
secondaryEmailVerificationSubject=Verify Your Secondary Email

# messages_fr.properties
secondaryEmailVerificationSubject=Vérifiez votre adresse email secondaire
```

## Advanced Configuration

### Change Code Expiry Time

In `SecondaryEmailRequiredAction.java`:

```java
private static final long CODE_EXPIRY_MINUTES = 10; // Change to desired minutes
```

Rebuild and redeploy after changes.

### Change Code Length

In `SecondaryEmailRequiredAction.java`:

```java
private static final int CODE_LENGTH = 6; // Change to desired length
```

Update the `generateVerificationCode()` method accordingly.

### Customize Redirect After Verification

Currently, verification completes the Required Action. To redirect elsewhere:

```java
// In processCodeVerification()
context.success();
// Add: redirect logic here
```

## Integration Examples

### Programmatically Add Secondary Email

```java
UserModel user = session.users().getUserById(realm, userId);
user.setSingleAttribute("secondaryEmail", "user@secondary.com");
user.setSingleAttribute("secondaryEmailVerified", "true");
```

### Check if User Has Secondary Email

```java
UserModel user = context.getUser();
String secondaryEmail = user.getFirstAttribute("secondaryEmail");
String verified = user.getFirstAttribute("secondaryEmailVerified");

if (secondaryEmail != null && "true".equals(verified)) {
    // User has verified secondary email
}
```

### Trigger Verification from Custom Flow

```java
context.getAuthenticationSession().addRequiredAction("secondary-email-verification");
```

## Best Practices

1. **Always verify emails**: Never set `secondaryEmailVerified=true` without actual verification
2. **Code expiry**: 10 minutes is a good balance between security and usability
3. **Rate limiting**: Consider adding rate limiting for verification code requests
4. **Audit logging**: Monitor secondary email changes for security
5. **User education**: Explain to users what secondary email is for

## Roadmap

Planned enhancements:
- [ ] Account Console UI for adding/removing secondary email
- [ ] Multiple secondary emails support
- [ ] Email change notification to primary address
- [ ] Resend verification code with rate limiting
- [ ] Admin API endpoints for secondary email management

## Support

For issues specific to secondary email:
- Check Keycloak server logs
- Verify SMTP configuration
- Test with a fresh user account
- Review [ROLES.md](ROLES.md) for API permissions

## License

Apache License 2.0
