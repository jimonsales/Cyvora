@extends('legal.layout')

@section('title', 'Terms of Service')
@section('heading', 'Terms of Service')
@section('summary', 'These Terms of Service govern access to and use of the Cyvora website, mobile application, features, and related services.')
@section('version', 'Version 1.0 · Effective date: December 17, 2026 · Last updated: December 17, 2026')
@section('approved', 'true')
@section('robots', 'index, follow')

@section('content')
    <h2>1. About These Terms</h2>
    <p>Welcome to Cyvora.</p>
    <p>
        These Terms of Service (“Terms”) govern your access to and use of the Cyvora website, mobile application, features, and
        related services (collectively referred to as the “Services”).
    </p>
    <p>
        Cyvora is a digital security and scam-awareness platform designed to help users identify, analyze, and understand potentially
        fraudulent messages, suspicious links, notifications, and other digital threats.
    </p>
    <p>In these Terms, “Cyvora,” “we,” “us,” and “our” refer to the operator of the Cyvora Services.</p>
    <p>By accessing, registering for, or using Cyvora, you agree to comply with these Terms and our <a href="{{ route('legal.privacy') }}">Privacy Policy</a>.</p>
    <p>If you do not agree with these Terms, you should discontinue using the Services.</p>
    <p>
        <strong>Service Operator:</strong> Cyvora<br>
        <strong>Country:</strong> Philippines<br>
        <strong>Address:</strong> Victoria Crossing, Tago, Surigao del Sur, Philippines<br>
        <strong>Contact Email:</strong> <a href="mailto:cyvora70@gmail.com">cyvora70@gmail.com</a>
    </p>

    <h2>2. Eligibility and User Accounts</h2>
    <h3>2.1 Eligibility</h3>
    <p>
        You must meet the minimum age requirements and applicable legal requirements in your jurisdiction to use Cyvora.
        Users who are not legally permitted to independently consent to applicable data processing or contractual arrangements
        must obtain appropriate parental or legal guardian authorization where required by law.
        Cyvora may restrict access when necessary to comply with applicable laws and protect users.
    </p>
    <h3>2.2 Account Registration</h3>
    <p>Certain features may require you to create an account. When registering, you agree to:</p>
    <ul>
        <li>Provide accurate and complete registration information.</li>
        <li>Maintain the accuracy of your account information.</li>
        <li>Keep your login credentials confidential.</li>
        <li>Avoid sharing your account with unauthorized individuals.</li>
        <li>Notify Cyvora if you suspect unauthorized access.</li>
        <li>Use your account only for lawful purposes.</li>
    </ul>
    <p>
        You are responsible for activities conducted through your account, except where applicable law provides otherwise or the
        activity results from circumstances beyond your reasonable control.
    </p>
    <h3>2.3 Account Security</h3>
    <p>
        Cyvora may implement authentication, email verification, session management, and other security measures to protect user
        accounts. You must not attempt to bypass authentication controls or access another user's account without authorization.
    </p>
    <h3>2.4 Account Suspension and Termination</h3>
    <p>Cyvora may restrict, suspend, or terminate accounts when reasonably necessary due to:</p>
    <ul>
        <li>Violations of these Terms.</li>
        <li>Fraudulent or abusive activities.</li>
        <li>Unauthorized access attempts.</li>
        <li>Security threats.</li>
        <li>Legal or regulatory requirements.</li>
        <li>Activities that threaten the safety or reliability of the Services.</li>
    </ul>
    <p>Where reasonably possible and legally permitted, users will receive notice explaining the reason for significant account restrictions.</p>
    <p>You may request account deletion through the available account settings or by contacting <a href="mailto:cyvora70@gmail.com">cyvora70@gmail.com</a>.</p>

    <h2>3. Description of the Services</h2>
    <p>Cyvora provides digital security and scam-awareness features that may include:</p>
    <h3>3.1 Scam Message Analysis</h3>
    <p>Users may submit suspicious text messages, SMS content, or other written communications for analysis. Cyvora may evaluate submitted content to identify potential scam indicators, suspicious wording, fraudulent claims, phishing attempts, and other warning signs.</p>
    <h3>3.2 Suspicious Link Analysis</h3>
    <p>Cyvora may analyze website addresses, URLs, and domains to identify potentially harmful or suspicious destinations. Analysis may use available security intelligence and reputation information.</p>
    <h3>3.3 Notification Monitoring</h3>
    <p>
        Where supported, users may enable notification monitoring by granting the necessary device permissions. This functionality
        may allow Cyvora to examine notifications from supported applications for potential security threats. Users are responsible
        for reviewing the permissions they grant and understanding the information accessible through notification monitoring.
    </p>
    <h3>3.4 AI-Assisted Analysis</h3>
    <p>
        Cyvora may use artificial intelligence and automated processing to generate security classifications, explanations, and
        recommendations. Results may vary depending on the submitted content, available information, external services, and model capabilities.
    </p>
    <h3>3.5 Family Protection</h3>
    <p>
        Cyvora may provide features that allow users to establish family groups, invite members, and share selected security-related
        information. Users must only invite individuals they are authorized to invite and must respect the privacy and permissions of other members.
    </p>
    <h3>3.6 Other Features</h3>
    <p>
        Cyvora may introduce additional security tools, dashboards, reporting features, educational resources, and account-management
        capabilities. Feature availability may depend on the device, operating system, subscription status, region, or application version.
    </p>

    <h2>4. Automated Analysis and Important Limitations</h2>
    <p>Cyvora is intended to assist users in recognizing potential digital threats. However, automated analysis is not perfect.</p>
    <p>Cyvora does not guarantee that:</p>
    <ul>
        <li>Every scam or fraudulent message will be detected.</li>
        <li>Every suspicious link will be identified.</li>
        <li>Every malicious website will be classified correctly.</li>
        <li>Every legitimate message will receive a safe classification.</li>
        <li>Analysis results will always be accurate or available.</li>
        <li>External security intelligence or AI providers will always return complete information.</li>
    </ul>
    <p>A message classified as safe may still be fraudulent. A message classified as suspicious may be legitimate.</p>
    <p>Users should independently verify suspicious communications, website addresses, requests for money, and requests for confidential information.</p>
    <p><strong>Cyvora is an assistance tool, not a guarantee of digital safety.</strong></p>

    <h2>5. No Professional or Financial Advice</h2>
    <p>
        Information and recommendations generated by Cyvora are provided for general informational and security-awareness purposes.
        Cyvora does not provide professional legal, financial, banking, investment, or law-enforcement advice.
    </p>
    <p>
        Users should contact appropriate professionals, financial institutions, authorities, or service providers when dealing with
        serious security incidents, financial losses, suspected fraud, or legal matters. Cyvora does not make decisions on behalf of
        banks, government agencies, telecommunications companies, or law-enforcement organizations.
    </p>

    <h2>6. User Submissions and Content</h2>
    <p>You may submit messages, links, images, screenshots, reports, feedback, and other materials through Cyvora.</p>
    <h3>6.1 Ownership</h3>
    <p>You retain ownership of content that you submit, subject to any rights belonging to other individuals or organizations. You must have the necessary rights, permissions, or lawful authority to submit content through the Services.</p>
    <h3>6.2 Permission to Process Submissions</h3>
    <p>By submitting content, you authorize Cyvora to process that content as reasonably necessary to:</p>
    <ul>
        <li>Provide the requested analysis.</li>
        <li>Generate security assessments.</li>
        <li>Display analysis results.</li>
        <li>Maintain relevant user-requested history features.</li>
        <li>Protect and maintain the Services.</li>
        <li>Investigate technical problems and security incidents.</li>
    </ul>
    <p>
        This permission does not transfer ownership of your submitted content to Cyvora. Personal information contained in submitted
        materials will be handled in accordance with our <a href="{{ route('legal.privacy') }}">Privacy Policy</a> and applicable data protection laws.
    </p>
    <h3>6.3 Prohibited Submissions</h3>
    <p>You must not submit content that:</p>
    <ul>
        <li>You are legally prohibited from sharing.</li>
        <li>Violates another person's privacy or intellectual property rights.</li>
        <li>Contains unlawful threats or harassment.</li>
        <li>Is intended to facilitate fraud or criminal activity.</li>
        <li>Contains malicious software or harmful code intended to compromise the Services.</li>
        <li>Is intended to deceive, exploit, or harm other users.</li>
    </ul>
    <h3>6.4 AI Model Training</h3>
    <p>
        Submitting content for analysis does not automatically grant Cyvora or third-party AI providers unrestricted rights to use
        that content for unrelated AI model training. Any additional use must comply with applicable privacy laws, provider agreements,
        and the disclosures made to users.
    </p>

    <h2>7. Acceptable Use Policy</h2>
    <p>You agree to use Cyvora responsibly and lawfully. You must not:</p>
    <ol>
        <li>Use Cyvora to commit, facilitate, or promote fraud.</li>
        <li>Attempt to steal personal information, passwords, or authentication credentials.</li>
        <li>Access accounts or information belonging to other users without authorization.</li>
        <li>Reverse engineer, exploit, or interfere with the Services except where such restrictions are prohibited by law.</li>
        <li>Introduce malware, malicious scripts, or harmful software.</li>
        <li>Attempt to bypass security controls or authentication mechanisms.</li>
        <li>Abuse API endpoints or overload application infrastructure.</li>
        <li>Use automated tools to disrupt or misuse the Services.</li>
        <li>Submit unlawful, threatening, or abusive content.</li>
        <li>Impersonate another person, organization, or legitimate service.</li>
        <li>Use Cyvora to harass, stalk, or unlawfully monitor another individual.</li>
        <li>Misrepresent Cyvora's analysis results as official certifications or guaranteed security findings.</li>
        <li>Use the Services in violation of applicable laws or regulations.</li>
    </ol>
    <p>Cyvora reserves the right to investigate suspected violations and take reasonable protective action.</p>

    <h2>8. Third-Party Services and Integrations</h2>
    <p>
        Cyvora may rely on external providers for infrastructure, authentication, artificial intelligence, security intelligence,
        hosting, and related functionality. These services may include database providers, AI platforms, URL reputation services,
        and other technical integrations.
    </p>
    <p>
        Third-party services operate under their own terms, privacy policies, availability conditions, and service limitations.
        Cyvora does not control the independent operations of external providers and is not responsible for interruptions, inaccurate
        results, or changes originating from services outside its reasonable control. Where applicable, users may need to comply with
        the terms of the relevant third-party providers.
    </p>

    <h2>9. Privacy and Data Protection</h2>
    <p>Your use of Cyvora is also governed by our <a href="{{ route('legal.privacy') }}">Privacy Policy</a>. Our Privacy Policy explains:</p>
    <ul>
        <li>What personal information may be collected.</li>
        <li>How information is processed and used.</li>
        <li>How AI-assisted services may handle submitted content.</li>
        <li>When information may be shared with third parties.</li>
        <li>How information is retained and deleted.</li>
        <li>How users may exercise their privacy rights.</li>
    </ul>
    <p>
        Cyvora processes personal information in accordance with applicable Philippine privacy laws, including Republic Act No. 10173,
        or the Data Privacy Act of 2012. You can review the Privacy Policy through the official Cyvora application or website.
    </p>

    <h2>10. Intellectual Property Rights</h2>
    <p>
        Cyvora and its associated materials, including its software, interface, branding, logos, designs, documentation, and original
        content, may be protected by intellectual property laws. Unless otherwise stated, these materials belong to or are lawfully used
        by the Cyvora operator and relevant rights holders.
    </p>
    <p>You may not:</p>
    <ul>
        <li>Copy or redistribute proprietary application components without authorization.</li>
        <li>Reproduce Cyvora branding in a misleading manner.</li>
        <li>Sell, sublicense, or commercially exploit proprietary components without permission.</li>
        <li>Claim ownership of Cyvora's original software or protected materials.</li>
        <li>Remove applicable copyright or proprietary notices.</li>
    </ul>
    <p>Nothing in these Terms transfers ownership of your personal submissions to Cyvora.</p>

    <h2>11. Service Availability and Modifications</h2>
    <p>Cyvora aims to maintain reliable and accessible Services. However, uninterrupted availability cannot be guaranteed.</p>
    <p>The Services may become temporarily unavailable due to:</p>
    <ul>
        <li>Scheduled maintenance.</li>
        <li>Software updates.</li>
        <li>Infrastructure failures.</li>
        <li>Internet connectivity problems.</li>
        <li>Third-party provider interruptions.</li>
        <li>Security incidents.</li>
        <li>Circumstances beyond our reasonable control.</li>
    </ul>
    <p>
        Cyvora may modify, introduce, suspend, or discontinue features when reasonably necessary for maintenance, security, legal
        compliance, or product development. Where a material change significantly affects users, we will provide reasonable notice
        when practicable and legally required.
    </p>

    <h2>12. Fees and Subscription Features</h2>
    <p>
        Cyvora may offer free and paid features. If paid subscriptions or premium services are introduced, applicable prices, billing
        periods, payment terms, renewal arrangements, cancellation procedures, and refund conditions will be disclosed before purchase.
        Users are responsible for reviewing applicable payment terms before completing a transaction. No payment is required for features
        identified as free.
    </p>

    <h2>13. Disclaimers and Limitation of Liability</h2>
    <h3>13.1 Service Provided on an Available Basis</h3>
    <p>To the extent permitted by applicable law, Cyvora provides its Services on an “as available” basis. We do not guarantee that the Services will always operate without interruption, errors, delays, vulnerabilities, or inaccurate analysis results.</p>
    <h3>13.2 No Guarantee Against Scams</h3>
    <p>Cyvora cannot guarantee protection against all scams, phishing attempts, malicious websites, fraudulent messages, identity theft, or other cyber threats. Users remain responsible for their online activities and security decisions.</p>
    <h3>13.3 Third-Party Services</h3>
    <p>Cyvora may depend on third-party services and information sources. We cannot guarantee the accuracy, availability, or uninterrupted operation of independent third-party systems.</p>
    <h3>13.4 Limitation of Liability</h3>
    <p>
        To the extent permitted by Philippine law, Cyvora and its operator shall not be liable for indirect, incidental, special, or
        consequential damages arising from the use or inability to use the Services. This includes losses resulting from reliance on
        inaccurate automated analysis, third-party service interruptions, or actions taken by users based on information provided by Cyvora.
    </p>
    <p>
        Nothing in these Terms excludes or limits liability where such exclusion or limitation is prohibited by applicable law,
        including liability arising from fraud, willful misconduct, gross negligence, or other legally non-excludable circumstances.
        Nothing in these Terms removes any rights or remedies available to consumers under applicable Philippine law.
    </p>

    <h2>14. Indemnification</h2>
    <p>
        To the extent permitted by applicable law, you agree to be responsible for claims, losses, and reasonable expenses arising
        directly from your unlawful use of Cyvora, violation of these Terms, or infringement of another person's rights. This provision
        does not require you to indemnify Cyvora for losses caused by Cyvora's own unlawful conduct, negligence, or breach of its legal obligations.
    </p>

    <h2>15. Suspension and Termination</h2>
    <p>You may stop using Cyvora at any time. You may also request account deletion through the available application functionality or by contacting our official support email.</p>
    <p>Cyvora may suspend or terminate access when:</p>
    <ul>
        <li>You materially violate these Terms.</li>
        <li>Your account is involved in fraudulent or abusive activities.</li>
        <li>Your use creates a significant security risk.</li>
        <li>Suspension is necessary to comply with applicable law.</li>
        <li>The Services are discontinued.</li>
    </ul>
    <p>Where appropriate and legally permitted, Cyvora will provide notice of suspension or termination.</p>
    <p>
        Termination does not eliminate obligations or rights that arose before termination. Certain provisions, including intellectual
        property, liability limitations, privacy obligations, and dispute resolution, may continue to apply where legally appropriate.
    </p>

    <h2>16. Changes to These Terms</h2>
    <p>Cyvora may update these Terms to reflect changes in its features, technology, security practices, business operations, or legal requirements.</p>
    <p>Material changes will be communicated through reasonable notification methods, such as:</p>
    <ul>
        <li>In-application announcements.</li>
        <li>Website notices.</li>
        <li>Email notifications.</li>
        <li>Updated Terms of Service displayed within the Services.</li>
    </ul>
    <p>
        The revised Terms will indicate the updated effective date. Where legally required, we will obtain additional consent before
        implementing material changes. If you do not agree with revised Terms, you should discontinue using the affected Services.
    </p>

    <h2>17. Governing Law and Dispute Resolution</h2>
    <p>
        These Terms shall be governed by and interpreted in accordance with the laws of the Republic of the Philippines. Any dispute
        arising from or relating to the use of Cyvora should first be addressed through good-faith communication between the user and
        Cyvora. Where a dispute cannot be resolved amicably, it may be submitted to the appropriate courts or authorities in accordance
        with applicable Philippine law and jurisdictional rules. Nothing in this section limits any mandatory consumer rights, remedies,
        or procedures available under Philippine law.
    </p>

    <h2>18. Contact Information</h2>
    <p>For questions, concerns, complaints, or requests regarding these Terms of Service, you may contact Cyvora through the following official communication channel.</p>
    <p><strong>Cyvora</strong></p>
    <ul>
        <li><strong>Organization:</strong> Cyvora</li>
        <li><strong>Country:</strong> Philippines</li>
        <li><strong>Contact Office:</strong> Cyvora Support and Legal Inquiries</li>
        <li><strong>Email:</strong> <a href="mailto:cyvora70@gmail.com">cyvora70@gmail.com</a></li>
        <li><strong>Address:</strong> Victoria Crossing, Tago, Surigao del Sur, Philippines</li>
        <li><strong>Website:</strong> <a href="{{ route('site.home') }}">Official Cyvora website</a></li>
    </ul>
    <p>For privacy-related concerns, you may also contact the Philippine National Privacy Commission.</p>
    <p>
        <strong>National Privacy Commission (NPC)</strong><br>
        Website: <a href="https://privacy.gov.ph/">https://privacy.gov.ph/</a>
    </p>

    <h2>19. Severability</h2>
    <p>
        If any provision of these Terms is determined to be invalid, unlawful, or unenforceable, the remaining provisions shall continue
        to apply to the extent permitted by law. The invalid provision shall be interpreted or modified to the minimum extent necessary
        to make it enforceable where legally permissible.
    </p>

    <h2>20. Entire Agreement</h2>
    <p>
        These Terms, together with the Cyvora Privacy Policy and any additional terms presented for specific features, constitute the
        agreement governing your use of Cyvora. If additional terms apply to a particular feature, those terms will be presented where
        appropriate. In the event of a conflict involving personal information processing, the Privacy Policy and applicable data
        protection laws will govern the relevant privacy matters.
    </p>
    <hr>
    <p><strong>CYVORA</strong></p>
    <p><em>Your Security. Your Privacy. Your Control.</em></p>
    <p><strong>End of Terms of Service</strong></p>
@endsection
