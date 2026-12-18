package com.cyvora.app.core.localization

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.cyvora.app.R

private val localizedStrings = mapOf(
    "DIGITAL SAFETY" to R.string.brand_tagline,
    "Show" to R.string.action_show,
    "Hide" to R.string.action_hide,
    "Refresh" to R.string.action_refresh,
    "Cancel" to R.string.action_cancel,
    "Close" to R.string.action_close,
    "Dismiss" to R.string.action_dismiss,
    "Continue" to R.string.action_continue,
    "Sign out" to R.string.action_sign_out,
    "Done" to R.string.action_done,
    "Back" to R.string.action_back,
    "Home" to R.string.nav_home,
    "Scan" to R.string.nav_scan,
    "Protect" to R.string.nav_protect,
    "Activity" to R.string.nav_activity,
    "Profile" to R.string.nav_profile,
    "Security scan" to R.string.title_security_scan,
    "Protection" to R.string.title_protection,
    "Scan report" to R.string.title_scan_report,
    "Scan history" to R.string.title_scan_history,
    "Full scan" to R.string.title_full_scan,
    "Family protection" to R.string.title_family_protection,
    "Settings" to R.string.title_settings,
    "Intelligence" to R.string.title_intelligence,
    "Security alerts" to R.string.accessibility_security_alerts,
    "A little more clarity. A lot more confidence." to R.string.brand_tagline_confidence,
    "Welcome back" to R.string.auth_welcome_back,
    "Sign in to keep your digital life protected." to R.string.auth_sign_in_subtitle,
    "Backend connection is not configured on this build." to R.string.auth_backend_not_configured,
    "Email address" to R.string.label_email,
    "Password" to R.string.label_password,
    "Remember this device" to R.string.auth_remember_device,
    "Forgot password?" to R.string.auth_forgot_password,
    "Sign in" to R.string.auth_sign_in,
    "Create an account" to R.string.auth_create_account_link,
    "Create account" to R.string.auth_create_account,
    "Create your account" to R.string.auth_create_account_title,
    "Secure your account with Cyvora." to R.string.auth_create_account_subtitle,
    "First name" to R.string.label_first_name,
    "Last name" to R.string.label_last_name,
    "Use at least 12 characters and three of uppercase, lowercase, number, or symbol." to R.string.auth_password_requirements,
    "Confirm password" to R.string.auth_confirm_password,
    "I accept the " to R.string.auth_accept_prefix,
    "I agree to the " to R.string.auth_agree_prefix,
    "Terms of Service" to R.string.auth_terms,
    "Privacy Policy" to R.string.auth_privacy_policy,
    "Signup is unavailable until the official policy URLs and versions are configured." to R.string.auth_signup_unavailable,
    "DEBUG TEST MODE: Sign-up skips Terms and Privacy consent. Accounts are created in this build's configured Supabase project; do not use for production." to R.string.auth_signup_debug_policy_bypass,
    "Already have an account? Sign in" to R.string.auth_already_have_account,
    "Reset your password" to R.string.auth_reset_password_title,
    "We’ll send recovery instructions to your email." to R.string.auth_reset_password_subtitle,
    "Send recovery email" to R.string.auth_send_recovery_email,
    "Back to sign in" to R.string.auth_back_to_sign_in,
    "Verify it’s you" to R.string.auth_verify_identity_title,
    "Enter the six-digit code from your verified factor." to R.string.auth_verify_identity_subtitle,
    "Authenticator code" to R.string.auth_authenticator_code,
    "Verify" to R.string.auth_verify,
    "Cancel and return to sign in" to R.string.auth_cancel_return_sign_in,
    "Verify your email" to R.string.auth_check_email_title,
    "Enter the six-digit code sent to your email to activate your account." to R.string.auth_check_email_subtitle,
    "Verify email" to R.string.auth_verify_email,
    "Resend code" to R.string.auth_resend_signup_code,
    "Check your email for the six-digit verification code." to R.string.notice_check_email,
    "Check your email for the six-digit verification code. Consent will be recorded after sign-in." to R.string.notice_check_email_consent,
    "A new verification code was sent to your email." to R.string.notice_signup_otp_resent,
    "Choose a new password" to R.string.auth_new_password_title,
    "Use a strong password you have not used before." to R.string.auth_new_password_subtitle,
    "New password" to R.string.auth_new_password,
    "Confirm new password" to R.string.auth_confirm_new_password,
    "Update password" to R.string.auth_update_password,
    "Privacy and terms" to R.string.auth_privacy_terms_title,
    "Review and confirm the policies for your account." to R.string.auth_privacy_terms_subtitle,
    "Legal policy URLs and versions are not configured. Contact the app administrator." to R.string.auth_legal_not_configured,
    "Your session could not be restored. Please sign in again." to R.string.error_session_restore,
    "Enter your password." to R.string.error_enter_password,
    "Add the Laravel API URL or Supabase credentials to android/local.properties." to R.string.error_configure_backend,
    "Passwords do not match." to R.string.error_password_mismatch,
    "Accept the Terms of Service and Privacy Policy to continue." to R.string.error_accept_terms_privacy,
    "Configure the official Terms and Privacy URLs and policy versions before signup." to R.string.error_configure_policy_urls,
    "Add the Supabase URL and public key to android/local.properties." to R.string.error_supabase_config,
    "Check your email to verify your account." to R.string.notice_check_email,
    "Check your email to verify your account. Consent will be recorded after sign-in." to R.string.notice_check_email_consent,
    "Sign in again to continue with MFA." to R.string.error_sign_in_for_mfa,
    "Enter the six-digit authenticator code." to R.string.error_enter_authenticator_code,
    "Enter the six-digit code from your email." to R.string.error_signup_otp,
    "Sign up again to request a new verification code." to R.string.error_signup_otp_session,
    "If an account exists for that address, recovery instructions have been sent." to R.string.notice_recovery_sent,
    "Password updated. Sign in with your new password." to R.string.notice_password_updated,
    "Accept both policies to continue." to R.string.error_accept_policies,
    "Legal policy URLs and versions are not configured." to R.string.error_legal_not_configured,
    "Profile updated." to R.string.notice_profile_updated,
    "You have been signed out." to R.string.notice_signed_out,
    "Link could not be completed. Sign in after confirming your email." to R.string.error_link_not_completed,
    "This account is not active. Contact Cyvora support." to R.string.error_inactive_account,
    "Account status could not be verified." to R.string.error_account_status,
    "Account status could not be verified. Please try again later." to R.string.error_account_status_retry,
    "The request could not be completed. Check your connection and account details." to R.string.error_request_failed,
    "Enter a valid email address." to R.string.error_valid_email,
    "Use at least 12 characters." to R.string.error_password_minimum,
    "Use at least three of uppercase, lowercase, number, or symbol." to R.string.error_password_complexity,
    "Enter a name of 1 to 80 characters." to R.string.error_name_length,
    "Enter an HTTP or HTTPS URL without embedded credentials." to R.string.error_url_invalid,
    "YOUR SECURITY AT A GLANCE" to R.string.dashboard_eyebrow,
    "Loading your security overview..." to R.string.dashboard_loading,
    "Try again" to R.string.action_try_again,
    "Shared announcements and settings are temporarily unavailable." to R.string.dashboard_announcements_unavailable,
    "PROTECTION SNAPSHOT" to R.string.dashboard_protection_snapshot,
    "Ready for your first scan" to R.string.dashboard_first_scan,
    "No high-risk signals" to R.string.dashboard_no_high_risk,
    "Review recommended" to R.string.dashboard_review_recommended,
    "Review scan results" to R.string.dashboard_review_results,
    "Analyze a message or website to establish your first security score." to R.string.dashboard_first_scan_description,
    "Recent analyses" to R.string.dashboard_recent_analyses,
    "Unread alerts" to R.string.dashboard_unread_alerts,
    "High priority" to R.string.dashboard_high_priority,
    "Not yet run" to R.string.dashboard_not_yet_run,
    "Cyvora checks messages and links; it does not scan device files or system settings." to R.string.dashboard_scope_notice,
    "Quick actions" to R.string.dashboard_quick_actions,
    "Quick scan" to R.string.scan_quick,
    "Check a message" to R.string.dashboard_check_message,
    "Review in depth" to R.string.dashboard_review_in_depth,
    "Family" to R.string.dashboard_family,
    "Manage circle" to R.string.dashboard_manage_circle,
    "Analyze suspicious content" to R.string.dashboard_analyze_suspicious,
    "Recent scans" to R.string.dashboard_recent_scans,
    "History" to R.string.dashboard_history,
    "No recent scans yet. Run a quick scan to check a message or website." to R.string.dashboard_no_scans,
    "Start a scan" to R.string.dashboard_start_scan,
    "No security alerts are available." to R.string.dashboard_no_alerts,
    "View all" to R.string.dashboard_view_all,
    "Open notification center" to R.string.dashboard_open_notifications,
    "SCORE" to R.string.dashboard_score,
    "Manage the family features supported by the backend." to R.string.family_subtitle,
    "Privacy first. Family sharing follows your account permissions; location monitoring is not available." to R.string.family_privacy_notice,
    "Loading family data…" to R.string.family_loading,
    "Start your family circle" to R.string.family_start,
    "Create a group to share the protection details your account allows." to R.string.family_start_description,
    "Family name" to R.string.family_name,
    "Create family" to R.string.family_create,
    "Accept an invitation" to R.string.family_accept_invitation,
    "64-character invitation code" to R.string.family_invitation_code_hint,
    "Accept invitation" to R.string.family_accept,
    "Your circle" to R.string.family_circle,
    "Family member" to R.string.family_member,
    "Remove member" to R.string.family_remove_member,
    "Pending invitations" to R.string.family_pending_invitations,
    "No pending invitations." to R.string.family_no_invitations,
    "Revoke invitation" to R.string.family_revoke_invitation,
    "Invite a member" to R.string.family_invite_member,
    "Member email" to R.string.family_member_email,
    "Create invitation" to R.string.family_create_invitation,
    "Email delivery is disabled by the backend. The invitation code must be shared securely." to R.string.family_invitation_delivery_notice,
    "Refresh family" to R.string.family_refresh,
    "Invitation code" to R.string.family_invitation_code,
    "Copy code" to R.string.family_copy_code,
    "Family data is returned only for the signed-in membership." to R.string.family_data_notice,
    "On" to R.string.family_on,
    "Off" to R.string.family_off,
    "member" to R.string.family_member_role,
    "Enter a family name of 1 to 80 characters." to R.string.error_family_name,
    "Enter a family name of 1 to 80 characters." to R.string.error_family_name,
    "Family created." to R.string.notice_family_created,
    "The backend does not send invitation email. Share this code securely." to R.string.notice_invitation_email_disabled,
    "Enter a valid 64-character invitation code." to R.string.error_invitation_code,
    "Invitation accepted." to R.string.notice_invitation_accepted,
    "Family member removed." to R.string.notice_family_member_removed,
    "Invitation revoked." to R.string.notice_invitation_revoked,
    "Family information could not be loaded." to R.string.error_family_load,
    "The family request could not be completed." to R.string.error_family_request,
    "Check suspicious messages and links with Cyvora’s analysis service." to R.string.scanner_subtitle,
    "In-depth content analysis" to R.string.scanner_in_depth,
    "Message and link check" to R.string.scanner_message_link_check,
    "Cyvora analyzes submitted content; it does not scan device files or system settings." to R.string.scanner_scope_notice,
    "Choose your scan" to R.string.scanner_choose,
    "Message" to R.string.scan_message,
    "URL" to R.string.scan_url,
    "Website URL" to R.string.scanner_website_url,
    "Paste a suspicious message" to R.string.scanner_message_hint,
    "Paste from clipboard" to R.string.scanner_paste_clipboard,
    "Optional AI analysis" to R.string.scanner_optional_ai,
    "Depends on server-side provider availability." to R.string.scanner_ai_provider_notice,
    "Text recognition runs on this device. The image is not uploaded; when you tap Scan, extracted text is sent to Cyvora. If optional AI is enabled, minimized text may also be sent to configured AI providers. Image-only visual details are not analyzed." to R.string.scanner_manual_photo_privacy,
    "The content is sent to Cyvora only when you tap Scan. Optional AI analysis may share minimized text with configured providers." to R.string.scanner_manual_content_privacy,
    "Enabled by default: minimized scan text may be shared with configured AI providers for an explanation. Turn this off to use deterministic analysis only. Never include passwords, one-time codes, or payment details." to R.string.scanner_manual_ai_notice,
    "Full analyses are queued in the background. You can refresh or cancel a job while it is pending." to R.string.scanner_queue_notice,
    "This local demo uses rules-based analysis only. AI checks and queued full scans require the cloud backend." to R.string.scanner_local_demo_notice,
    "Queue full analysis" to R.string.scanner_queue_full_analysis,
    "Analyze safely" to R.string.scanner_analyze_safely,
    "Submitting your analysis securely…" to R.string.scanner_submitting,
    "Analyzing the submitted content…" to R.string.scanner_analyzing,
    "Result details unavailable" to R.string.scanner_result_unavailable,
    "View saved result" to R.string.scanner_view_saved_result,
    "Recent full scans" to R.string.scanner_recent_full_scans,
    "No locally tracked queued jobs." to R.string.scanner_no_jobs,
    "Open result" to R.string.scanner_open_result,
    "Open scan history" to R.string.scanner_open_history,
    "Your recent message and URL analyses." to R.string.scanner_history_subtitle,
    "Search activity" to R.string.scanner_search_activity,
    "All" to R.string.scanner_all,
    "No scan records are available yet." to R.string.scanner_no_records,
    "No activity matches your search." to R.string.scanner_no_search_results,
    "Assessment fields returned by the existing analysis backend." to R.string.scanner_report_subtitle,
    "Open a scan from history to view its report." to R.string.scanner_report_open_history,
    "Indicators" to R.string.scanner_indicators,
    "Recommended actions" to R.string.scanner_recommended_actions,
    "Scan history could not be loaded." to R.string.error_scan_history_load,
    "The scan request could not be completed. Try again later." to R.string.error_scan_request,
    "Alerts returned for your signed-in account." to R.string.alerts_subtitle,
    "No alerts are available." to R.string.alerts_empty,
    "New · Tap to review" to R.string.alerts_new,
    "Read" to R.string.alerts_read,
    "Security alert" to R.string.alerts_detail_title,
    "Alerts could not be loaded." to R.string.error_alerts_load,
    "Alert could not be marked as read." to R.string.error_alert_mark_read,
    "Your profile" to R.string.profile_title,
    "Your account and security at a glance." to R.string.profile_subtitle,
    "Cyvora member" to R.string.profile_member_fallback,
    "Account email unavailable" to R.string.profile_email_unavailable,
    "Profile photo" to R.string.profile_photo,
    "Change photo" to R.string.profile_change_photo,
    "Photo storage requires a connected cloud account." to R.string.profile_photo_cloud_notice,
    "Account security" to R.string.profile_security,
    "Account status" to R.string.profile_account_status,
    "Unavailable" to R.string.profile_unavailable,
    "Multi-factor authentication" to R.string.profile_mfa,
    "Enabled" to R.string.profile_enabled,
    "Not enabled" to R.string.profile_not_enabled,
    "Security information for your signed-in account." to R.string.profile_security_notice,
    "Account settings" to R.string.profile_settings,
    "Control local appearance and backend-supported privacy preferences." to R.string.settings_subtitle,
    "Language" to R.string.settings_language_section,
    "App language" to R.string.settings_app_language,
    "Choose a language" to R.string.settings_choose_language,
    "System default" to R.string.settings_system_default,
    "Appearance" to R.string.settings_appearance,
    "Dark theme" to R.string.settings_dark_theme,
    "Choose a comfortable look for this device." to R.string.settings_dark_theme_description,
    "Privacy and sharing" to R.string.settings_privacy_sharing,
    "Share protection status" to R.string.settings_share_protection,
    "Family visibility setting from your account." to R.string.settings_family_visibility,
    "Share scan results" to R.string.settings_share_scans,
    "Share security alerts" to R.string.settings_share_alerts,
    "Family activity notifications" to R.string.settings_family_notifications,
    "Stored in your account preferences." to R.string.settings_stored_preferences,
    "Push notifications" to R.string.settings_push_notifications,
    "Receive security alerts and scan-completion notices on this device." to R.string.settings_push_description,
    "Allow notifications to receive security alerts." to R.string.settings_push_permission,
    "Push notifications require a hosted cloud account." to R.string.settings_push_cloud_required,
    "Remote session/device management is not exposed by the current end-user API." to R.string.settings_device_management_notice,
    "Privacy preferences could not be loaded." to R.string.error_settings_load,
    "The preference could not be updated." to R.string.error_settings_update,
    "Dashboard data could not be loaded. Pull to refresh or try again." to R.string.error_dashboard_load,
)

