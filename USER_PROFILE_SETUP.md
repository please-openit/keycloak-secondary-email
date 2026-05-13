# Using Keycloak User Profile for Secondary Email

Since Keycloak 26, you can use the built-in User Profile feature to manage the secondary email directly in the standard Account Console. This is much simpler than a custom extension.

## ⚙️ Configuration

### Step 1: Enable User Profile in Admin Console

1. Go to **Admin Console** → Select realm (e.g., "test")
2. Navigate to **Realm Settings** → **User Profile** tab
3. Click **Create attribute**

### Step 2: Add Secondary Email Attribute

Configure the attribute:

```
Attribute name: secondaryEmail
Display name: Secondary Email
Enabled when: Always
Required: Optional
Permissions: User can view and edit
Validations:
  - email (to validate email format)
  - length (min: 3, max: 255)
```

**Detailed settings:**

- **General:**
  - Attribute name: `secondaryEmail`
  - Display name: `Secondary Email` (or localized: `Email secondaire`)
  - Enabled: `Always`
  
- **Permissions:**
  - ✅ User can view
  - ✅ User can edit
  - ✅ Admin can view
  - ✅ Admin can edit

- **Validations:**
  - Add `email` validator (ensures valid email format)
  - Add `length` validator (min: 3, max: 255)
  - Optional: Add `unique` validator (prevents duplicates)

- **Annotations:**
  - `inputType`: `text` (or `email` for HTML5 input)
  - `inputHelperTextBefore`: "This email can be used as an alternative to your primary email"

### Step 3: Add Verified Flag Attribute (Optional)

For the verification status:

```
Attribute name: secondaryEmailVerified
Display name: Secondary Email Verified
Enabled when: Always
Required: Optional
Permissions: Admin can view and edit (user read-only)
Validations:
  - options: true, false
```

**Detailed settings:**

- **General:**
  - Attribute name: `secondaryEmailVerified`
  - Display name: `Secondary Email Verified`
  - Enabled: `Always`
  
- **Permissions:**
  - ✅ User can view
  - ❌ User can edit (read-only for users)
  - ✅ Admin can view
  - ✅ Admin can edit

- **Annotations:**
  - `inputType`: `select` or `html5-checkbox`

## 🎯 User Experience

Once configured, users can manage their secondary email:

### In Account Console

1. User goes to: `https://your-keycloak.com/realms/test/account`
2. Click **Personal Info** in the left menu
3. See their profile with the new "Secondary Email" field
4. Users can add/edit/remove their secondary email directly

**Example:**
```
┌─────────────────────────────────────┐
│ Personal Info                       │
├─────────────────────────────────────┤
│ Email *                             │
│ mathieu.passenaud@please-open.it    │
│                                     │
│ Secondary Email                     │
│ work@company.com                    │
│ ℹ️ This email can be used as an    │
│   alternative to your primary email │
│                                     │
│ First Name *                        │
│ Mathieu                             │
│                                     │
│ [Save]                              │
└─────────────────────────────────────┘
```

## 🔐 Email Verification

### Option 1: Required Action (Recommended)

Keep the `SecondaryEmailRequiredAction` we created. It provides:
- ✅ Verification code flow
- ✅ Email ownership validation
- ✅ Automatic mark as verified

**Trigger for users:**
```
Authentication → Required Actions
→ "Secondary Email Verification"
→ Set as "Default Action" or assign manually
```

When user adds a secondary email in their profile, trigger the Required Action to verify it.

### Option 2: Manual Verification by Admin

Admins can mark emails as verified:

1. **Users** → Select user → **Attributes** tab
2. Set `secondaryEmailVerified` = `true`

### Option 3: Email Verification Event Listener

Create a custom Event Listener that:
1. Detects when `secondaryEmail` attribute changes
2. Automatically triggers the verification flow
3. Sends verification email

## 🔄 Integration with Authentication Flow

The authenticator still works the same way. It reads the attributes:

```java
// In HideMyEmailAuthenticator
String secondaryEmail = user.getFirstAttribute("secondaryEmail");
String verified = user.getFirstAttribute("secondaryEmailVerified");

if (secondaryEmail != null && "true".equals(verified)) {
    // Show secondary email option in the form
}
```

## 📋 Complete Setup Example

### 1. Configure User Profile

