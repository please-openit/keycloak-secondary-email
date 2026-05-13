# Email Selector - Authenticator et Mapper

## Vue d'ensemble

Ce module ajoute deux composants principaux pour gérer la sélection d'email (principal ou secondaire) lors de l'authentification :

1. **Email Selector Authenticator** : Permet à l'utilisateur de choisir entre son email principal et son email secondaire vérifié
2. **Selected Email Mapper** : Ajoute l'email sélectionné dans les tokens (ID Token, Access Token, UserInfo)

## Composants

### 1. EmailSelectorAuthenticator

Un authenticator qui affiche un formulaire permettant à l'utilisateur de choisir entre son email principal et secondaire.

**Comportement :**
- Si l'utilisateur n'a pas d'email secondaire vérifié, l'étape est automatiquement passée
- Sinon, un formulaire de sélection est affiché avec les deux options
- Le choix de l'utilisateur est stocké dans la session pour être utilisé par le mapper

### 2. SelectedEmailMapper

Un Protocol Mapper OIDC qui ajoute l'email sélectionné dans les tokens.

**Fonctionnalités :**
- Ajoute l'email sélectionné dans le claim configuré (par défaut : `email`)
- Peut optionnellement ajouter un claim indiquant le type d'email (`email_type` : `primary` ou `secondary`)
- Compatible avec ID Token, Access Token et UserInfo endpoint
- Si aucune sélection n'a été faite, utilise automatiquement l'email principal

## Configuration dans Keycloak

### Étape 1 : Compiler et déployer le SPI

```bash
mvn clean package
# Le JAR sera créé dans target/
# Copier le JAR dans le dossier providers de Keycloak
```

### Étape 2 : Ajouter l'Authenticator au flux d'authentification

1. Aller dans **Authentication** > **Flows**
2. Créer un nouveau flux ou dupliquer un flux existant (ex: "Browser with Email Selection")
3. Ajouter une exécution après l'authentification de l'utilisateur
4. Sélectionner **"Email Selector"**
5. Configurer le requirement selon vos besoins :
   - **REQUIRED** : L'utilisateur doit toujours faire un choix s'il a un email secondaire
   - **ALTERNATIVE** : L'email selector peut être une alternative à d'autres méthodes
   - **DISABLED** : Désactiver la sélection d'email

### Étape 3 : Assigner le flux au client

1. Aller dans **Clients** > Sélectionner votre client
2. Dans l'onglet **Settings** > **Authentication Flow Overrides**
3. Définir **Browser Flow** sur votre nouveau flux

### Étape 4 : Ajouter le Protocol Mapper

1. Aller dans **Clients** > Sélectionner votre client > **Client scopes**
2. Sélectionner un scope (ex: le dedicated scope du client)
3. Onglet **Mappers** > **Add mapper** > **By configuration**
4. Sélectionner **"Selected Email Mapper"**
5. Configurer le mapper :
   - **Name** : "Selected Email"
   - **Token Claim Name** : "email" (ou le nom de votre choix)
   - **Add to ID token** : ON
   - **Add to access token** : ON
   - **Add to userinfo** : ON
   - **Add email type claim** : ON (pour avoir aussi le type d'email)

## Exemple de token résultant

Avec l'email secondaire sélectionné :

```json
{
  "sub": "user-id",
  "email": "secondary@example.com",
  "email_type": "secondary",
  "email_verified": true,
  ...
}
```

Avec l'email principal sélectionné :

```json
{
  "sub": "user-id",
  "email": "primary@example.com",
  "email_type": "primary",
  "email_verified": true,
  ...
}
```

## Personnalisation des messages

Les messages sont définis dans `messages_en.properties`. Vous pouvez les traduire dans d'autres langues :

```properties
# Email Selection
emailSelectorTitle=Select Email Address
emailSelectorDescription=You have both a primary and secondary email address. Please select which one you would like to use for this session.
primaryEmailOption=Primary Email
secondaryEmailOption=Secondary Email
```

## Personnalisation du template

Le template se trouve dans `theme-resources/templates/email-selector.ftl`. Vous pouvez le personnaliser selon vos besoins.

## Workflow complet

1. L'utilisateur s'authentifie (username/password, etc.)
2. Si l'utilisateur a un email secondaire vérifié, l'**Email Selector Authenticator** affiche le formulaire de sélection
3. L'utilisateur choisit son email (principal ou secondaire)
4. Le choix est stocké dans la session utilisateur
5. Lors de la génération du token, le **Selected Email Mapper** récupère le choix et l'ajoute au token
6. L'application cliente reçoit le token avec l'email sélectionné

## Notes importantes

- L'email secondaire doit être vérifié pour apparaître dans la sélection (utiliser le SecondaryEmailRequiredAction)
- Si l'Email Selector Authenticator n'est pas utilisé dans le flux, le mapper utilisera automatiquement l'email principal
- Le choix de l'email est valable pour la durée de la session utilisateur
- Vous pouvez désactiver le claim `email_type` dans la configuration du mapper si vous n'en avez pas besoin

## Dépendances avec les autres composants

Ce module fonctionne en complément du **SecondaryEmailRequiredAction** qui permet aux utilisateurs d'ajouter et de vérifier leur email secondaire.

Workflow complet recommandé :
1. Utilisateur ajoute un email secondaire via **SecondaryEmailRequiredAction**
2. Utilisateur vérifie l'email secondaire
3. À la prochaine connexion, l'**EmailSelectorAuthenticator** permet de choisir l'email
4. Le **SelectedEmailMapper** inclut l'email choisi dans le token
