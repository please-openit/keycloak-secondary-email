# Managing Secondary Email Without Account Console

> **⚠️ RECOMMENDED APPROACH:** Use Keycloak's built-in User Profile feature instead. See [USER_PROFILE_SETUP.md](USER_PROFILE_SETUP.md) for the simpler configuration method.
> 
> This document describes programmatic/manual methods if you prefer not to use User Profile.

If you don't have the Account Console deployed, you can still use the secondary email feature through three alternative methods.

## Method 1: Required Action During Login (Recommended)

This is the simplest method - users will be prompted during their login flow.

### Setup

1. **Enable the Required Action** in Keycloak Admin Console:
   ```
   Authentication → Required Actions
   → Find "Secondary Email Verification"  
   → Toggle "Enabled"
   → Save
   ```

2. **Trigger for a specific user**:
   ```
   Users → Select User → Required User Actions tab
   → Check "Secondary Email Verification"
   → Save
   ```

3. **Trigger for all users** (optional):
   ```
   Authentication → Required Actions
   → "Secondary Email Verification"
   → Check "Default Action"
   → Save
   ```

### User Experience

1. User logs in with username/password
2. After authentication, they see the "Add Secondary Email" form
3. User enters their secondary email address
4. User clicks "Send Verification Code"
5. User receives a 6-digit code via email
6. User enters the code
7. Email is verified and saved

**Example Flow:**
```
Login → Password → [Secondary Email Form] → Enter Email 
→ [Verification Code Form] → Enter Code → Verified ✓
```

## Method 2: Admin Console (Manual)

Administrators can add secondary emails directly in the Admin Console.

### For Administrators

1. Go to **Users** → Select a user
2. Go to **Attributes** tab
3. Click **Add attribute**
4. Add these two attributes:

```
Key: secondaryEmail
Value: user@secondary.com

Key: secondaryEmailVerified  
Value: true
```

5. Click **Save**

⚠️ **Warning**: This bypasses email verification. Only use if you've verified the email through other means.

### Testing

To verify it worked:
```bash
# Get user info
curl -X GET \
  "https://your-keycloak.com/admin/realms/test/users/{userId}" \
  -H "Authorization: Bearer {admin-token}"
```

Look for:
```json
{
  "attributes": {
    "secondaryEmail": ["user@secondary.com"],
    "secondaryEmailVerified": ["true"]
  }
}
```

## Method 3: REST API

Use the Keycloak Admin REST API to manage secondary emails programmatically.

### Prerequisites

- Admin access token
- User ID

### Get Admin Token

```bash
ADMIN_TOKEN=$(curl -s -X POST \
  "https://your-keycloak.com/realms/master/protocol/openid-connect/token" \
  -d "client_id=admin-cli" \
  -d "username=admin" \
  -d "password=admin" \
  -d "grant_type=password" | jq -r '.access_token')
```

### Add Secondary Email

```bash
USER_ID="xxxx-xxxx-xxxx-xxxx"

# Add secondary email attribute
curl -X PUT \
  "https://your-keycloak.com/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "secondaryEmail": ["work@company.com"],
      "secondaryEmailVerified": ["true"]
    }
  }'
```

### Get User's Secondary Email

```bash
curl -X GET \
  "https://your-keycloak.com/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.attributes'
```

### Remove Secondary Email

```bash
curl -X PUT \
  "https://your-keycloak.com/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "secondaryEmail": null,
      "secondaryEmailVerified": null
    }
  }'
```

### Trigger Required Action Programmatically

```bash
# Force user to add secondary email on next login
curl -X PUT \
  "https://your-keycloak.com/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "requiredActions": ["secondary-email-verification"]
  }'
```

## Testing the Secondary Email

Once added, test that it works during login:

### 1. Add a secondary email to your test user

Use any of the methods above.

### 2. Configure Hide My Email authenticator

Ensure it's enabled in your authentication flow (see [FLOW_CONFIGURATION.md](FLOW_CONFIGURATION.md)).

### 3. Login to a test application

You should see 3 options:

```
● Hide My Email
  abc123xyz456@privaterelay.example.com

○ Use Secondary Email  
  work@company.com

○ Share My Email
  mathieu.passenaud@please-open.it
```

### 4. Select "Use Secondary Email"

The application will receive your secondary email instead of your primary.

