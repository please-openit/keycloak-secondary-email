<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('code'); section>
    <#if section = "header">
        ${msg("secondaryEmailVerifyCodeTitle")}
    <#elseif section = "form">
        <p class="${properties.kcFormGroupClass!}">
            ${msg("secondaryEmailVerifyCodeInstruction", pendingEmail)}
        </p>

        <form id="kc-verify-code-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post">
            <div class="${properties.kcFormGroupClass!}">
                <div class="${properties.kcLabelWrapperClass!}">
                    <label for="code" class="${properties.kcLabelClass!}">${msg("verificationCodeLabel")}</label>
                </div>
                <div class="${properties.kcInputWrapperClass!}">
                    <input type="text" id="code" name="code" 
                           class="${properties.kcInputClass!}" 
                           aria-invalid="<#if messagesPerField.existsError('code')>true</#if>"
                           autocomplete="off" 
                           pattern="[0-9]{6}"
                           maxlength="6"
                           autofocus />
                    <#if messagesPerField.existsError('code')>
                        <span id="input-error-code" class="${properties.kcInputErrorMessageClass!}" aria-live="polite">
                            ${kcSanitize(messagesPerField.get('code'))?no_esc}
                        </span>
                    </#if>
                </div>
            </div>

            <div class="${properties.kcFormGroupClass!}">
                <div id="kc-form-buttons" class="${properties.kcFormButtonsClass!}">
                    <input class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}" 
                           type="submit" name="action" value="verify-code"/>
                    <input class="${properties.kcButtonClass!} ${properties.kcButtonDefaultClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}" 
                           style="margin-top: 10px;" type="submit" name="action" value="cancel"/>
                </div>
            </div>
        </form>
    </#if>
</@layout.registrationLayout>
