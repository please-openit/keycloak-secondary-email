package it.poit.keycloak.secondaryEmail;

import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.events.EventBuilder;
import org.keycloak.events.EventType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.services.validation.Validation;
import org.jboss.logging.Logger;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Required Action to add and verify a secondary email address.
 * 
 * This is independent from the Hide My Email feature.
 * It allows users to register and verify an alternative email address.
 * 
 * Flow:
 * 1. User enters secondary email
 * 2. Verification code is sent to that email
 * 3. User enters verification code
 * 4. Email is marked as verified
 */
public class SecondaryEmailRequiredAction implements RequiredActionProvider {

    private static final Logger logger = Logger.getLogger(SecondaryEmailRequiredAction.class);
    
    public static final String PROVIDER_ID = "secondary-email-verification";
    
    // User attributes
    public static final String SECONDARY_EMAIL_ATTR = "secondaryEmail";
    public static final String SECONDARY_EMAIL_VERIFIED_ATTR = "secondaryEmailVerified";
    
    // Temporary attributes for verification process
    private static final String VERIFICATION_CODE_ATTR = "secondaryEmailVerificationCode";
    private static final String VERIFICATION_CODE_TIMESTAMP_ATTR = "secondaryEmailVerificationCodeTimestamp";
    private static final String PENDING_SECONDARY_EMAIL_ATTR = "pendingSecondaryEmail";
    
    private static final long CODE_EXPIRY_MINUTES = 10;

    @Override
    public void evaluateTriggers(RequiredActionContext context) {
        // This action is manually triggered, not automatic
    }

    @Override
    public void requiredActionChallenge(RequiredActionContext context) {
        UserModel user = context.getUser();
        String secondaryEmail = user.getFirstAttribute(SECONDARY_EMAIL_ATTR);
        String verified = user.getFirstAttribute(SECONDARY_EMAIL_VERIFIED_ATTR);
        String pendingEmail = user.getFirstAttribute(PENDING_SECONDARY_EMAIL_ATTR);
        
        Response response;
        
        if (pendingEmail != null) {
            // Show verification code form
            response = context.form()
                .setAttribute("pendingEmail", pendingEmail)
                .createForm("secondary-email-verify-code.ftl");
        } else {
            // Show email input form
            response = context.form()
                .setAttribute("secondaryEmail", secondaryEmail != null ? secondaryEmail : "")
                .setAttribute("verified", "true".equals(verified))
                .createForm("secondary-email-add.ftl");
        }
        
        context.challenge(response);
    }

    @Override
    public void processAction(RequiredActionContext context) {
        EventBuilder event = context.getEvent();
        UserModel user = context.getUser();
        KeycloakSession session = context.getSession();
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        
        String action = formData.getFirst("action");
        
        if ("submit-email".equals(action)) {
            processEmailSubmission(context, user, session, formData, event);
        } else if ("verify-code".equals(action)) {
            processCodeVerification(context, user, formData, event);
        } else if ("cancel".equals(action)) {
            // Clear pending verification
            user.removeAttribute(PENDING_SECONDARY_EMAIL_ATTR);
            user.removeAttribute(VERIFICATION_CODE_ATTR);
            user.removeAttribute(VERIFICATION_CODE_TIMESTAMP_ATTR);
            context.success();
        }
    }

    private void processEmailSubmission(RequiredActionContext context, UserModel user, 
                                       KeycloakSession session, MultivaluedMap<String, String> formData,
                                       EventBuilder event) {
        String secondaryEmail = formData.getFirst("secondaryEmail");
        
        // Validate email
        if (Validation.isBlank(secondaryEmail)) {
            Response response = context.form()
                .addError(new FormMessage("secondaryEmail", "Please enter an email address"))
                .setAttribute("secondaryEmail", "")
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
            return;
        }
        
        if (!Validation.isEmailValid(secondaryEmail)) {
            Response response = context.form()
                .addError(new FormMessage("secondaryEmail", "Invalid email address"))
                .setAttribute("secondaryEmail", secondaryEmail)
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
            return;
        }
        
        // Check if email is same as primary
        if (secondaryEmail.equalsIgnoreCase(user.getEmail())) {
            Response response = context.form()
                .addError(new FormMessage("secondaryEmail", "Secondary email cannot be the same as primary email"))
                .setAttribute("secondaryEmail", secondaryEmail)
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
            return;
        }
        
        // Check if email is already used by another user
        if (isEmailAlreadyUsed(session, secondaryEmail, user.getId())) {
            Response response = context.form()
                .addError(new FormMessage("secondaryEmail", "This email is already in use"))
                .setAttribute("secondaryEmail", secondaryEmail)
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
            return;
        }
        
        // Generate verification code
        String code = generateVerificationCode();
        long timestamp = System.currentTimeMillis();
        
        // Store pending email and code
        user.setSingleAttribute(PENDING_SECONDARY_EMAIL_ATTR, secondaryEmail);
        user.setSingleAttribute(VERIFICATION_CODE_ATTR, code);
        user.setSingleAttribute(VERIFICATION_CODE_TIMESTAMP_ATTR, String.valueOf(timestamp));
        
        // Send verification email
        try {
            sendVerificationEmail(context, secondaryEmail, code);
            logger.infof("Verification code sent for secondary email verification");
            event.event(EventType.SEND_VERIFY_EMAIL).detail("email", secondaryEmail).success();
            
            // Show verification form
            Response response = context.form()
                .setAttribute("pendingEmail", secondaryEmail)
                .setSuccess("Verification code sent to " + secondaryEmail)
                .createForm("secondary-email-verify-code.ftl");
            context.challenge(response);
        } catch (EmailException e) {
            logger.error("Failed to send verification email", e);
            Response response = context.form()
                .setError("Failed to send verification email")
                .setAttribute("secondaryEmail", secondaryEmail)
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
        }
    }

