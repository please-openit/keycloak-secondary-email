package it.poit.keycloak.secondaryEmail;

import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.*;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Protocol Mapper that adds the selected email (primary or secondary) to the token.
 * Works in conjunction with EmailSelectorAuthenticator.
 */
public class SelectedEmailMapper extends AbstractOIDCProtocolMapper implements OIDCAccessTokenMapper, OIDCIDTokenMapper, UserInfoTokenMapper {

    private static final Logger logger = Logger.getLogger(SelectedEmailMapper.class);
    
    public static final String PROVIDER_ID = "selected-email-mapper";
    
    private static final String CLAIM_NAME = "tokenClaimName";
    private static final String INCLUDE_IN_ID_TOKEN = "id.token.claim";
    private static final String INCLUDE_IN_ACCESS_TOKEN = "access.token.claim";
    private static final String INCLUDE_IN_USERINFO = "userinfo.token.claim";
    private static final String ADD_EMAIL_TYPE = "addEmailType";

    private static final List<ProviderConfigProperty> configProperties = new ArrayList<>();

    static {
        ProviderConfigProperty property;
        
        property = new ProviderConfigProperty();
        property.setName(CLAIM_NAME);
        property.setLabel("Token Claim Name");
        property.setDefaultValue("email");
        property.setHelpText("Name of the claim to insert into the token. This will contain the selected email address.");
        property.setType(ProviderConfigProperty.STRING_TYPE);
        configProperties.add(property);
        
        property = new ProviderConfigProperty();
        property.setName(INCLUDE_IN_ID_TOKEN);
        property.setLabel("Add to ID token");
        property.setDefaultValue("true");
        property.setType(ProviderConfigProperty.BOOLEAN_TYPE);
        property.setHelpText("Should the claim be added to the ID token?");
        configProperties.add(property);
        
        property = new ProviderConfigProperty();
        property.setName(INCLUDE_IN_ACCESS_TOKEN);
        property.setLabel("Add to access token");
        property.setDefaultValue("true");
        property.setType(ProviderConfigProperty.BOOLEAN_TYPE);
        property.setHelpText("Should the claim be added to the access token?");
        configProperties.add(property);
        
        property = new ProviderConfigProperty();
        property.setName(INCLUDE_IN_USERINFO);
        property.setLabel("Add to userinfo");
        property.setDefaultValue("true");
        property.setType(ProviderConfigProperty.BOOLEAN_TYPE);
        property.setHelpText("Should the claim be added to the userinfo endpoint response?");
        configProperties.add(property);
        
        property = new ProviderConfigProperty();
        property.setName(ADD_EMAIL_TYPE);
        property.setLabel("Add email type claim");
        property.setDefaultValue("true");
        property.setType(ProviderConfigProperty.BOOLEAN_TYPE);
        property.setHelpText("Should an additional claim be added to indicate which email type was selected (primary/secondary)?");
        configProperties.add(property);
    }

    @Override
    public String getDisplayCategory() {
        return TOKEN_MAPPER_CATEGORY;
    }

    @Override
    public String getDisplayType() {
        return "Selected Email Mapper";
    }

    @Override
    public String getHelpText() {
        return "Maps the user's selected email (primary or secondary) to a token claim. " +
               "Works with the Email Selector Authenticator.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return configProperties;
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    protected void setClaim(IDToken token, ProtocolMapperModel mappingModel, UserSessionModel userSession,
                          KeycloakSession keycloakSession, ClientSessionContext clientSessionCtx) {
        
        String selectedEmail = userSession.getNote(EmailSelectorAuthenticator.SELECTED_EMAIL_NOTE);
        String emailType = userSession.getNote(EmailSelectorAuthenticator.EMAIL_TYPE_NOTE);
        
        // If no email was selected (e.g., authenticator not used), fall back to primary email
        if (selectedEmail == null) {
            UserModel user = userSession.getUser();
            selectedEmail = user.getEmail();
            emailType = "primary";
            logger.debugf("No email selection found in session, using primary email: %s", selectedEmail);
        }
        
        // Get the claim name from mapper config
        String claimName = mappingModel.getConfig().get(CLAIM_NAME);
        if (claimName == null || claimName.isEmpty()) {
            claimName = "email";
        }
        
        // Add the selected email to the token
        OIDCAttributeMapperHelper.mapClaim(token, mappingModel, selectedEmail);
        logger.debugf("Added selected email to token: %s (type: %s)", selectedEmail, emailType);
        
        // Optionally add email type claim
        boolean addEmailType = "true".equals(mappingModel.getConfig().get(ADD_EMAIL_TYPE));
        if (addEmailType && emailType != null) {
            token.getOtherClaims().put(claimName + "_type", emailType);
            logger.debugf("Added email type to token: %s", emailType);
        }
    }

    public static ProtocolMapperModel create(String name, String tokenClaimName,
                                            boolean idToken, boolean accessToken, boolean userInfo,
                                            boolean addEmailType) {
        ProtocolMapperModel mapper = new ProtocolMapperModel();
        mapper.setName(name);
        mapper.setProtocolMapper(PROVIDER_ID);
        mapper.setProtocol("openid-connect");
        
        mapper.getConfig().put(CLAIM_NAME, tokenClaimName);
        mapper.getConfig().put(INCLUDE_IN_ID_TOKEN, Boolean.toString(idToken));
        mapper.getConfig().put(INCLUDE_IN_ACCESS_TOKEN, Boolean.toString(accessToken));
        mapper.getConfig().put(INCLUDE_IN_USERINFO, Boolean.toString(userInfo));
        mapper.getConfig().put(ADD_EMAIL_TYPE, Boolean.toString(addEmailType));
        mapper.getConfig().put(OIDCAttributeMapperHelper.JSON_TYPE, "String");
        
        return mapper;
    }
}
