package it.poit.keycloak.secondaryEmail;

import org.keycloak.Config;
import org.keycloak.authentication.RequiredActionFactory;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

/**
 * Factory for SecondaryEmailRequiredAction.
 * 
 * This is independent from the Hide My Email feature.
 */
public class SecondaryEmailRequiredActionFactory implements RequiredActionFactory {

    @Override
    public RequiredActionProvider create(KeycloakSession session) {
        return new SecondaryEmailRequiredAction();
    }

    @Override
    public String getId() {
        return SecondaryEmailRequiredAction.PROVIDER_ID;
    }

    @Override
    public String getDisplayText() {
        return "Secondary Email Verification";
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