```bash
# Via Admin Console UI (recommended)
Realm Settings → User Profile → Create attribute

Name: secondaryEmail
Display: Secondary Email
Validations: email, length(3-255)
Permissions: User can view/edit
```

### 2. Enable Required Action

```bash
Authentication → Required Actions
→ "Secondary Email Verification" → Enable
```

### 3. Test the Flow

```bash
# 1. User logs into Account Console
# 2. Personal Info → Add secondary email
# 3. Logout and login again
# 4. Required Action triggers → Verify code
# 5. Login flow → Choose between 3 emails
```

## 🎨 Customization

### Localization

Add translations in `messages_[locale].properties`:

```properties
# messages_en.properties
secondaryEmail=Secondary Email
secondaryEmail.tooltip=This email can be used as an alternative to your primary email

# messages_fr.properties
secondaryEmail=Email secondaire
secondaryEmail.tooltip=Cet email peut être utilisé comme alternative à votre email principal
```

### Custom Validation

Add a custom validator for the User Profile:

```java
public class SecondaryEmailValidator implements AttributeValidator {
    @Override
    public ValidationResult validate(AttributeContext context) {
        String email = context.getValue();
        String primaryEmail = context.getUser().getEmail();
        
        if (email != null && email.equalsIgnoreCase(primaryEmail)) {
            return ValidationResult.error(
                "secondaryEmail", 
                "Secondary email cannot be the same as primary"
            );
        }
        
        return ValidationResult.ok();
    }
}
```

Register in `META-INF/services/org.keycloak.validate.ValidatorProvider`.

## 🔍 Verification Status Display

To show verification status in the Account Console, you can customize the theme.

### Option 1: Read-Only Display

Make `secondaryEmailVerified` visible but not editable:

```
Permissions:
- User can view: ✅
- User can edit: ❌
```

Users will see: `Secondary Email Verified: true` (but can't change it)

### Option 2: Custom Template

Create a custom Account Console theme with conditional display:

```html
<#if account.attributes.secondaryEmail??>
  <div class="form-group">
    <label>Secondary Email</label>
    <input type="email" name="secondaryEmail" 
           value="${account.attributes.secondaryEmail!''}" />
    
    <#if account.attributes.secondaryEmailVerified == "true">
      <span class="verified-badge">✅ Verified</span>
    <#else>
      <span class="unverified-badge">⚠️ Not verified</span>
      <a href="/realms/test/account/verify-email">Verify now</a>
    </#if>
  </div>
</#if>
```

## 📊 Comparison: Custom Console vs User Profile

| Feature | Custom React Console | User Profile |
|---------|---------------------|--------------|
| Setup complexity | High (React, build, deploy) | Low (UI configuration) |
| Maintenance | Custom code to maintain | Built-in Keycloak |
| Customization | Full control | Limited to validators |
| User experience | Custom UI | Standard Keycloak UI |
| Localization | Manual | Automatic |
| Updates | Must rebuild on KC update | Automatic |

**Recommendation:** Use User Profile for simplicity. Only build custom console if you need very specific UX.

## 🚀 Quick Start Commands

```bash
# 1. Already done: SecondaryEmailRequiredAction in your JAR
mvn clean package
docker compose restart

# 2. Configure in Admin Console
# Realm Settings → User Profile → Add secondaryEmail attribute

# 3. Enable Required Action
# Authentication → Required Actions → Enable "Secondary Email Verification"

# 4. Test
# http://localhost:8080/realms/test/account → Personal Info
```

## ✅ Benefits of Using User Profile

1. **No custom code** - Just configuration
2. **Automatic validation** - Email format, length, uniqueness
3. **Built-in UI** - Standard Account Console
4. **Automatic API** - REST endpoints work automatically
5. **Easy maintenance** - No rebuild needed for changes
6. **Localization support** - Multi-language out of the box

Your Required Action (`SecondaryEmailRequiredAction`) still provides the verification workflow, which is the valuable part!

## 📚 References

- [Keycloak User Profile Documentation](https://www.keycloak.org/docs/26.0.0/server_admin/#user-profile)
- [Account Console v3](https://www.keycloak.org/docs/26.0.0/server_admin/#account-console)
- [Custom Validators](https://www.keycloak.org/docs/26.0.0/server_development/#user-profile-spi)
