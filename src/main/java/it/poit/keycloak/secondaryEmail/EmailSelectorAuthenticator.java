package it.poit.keycloak.secondaryEmail;

import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.jboss.logging.Logger;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;

/**
 * Authenticator that allows users to choose between their primary and secondary email.
 * The selected email is stored in the user session for use by the protocol mapper.
 */
public class EmailSelectorAuthenticator implements Authenticator {

    private static final Logger logger = Logger.getLogger(EmailSelectorAuthenticator.class);
    
    public static final String SELECTED_EMAIL_NOTE = "selectedEmail";
    public static final String EMAIL_TYPE_NOTE = "selectedEmailType"; // "primary" or "secondary"

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        UserModel user = context.getUser();
        
        // Check if user has a verified secondary email
        String secondaryEmail = user.getFirstAttribute(SecondaryEmailRequiredAction.SECONDARY_EMAIL_ATTR);
        String verified = user.getFirstAttribute(SecondaryEmailRequiredAction.SECONDARY_EMAIL_VERIFIED_ATTR);
        
        // If no secondary email or not verified, skip this step
        if (secondaryEmail == null || !"true".equals(verified)) {
            logger.debugf("User %s has no verified secondary email, skipping email selection", user.getUsername());
            context.success();
            return;
        }
        
        // Show email selection form
        Response response = context.form()
            .setAttribute("primaryEmail", user.getEmail())
            .setAttribute("secondaryEmail", secondaryEmail)
            .createForm("email-selector.ftl");
        
        context.challenge(response);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        String selectedEmailType = formData.getFirst("selectedEmail");
        
        if (selectedEmailType == null || (!selectedEmailType.equals("primary") && !selectedEmailType.equals("secondary"))) {
            // Default to primary if nothing selected
            selectedEmailType = "primary";
        }
        
        UserModel user = context.getUser();
        String selectedEmail;
        
        if ("secondary".equals(selectedEmailType)) {
            selectedEmail = user.getFirstAttribute(SecondaryEmailRequiredAction.SECONDARY_EMAIL_ATTR);
            logger.infof("User %s selected secondary email: %s", user.getUsername(), selectedEmail);
        } else {
            selectedEmail = user.getEmail();
            logger.infof("User %s selected primary email: %s", user.getUsername(), selectedEmail);
        }
        
        // Store selection in authentication session for protocol mapper
        context.getAuthenticationSession().setUserSessionNote(SELECTED_EMAIL_NOTE, selectedEmail);
        context.getAuthenticationSession().setUserSessionNote(EMAIL_TYPE_NOTE, selectedEmailType);
        
        context.success();
    }

    @Override
    public boolean requiresUser() {
        return true;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        // This authenticator is always available
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
        // No required actions
    }

    @Override
    public void close() {
        // Nothing to close
    }
}