@Composable
fun CyvoraText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    MaterialText(
        text = localizedText(text),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

@Composable
private fun localizedText(text: String): String {
    val resource = localizedStrings[text]
    if (resource != null) return stringResource(resource)

    Regex("^Welcome, (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.dashboard_welcome_name, it.groupValues[1])
    }
    Regex("^Score is based on your latest (\\d+) message and URL scans\\.$")
        .matchEntire(text)?.let {
            return stringResource(
                R.string.dashboard_score_explanation,
                it.groupValues[1].toInt(),
            )
        }
    Regex("^Enter valid scan content of at most (\\d+) characters\\.$")
        .matchEntire(text)?.let {
            return stringResource(R.string.error_scan_content_length, it.groupValues[1].toInt())
        }
    Regex("^Role: (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.family_role_format, localizedToken(it.groupValues[1]))
    }
    Regex("^Expires (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.family_expires_format, it.groupValues[1])
    }
    Regex("^Confidence: (\\d+)%$").matchEntire(text)?.let {
        return stringResource(R.string.scanner_confidence_format, it.groupValues[1].toInt())
    }
    Regex("^Analyzed: (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.scanner_analyzed_format, it.groupValues[1])
    }
    Regex("^Scan reference: (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.scanner_reference_format, it.groupValues[1])
    }
    Regex("^Job (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.scanner_job_format, it.groupValues[1])
    }
    Regex("^Severity: (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.alerts_severity_format, localizedToken(it.groupValues[1]))
    }
    Regex("^Type: (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.alerts_type_format, localizedToken(it.groupValues[1]))
    }
    Regex("^Created: (.+)$").matchEntire(text)?.let {
        return stringResource(R.string.alerts_created_format, it.groupValues[1])
    }
    if (text.startsWith("Last analysis · ")) {
        return stringResource(
            R.string.dashboard_last_analysis,
            text.removePrefix("Last analysis · "),
        )
    }
    if (text.startsWith("Your role · ")) {
        return stringResource(
            R.string.family_your_role_format,
            localizedToken(text.removePrefix("Your role · ")),
        )
    }
    if (text.startsWith("Report sharing · ")) {
        return stringResource(
            R.string.family_report_sharing_format,
            localizedToken(text.removePrefix("Report sharing · ")),
        )
    }

    val segments = text.split(" · ")
    if (segments.size == 2) {
        val first = localizedToken(segments[0])
        return if (segments[0] == "Last analysis") {
            stringResource(R.string.dashboard_last_analysis, segments[1])
        } else {
            stringResource(
                R.string.scanner_scan_type_date_format,
                first,
                localizedToken(segments[1]),
            )
        }
    }
    if (segments.size == 3) {
        return stringResource(
            R.string.dashboard_alert_summary_format,
            localizedToken(segments[0]),
            localizedToken(segments[1]),
            segments[2],
        )
    }
    return localizedToken(text)
}

@Composable
private fun localizedToken(value: String): String {
    val token = value.trim().lowercase().removeSuffix("_member")
    val resource = when (token) {
        "message" -> R.string.scan_message
        "url" -> R.string.scan_url
        "quick scan" -> R.string.scan_quick
        "full scan" -> R.string.scan_full
        "on" -> R.string.family_on
        "off" -> R.string.family_off
        "member" -> R.string.family_member_role
        "read" -> R.string.alerts_read
        "safe" -> R.string.status_safe
        "suspicious" -> R.string.status_suspicious
        "dangerous" -> R.string.status_dangerous
        "critical" -> R.string.status_critical
        "high" -> R.string.status_high
        "medium" -> R.string.status_medium
        "low" -> R.string.status_low
        "warning" -> R.string.status_warning
        "informational" -> R.string.status_informational
        "unread" -> R.string.status_unread
        "queued" -> R.string.status_queued
        "pending" -> R.string.status_pending
        "completed", "complete" -> R.string.status_completed
        "failed" -> R.string.status_failed
        "active" -> R.string.status_active
        "inactive" -> R.string.status_inactive
        "owner" -> R.string.role_owner
        "guardian" -> R.string.role_guardian
        "adult" -> R.string.role_adult
        "child" -> R.string.role_child
        else -> null
    }
    return resource?.let { stringResource(it) } ?: value
}