## Verification Process Details

### How Verification Works

1. **User enters email** → System generates 6-digit code
2. **Code sent via email** → Keycloak SMTP sends verification email
3. **User enters code** → System validates:
   - Code matches
   - Not expired (< 10 minutes)
   - Email not already in use
4. **Success** → Attributes saved:
   ```
   secondaryEmail: "user@example.com"
   secondaryEmailVerified: "true"
   ```

### Email Template

The verification email looks like this:

```
Subject: Verify Your Secondary Email

Your verification code is: 123456

This code will expire in 10 minutes.

If you did not request this verification, please ignore this email.
```

Customize the template at:
- HTML: `src/main/resources/theme-resources/email/html/secondary-email-verification.ftl`
- Text: `src/main/resources/theme-resources/email/text/secondary-email-verification.ftl`

## Common Scenarios

### Scenario 1: New user onboarding

**Goal**: All new users must add a secondary email

**Solution**: Set as Default Action
```
Authentication → Required Actions  
→ "Secondary Email Verification"
→ Check "Default Action"
```

### Scenario 2: Optional secondary email

**Goal**: Users can optionally add secondary email

**Solution**: 
- Don't set as Default Action
- Users can ask admin to trigger it manually
- Or provide a self-service button in your app

### Scenario 3: Bulk import users with secondary emails

**Goal**: Import 1000 users with pre-verified secondary emails

**Solution**: Use Admin API in a script

```bash
#!/bin/bash
# bulk-add-secondary-emails.sh

while IFS=',' read -r user_id email; do
  curl -s -X PUT \
    "https://your-keycloak.com/admin/realms/test/users/$user_id" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d "{
      \"attributes\": {
        \"secondaryEmail\": [\"$email\"],
        \"secondaryEmailVerified\": [\"true\"]
      }
    }"
  echo "Added secondary email for user $user_id: $email"
  sleep 0.5
done < users.csv
```

## Troubleshooting

### User doesn't see secondary email option during login

**Check:**
1. Is `secondaryEmailVerified` set to `"true"`?
   ```bash
   # Check user attributes
   curl -X GET "https://your-keycloak.com/admin/realms/test/users/$USER_ID" \
     -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.attributes'
   ```

2. Is Hide My Email authenticator in the flow?
   ```
   Authentication → Flows → Your browser flow
   → Check "Hide My Email Authenticator" is present
   ```

### Verification email not received

**Check:**
1. SMTP configuration in Realm Settings → Email
2. Keycloak server logs for email errors:
   ```bash
   docker logs keycloak | grep -i "email\|smtp"
   ```

3. User's spam folder

### Can't remove secondary email

**Solution**: Set attributes to null via API

```bash
curl -X PUT \
  "https://your-keycloak.com/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "secondaryEmail": [],
      "secondaryEmailVerified": []
    }
  }'
```

## Quick Commands Cheat Sheet

```bash
# Get admin token
ADMIN_TOKEN=$(curl -s -X POST \
  "http://localhost:8080/realms/master/protocol/openid-connect/token" \
  -d "client_id=admin-cli" \
  -d "username=admin" \
  -d "password=admin" \
  -d "grant_type=password" | jq -r '.access_token')

# Find user by email
USER_ID=$(curl -s -X GET \
  "http://localhost:8080/admin/realms/test/users?email=mathieu.passenaud@please-open.it" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id')

# Add secondary email
curl -X PUT \
  "http://localhost:8080/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "secondaryEmail": ["secondary@example.com"],
      "secondaryEmailVerified": ["true"]
    }
  }'

# Trigger required action
curl -X PUT \
  "http://localhost:8080/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"requiredActions": ["secondary-email-verification"]}'

# View user attributes
curl -s -X GET \
  "http://localhost:8080/admin/realms/test/users/$USER_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.attributes'
```

## Next Steps

1. ✅ **Method 1**: Enable Required Action for automatic verification
2. ✅ **Method 2**: Use Admin Console for manual setup
3. ✅ **Method 3**: Automate with REST API

Choose the method that fits your use case best. Most users prefer Method 1 (Required Action) as it provides a secure, user-friendly flow with automatic verification.

For production deployment, see [SECONDARY_EMAIL.md](SECONDARY_EMAIL.md) for complete configuration guide.