    private void processCodeVerification(RequiredActionContext context, UserModel user,
                                        MultivaluedMap<String, String> formData, EventBuilder event) {
        String enteredCode = formData.getFirst("code");
        String storedCode = user.getFirstAttribute(VERIFICATION_CODE_ATTR);
        String timestampStr = user.getFirstAttribute(VERIFICATION_CODE_TIMESTAMP_ATTR);
        String pendingEmail = user.getFirstAttribute(PENDING_SECONDARY_EMAIL_ATTR);
        
        if (storedCode == null || timestampStr == null || pendingEmail == null) {
            Response response = context.form()
                .setError("Verification session expired. Please start again.")
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
            return;
        }
        
        // Check if code expired
        long timestamp = Long.parseLong(timestampStr);
        long elapsedMinutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - timestamp);
        
        if (elapsedMinutes > CODE_EXPIRY_MINUTES) {
            user.removeAttribute(VERIFICATION_CODE_ATTR);
            user.removeAttribute(VERIFICATION_CODE_TIMESTAMP_ATTR);
            user.removeAttribute(PENDING_SECONDARY_EMAIL_ATTR);
            
            Response response = context.form()
                .setError("Verification code expired. Please request a new one.")
                .createForm("secondary-email-add.ftl");
            context.challenge(response);
            return;
        }
        
        // Verify code
        if (!storedCode.equals(enteredCode)) {
            Response response = context.form()
                .addError(new FormMessage("code", "Invalid verification code"))
                .setAttribute("pendingEmail", pendingEmail)
                .createForm("secondary-email-verify-code.ftl");
            context.challenge(response);
            return;
        }
        
        // Code is valid - save secondary email as verified
        user.setSingleAttribute(SECONDARY_EMAIL_ATTR, pendingEmail);
        user.setSingleAttribute(SECONDARY_EMAIL_VERIFIED_ATTR, "true");
        
        // Clean up temporary attributes
        user.removeAttribute(VERIFICATION_CODE_ATTR);
        user.removeAttribute(VERIFICATION_CODE_TIMESTAMP_ATTR);
        user.removeAttribute(PENDING_SECONDARY_EMAIL_ATTR);
        
        logger.infof("Secondary email verified successfully");
        event.event(EventType.VERIFY_EMAIL).detail("email", pendingEmail).success();
        
        context.success();
    }

    private boolean isEmailAlreadyUsed(KeycloakSession session, String email, String currentUserId) {
        // Check primary emails
        UserModel existingUser = session.users().getUserByEmail(session.getContext().getRealm(), email);
        if (existingUser != null && !existingUser.getId().equals(currentUserId)) {
            return true;
        }
        
        // Check secondary emails
        return session.users()
            .searchForUserByUserAttributeStream(session.getContext().getRealm(), SECONDARY_EMAIL_ATTR, email)
            .anyMatch(user -> !user.getId().equals(currentUserId));
    }

    private String generateVerificationCode() {
        // Generate 6-digit numeric code
        int code = (int) (Math.random() * 900000) + 100000;
        return String.valueOf(code);
    }

    private void sendVerificationEmail(RequiredActionContext context, String email, String code) throws EmailException {
        EmailTemplateProvider emailProvider = context.getSession().getProvider(EmailTemplateProvider.class);
        
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("code", code);
        attributes.put("expiryMinutes", CODE_EXPIRY_MINUTES);
        
        emailProvider.setRealm(context.getRealm())
            .setUser(context.getUser())
            .setAttribute("secondaryEmail", email)
            .send("secondaryEmailVerificationSubject", "secondary-email-verification.ftl", attributes);
    }

    @Override
    public void close() {
        // Nothing to close
    }
}
