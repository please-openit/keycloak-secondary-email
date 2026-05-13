<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        ${msg("emailSelectorTitle")}
    <#elseif section = "form">
        <div id="kc-email-selector" class="${properties.kcFormCardClass!}">
            <header class="${properties.kcFormHeaderClass!}">
                <#if client.name?has_content>
                    <h1 id="kc-page-title">${msg("emailSelectorHeader", client.name)}</h1>
                <#else>
                    <h1 id="kc-page-title">${msg("emailSelectorHeaderDefault")}</h1>
                </#if>
            </header>

            <div id="kc-email-selector-text" class="${properties.kcFormGroupClass!}">
                <p class="${properties.kcLabelClass!}">${msg("emailSelectorDescription")}</p>
            </div>

            <form id="kc-email-selector-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post">
                <div class="${properties.kcFormGroupClass!}">
                    <div class="${properties.kcInputWrapperClass!}">
                        <div class="radio-card-group">
                            <label class="radio-card" for="primary-email">
                                <input type="radio" 
                                       id="primary-email" 
                                       name="selectedEmail" 
                                       value="primary" 
                                       checked="checked"
                                       class="${properties.kcInputClass!}">
                                <div class="radio-card-content">
                                    <div class="radio-card-title">
                                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                                            <path d="M4 4H20C21.1 4 22 4.9 22 6V18C22 19.1 21.1 20 20 20H4C2.9 20 2 19.1 2 18V6C2 4.9 2.9 4 4 4Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                            <path d="M22 6L12 13L2 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                        </svg>
                                        ${msg("primaryEmailOption")}
                                    </div>
                                    <p class="radio-card-description">
                                        ${msg("primaryEmailDescription")}
                                    </p>
                                    <div class="email-display-box">
                                        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                                            <path d="M20 21V19C20 17.9391 19.5786 16.9217 18.8284 16.1716C18.0783 15.4214 17.0609 15 16 15H8C6.93913 15 5.92172 15.4214 5.17157 16.1716C4.42143 16.9217 4 17.9391 4 19V21" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                            <path d="M12 11C14.2091 11 16 9.20914 16 7C16 4.79086 14.2091 3 12 3C9.79086 3 8 4.79086 8 7C8 9.20914 9.79086 11 12 11Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                        </svg>
                                        <code class="email-address">${primaryEmail}</code>
                                    </div>
                                </div>
                            </label>

                            <label class="radio-card" for="secondary-email">
                                <input type="radio" 
                                       id="secondary-email" 
                                       name="selectedEmail" 
                                       value="secondary"
                                       class="${properties.kcInputClass!}">
                                <div class="radio-card-content">
                                    <div class="radio-card-title">
                                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                                            <path d="M12 15C13.6569 15 15 13.6569 15 12C15 10.3431 13.6569 9 12 9C10.3431 9 9 10.3431 9 12C9 13.6569 10.3431 15 12 15Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                            <path d="M2 12C2 12 5 5 12 5C19 5 22 12 22 12C22 12 19 19 12 19C5 19 2 12 2 12Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                        </svg>
                                        ${msg("secondaryEmailOption")}
                                    </div>
                                    <p class="radio-card-description">
                                        ${msg("secondaryEmailDescription")}
                                    </p>
                                    <div class="email-display-box">
                                        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                                            <path d="M9 12L11 14L15 10" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                            <path d="M21 12C21 16.9706 16.9706 21 12 21C7.02944 21 3 16.9706 3 12C3 7.02944 7.02944 3 12 3C16.9706 3 21 7.02944 21 12Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                                        </svg>
                                        <code class="email-address">${secondaryEmail}</code>
                                    </div>
                                </div>
                            </label>
                        </div>
                    </div>
                </div>

                <div id="kc-form-buttons" class="${properties.kcFormGroupClass!}">
                    <input class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}" 
                           name="continue" 
                           id="kc-continue" 
                           type="submit" 
                           value="${msg("doContinue")}"/>
                </div>
            </form>
        </div>

        <style>
            .radio-card-group {
                display: flex;
                flex-direction: column;
                gap: 1rem;
                margin: 1.5rem 0;
            }

            .radio-card {
                position: relative;
                display: flex;
                align-items: flex-start;
                padding: 1.25rem;
                border: 2px solid #d1d5db;
                border-radius: 0.5rem;
                cursor: pointer;
                transition: all 0.2s;
                background-color: #fff;
            }

            .radio-card:hover {
                border-color: #3b82f6;
                background-color: #f9fafb;
            }

            .radio-card input[type="radio"] {
                position: absolute;
                opacity: 0;
                width: 0;
                height: 0;
            }

            .radio-card input[type="radio"]:checked + .radio-card-content {
                color: #3b82f6;
            }

            .radio-card input[type="radio"]:checked ~ * {
                border-color: #3b82f6;
            }

            .radio-card input[type="radio"]:checked::before {
                content: '';
                position: absolute;
                top: 1rem;
                right: 1rem;
                width: 20px;
                height: 20px;
                border-radius: 50%;
                background-color: #3b82f6;
                border: 2px solid #fff;
                box-shadow: 0 0 0 2px #3b82f6;
            }

            .radio-card-content {
                display: flex;
                flex-direction: column;
                gap: 0.5rem;
                width: 100%;
            }

            .radio-card-title {
                display: flex;
                align-items: center;
                gap: 0.75rem;
                font-weight: 600;
                font-size: 1rem;
                color: #111827;
            }

            .radio-card-title svg {
                color: #6b7280;
                flex-shrink: 0;
            }

            .radio-card input[type="radio"]:checked + .radio-card-content .radio-card-title {
                color: #3b82f6;
            }

            .radio-card input[type="radio"]:checked + .radio-card-content .radio-card-title svg {
                color: #3b82f6;
            }

            .radio-card-description {
                margin: 0;
                font-size: 0.875rem;
                color: #6b7280;
                line-height: 1.5;
            }

            .email-display-box {
                display: flex;
                align-items: center;
                gap: 0.5rem;
                margin-top: 0.75rem;
                padding: 0.75rem;
                background-color: #f0f9ff;
                border: 1px solid #bfdbfe;
                border-radius: 0.375rem;
            }

            .radio-card input[type="radio"]:checked + .radio-card-content .email-display-box {
                background-color: #dbeafe;
                border-color: #3b82f6;
            }

            .email-display-box svg {
                color: #3b82f6;
                flex-shrink: 0;
            }

            .email-address {
                font-family: 'Monaco', 'Menlo', 'Courier New', monospace;
                font-size: 0.875rem;
                color: #1e40af;
                font-weight: 600;
                word-break: break-all;
            }

            .radio-card input[type="radio"]:checked ~ .radio-card {
                border-color: #3b82f6;
                background-color: #eff6ff;
            }
        </style>
    </#if>
</@layout.registrationLayout>
