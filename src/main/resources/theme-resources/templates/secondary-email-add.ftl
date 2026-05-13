<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('secondaryEmail'); section>
    <#if section = "header">
        ${msg("secondaryEmailAddTitle")}
    <#elseif section = "form">
        <form id="kc-secondary-email-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post">
            <div class="${properties.kcFormGroupClass!}">
                <div class="${properties.kcLabelWrapperClass!}">
                    <label for="secondaryEmail" class="${properties.kcLabelClass!}">${msg("secondaryEmailLabel")}</label>
                </div>
                <div class="${properties.kcInputWrapperClass!}">
                    <input type="email" id="secondaryEmail" name="secondaryEmail" 
                           class="${properties.kcInputClass!}" 
                           value="${(secondaryEmail!'')}" 
                           aria-invalid="<#if messagesPerField.existsError('secondaryEmail')>true</#if>"
                           autocomplete="email" 
                           autofocus />
                    <#if messagesPerField.existsError('secondaryEmail')>
                        <span id="input-error-secondaryEmail" class="${properties.kcInputErrorMessageClass!}" aria-live="polite">
                            ${kcSanitize(messagesPerField.get('secondaryEmail'))?no_esc}
                        </span>
                    </#if>
                </div>
            </div>

            <#if verified?? && verified>
                <div class="${properties.kcFormGroupClass!}">
                    <div class="alert alert-success">
                        <span class="kc-feedback-text">${msg("secondaryEmailAlreadyVerified")}</span>
                    </div>
                </div>
            </#if>

            <div class="${properties.kcFormGroupClass!}">
                <div id="kc-form-options" class="${properties.kcFormOptionsClass!}">
                    <div class="${properties.kcFormOptionsWrapperClass!}">
                    </div>
                </div>

                <div id="kc-form-buttons" class="${properties.kcFormButtonsClass!}">
                    <input class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}" 
                           type="submit" name="action" value="submit-email"/>
                    <input class="${properties.kcButtonClass!} ${properties.kcButtonDefaultClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}" 
                           style="margin-top: 10px;" type="submit" name="action" value="cancel"/>
                </div>
            </div>
        </form>
    </#if>
</@layout.registrationLayout>
