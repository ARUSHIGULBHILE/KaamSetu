import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:material_ui/material_ui.dart' show GlobalMaterialLocalizations;
import 'package:intl/intl.dart' as intl;

import 'app_localizations_en.dart';
import 'app_localizations_mr.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'l10n/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
    : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations? of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations);
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegates.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
        delegate,
        ...GlobalMaterialLocalizations.delegates,
      ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[
    Locale('en'),
    Locale('mr'),
  ];

  /// No description provided for @common_retry.
  ///
  /// In en, this message translates to:
  /// **'Retry'**
  String get common_retry;

  /// No description provided for @common_no_network.
  ///
  /// In en, this message translates to:
  /// **'No internet connection'**
  String get common_no_network;

  /// No description provided for @common_server_waking.
  ///
  /// In en, this message translates to:
  /// **'Server is waking up, please wait'**
  String get common_server_waking;

  /// No description provided for @common_something_wrong.
  ///
  /// In en, this message translates to:
  /// **'Something went wrong'**
  String get common_something_wrong;

  /// No description provided for @auth_login.
  ///
  /// In en, this message translates to:
  /// **'Login'**
  String get auth_login;

  /// No description provided for @auth_phone.
  ///
  /// In en, this message translates to:
  /// **'Mobile number'**
  String get auth_phone;

  /// No description provided for @auth_password.
  ///
  /// In en, this message translates to:
  /// **'Password'**
  String get auth_password;

  /// No description provided for @auth_phone_invalid.
  ///
  /// In en, this message translates to:
  /// **'Enter a valid 10 digit number'**
  String get auth_phone_invalid;

  /// No description provided for @auth_required.
  ///
  /// In en, this message translates to:
  /// **'This is required'**
  String get auth_required;

  /// No description provided for @auth_wrong_credentials.
  ///
  /// In en, this message translates to:
  /// **'Wrong number or password'**
  String get auth_wrong_credentials;

  /// No description provided for @auth_blocked.
  ///
  /// In en, this message translates to:
  /// **'This account is blocked'**
  String get auth_blocked;

  /// No description provided for @auth_register.
  ///
  /// In en, this message translates to:
  /// **'New account'**
  String get auth_register;

  /// No description provided for @worker_jobs.
  ///
  /// In en, this message translates to:
  /// **'Jobs'**
  String get worker_jobs;

  /// No description provided for @worker_filter.
  ///
  /// In en, this message translates to:
  /// **'Filter'**
  String get worker_filter;

  /// No description provided for @worker_my_applications.
  ///
  /// In en, this message translates to:
  /// **'My applications'**
  String get worker_my_applications;

  /// No description provided for @worker_no_jobs.
  ///
  /// In en, this message translates to:
  /// **'No jobs right now'**
  String get worker_no_jobs;

  /// No description provided for @worker_apply.
  ///
  /// In en, this message translates to:
  /// **'Apply'**
  String get worker_apply;

  /// No description provided for @worker_applied.
  ///
  /// In en, this message translates to:
  /// **'Application sent'**
  String get worker_applied;

  /// No description provided for @worker_already_applied.
  ///
  /// In en, this message translates to:
  /// **'You already applied'**
  String get worker_already_applied;

  /// No description provided for @worker_job_full.
  ///
  /// In en, this message translates to:
  /// **'All places are filled'**
  String get worker_job_full;

  /// No description provided for @worker_job_closed.
  ///
  /// In en, this message translates to:
  /// **'This job is no longer open'**
  String get worker_job_closed;

  /// No description provided for @worker_per_day.
  ///
  /// In en, this message translates to:
  /// **'per day'**
  String get worker_per_day;

  /// No description provided for @worker_fixed.
  ///
  /// In en, this message translates to:
  /// **'fixed'**
  String get worker_fixed;

  /// No description provided for @worker_withdraw.
  ///
  /// In en, this message translates to:
  /// **'Withdraw'**
  String get worker_withdraw;

  /// No description provided for @worker_call.
  ///
  /// In en, this message translates to:
  /// **'Call'**
  String get worker_call;

  /// No description provided for @status_pending.
  ///
  /// In en, this message translates to:
  /// **'Waiting'**
  String get status_pending;

  /// No description provided for @status_accepted.
  ///
  /// In en, this message translates to:
  /// **'Accepted'**
  String get status_accepted;

  /// No description provided for @status_rejected.
  ///
  /// In en, this message translates to:
  /// **'Rejected'**
  String get status_rejected;

  /// No description provided for @status_withdrawn.
  ///
  /// In en, this message translates to:
  /// **'Withdrawn'**
  String get status_withdrawn;

  /// No description provided for @cat_farm_labour.
  ///
  /// In en, this message translates to:
  /// **'Farm labour'**
  String get cat_farm_labour;

  /// No description provided for @cat_harvesting.
  ///
  /// In en, this message translates to:
  /// **'Harvesting'**
  String get cat_harvesting;

  /// No description provided for @cat_tractor_machinery.
  ///
  /// In en, this message translates to:
  /// **'Tractor / machinery'**
  String get cat_tractor_machinery;

  /// No description provided for @cat_irrigation.
  ///
  /// In en, this message translates to:
  /// **'Irrigation'**
  String get cat_irrigation;

  /// No description provided for @cat_domestic_help.
  ///
  /// In en, this message translates to:
  /// **'Domestic help'**
  String get cat_domestic_help;

  /// No description provided for @cat_construction.
  ///
  /// In en, this message translates to:
  /// **'Construction'**
  String get cat_construction;

  /// No description provided for @cat_other.
  ///
  /// In en, this message translates to:
  /// **'Other'**
  String get cat_other;

  /// No description provided for @app_tagline.
  ///
  /// In en, this message translates to:
  /// **'Find work. Find workers.'**
  String get app_tagline;

  /// No description provided for @auth_welcome.
  ///
  /// In en, this message translates to:
  /// **'Welcome to KaamSetu'**
  String get auth_welcome;

  /// No description provided for @common_all.
  ///
  /// In en, this message translates to:
  /// **'All'**
  String get common_all;

  /// No description provided for @worker_search.
  ///
  /// In en, this message translates to:
  /// **'Search jobs'**
  String get worker_search;

  /// No description provided for @worker_hello.
  ///
  /// In en, this message translates to:
  /// **'Hello'**
  String get worker_hello;

  /// No description provided for @auth_create_account.
  ///
  /// In en, this message translates to:
  /// **'Create account'**
  String get auth_create_account;

  /// No description provided for @auth_register_button.
  ///
  /// In en, this message translates to:
  /// **'Register'**
  String get auth_register_button;

  /// No description provided for @auth_name.
  ///
  /// In en, this message translates to:
  /// **'Full name'**
  String get auth_name;

  /// No description provided for @auth_role.
  ///
  /// In en, this message translates to:
  /// **'I am a'**
  String get auth_role;

  /// No description provided for @auth_role_worker.
  ///
  /// In en, this message translates to:
  /// **'Worker'**
  String get auth_role_worker;

  /// No description provided for @auth_role_employer.
  ///
  /// In en, this message translates to:
  /// **'Employer'**
  String get auth_role_employer;

  /// No description provided for @auth_district.
  ///
  /// In en, this message translates to:
  /// **'District'**
  String get auth_district;

  /// No description provided for @auth_taluka.
  ///
  /// In en, this message translates to:
  /// **'Taluka'**
  String get auth_taluka;

  /// No description provided for @auth_village.
  ///
  /// In en, this message translates to:
  /// **'Village'**
  String get auth_village;

  /// No description provided for @auth_invite.
  ///
  /// In en, this message translates to:
  /// **'Invite code'**
  String get auth_invite;

  /// No description provided for @auth_consent.
  ///
  /// In en, this message translates to:
  /// **'I agree to the terms and privacy policy'**
  String get auth_consent;

  /// No description provided for @auth_age.
  ///
  /// In en, this message translates to:
  /// **'I confirm that I am 18 years or older'**
  String get auth_age;

  /// No description provided for @auth_phone_taken.
  ///
  /// In en, this message translates to:
  /// **'This number is already registered'**
  String get auth_phone_taken;

  /// No description provided for @auth_invite_invalid.
  ///
  /// In en, this message translates to:
  /// **'Invite code is not valid'**
  String get auth_invite_invalid;

  /// No description provided for @auth_consent_required.
  ///
  /// In en, this message translates to:
  /// **'Please accept the terms and confirm your age'**
  String get auth_consent_required;

  /// No description provided for @auth_have_account.
  ///
  /// In en, this message translates to:
  /// **'Already have an account? Login'**
  String get auth_have_account;

  /// No description provided for @profile_title.
  ///
  /// In en, this message translates to:
  /// **'My profile'**
  String get profile_title;

  /// No description provided for @profile_skills.
  ///
  /// In en, this message translates to:
  /// **'My skills'**
  String get profile_skills;

  /// No description provided for @profile_expected_wage.
  ///
  /// In en, this message translates to:
  /// **'Expected wage per day (₹)'**
  String get profile_expected_wage;

  /// No description provided for @profile_available.
  ///
  /// In en, this message translates to:
  /// **'Available for work'**
  String get profile_available;

  /// No description provided for @profile_save.
  ///
  /// In en, this message translates to:
  /// **'Save'**
  String get profile_save;

  /// No description provided for @profile_saved.
  ///
  /// In en, this message translates to:
  /// **'Profile saved'**
  String get profile_saved;

  /// No description provided for @profile_rating.
  ///
  /// In en, this message translates to:
  /// **'Rating'**
  String get profile_rating;

  /// No description provided for @filter_title.
  ///
  /// In en, this message translates to:
  /// **'Filter jobs'**
  String get filter_title;

  /// No description provided for @filter_district.
  ///
  /// In en, this message translates to:
  /// **'District'**
  String get filter_district;

  /// No description provided for @filter_taluka.
  ///
  /// In en, this message translates to:
  /// **'Taluka'**
  String get filter_taluka;

  /// No description provided for @filter_min_wage.
  ///
  /// In en, this message translates to:
  /// **'Minimum wage (₹)'**
  String get filter_min_wage;

  /// No description provided for @filter_date.
  ///
  /// In en, this message translates to:
  /// **'Work date (from)'**
  String get filter_date;

  /// No description provided for @filter_apply.
  ///
  /// In en, this message translates to:
  /// **'Show jobs'**
  String get filter_apply;

  /// No description provided for @filter_clear.
  ///
  /// In en, this message translates to:
  /// **'Clear'**
  String get filter_clear;

  /// No description provided for @cat_farming.
  ///
  /// In en, this message translates to:
  /// **'Farming'**
  String get cat_farming;

  /// No description provided for @cat_sowing.
  ///
  /// In en, this message translates to:
  /// **'Sowing'**
  String get cat_sowing;

  /// No description provided for @cat_weeding.
  ///
  /// In en, this message translates to:
  /// **'Weeding'**
  String get cat_weeding;

  /// No description provided for @cat_plowing.
  ///
  /// In en, this message translates to:
  /// **'Plowing'**
  String get cat_plowing;

  /// No description provided for @cat_planting.
  ///
  /// In en, this message translates to:
  /// **'Planting'**
  String get cat_planting;

  /// No description provided for @cat_spraying.
  ///
  /// In en, this message translates to:
  /// **'Spraying'**
  String get cat_spraying;

  /// No description provided for @cat_livestock.
  ///
  /// In en, this message translates to:
  /// **'Livestock'**
  String get cat_livestock;

  /// No description provided for @cat_packing.
  ///
  /// In en, this message translates to:
  /// **'Packing'**
  String get cat_packing;

  /// No description provided for @cat_transport.
  ///
  /// In en, this message translates to:
  /// **'Transport'**
  String get cat_transport;

  /// No description provided for @employer_home_title.
  ///
  /// In en, this message translates to:
  /// **'My jobs'**
  String get employer_home_title;

  /// No description provided for @employer_post_job.
  ///
  /// In en, this message translates to:
  /// **'Post a job'**
  String get employer_post_job;

  /// No description provided for @employer_no_jobs.
  ///
  /// In en, this message translates to:
  /// **'You have not posted any jobs yet'**
  String get employer_no_jobs;

  /// No description provided for @employer_step1.
  ///
  /// In en, this message translates to:
  /// **'Job information'**
  String get employer_step1;

  /// No description provided for @employer_step2.
  ///
  /// In en, this message translates to:
  /// **'Check your job post'**
  String get employer_step2;

  /// No description provided for @employer_job_title.
  ///
  /// In en, this message translates to:
  /// **'Job title'**
  String get employer_job_title;

  /// No description provided for @employer_description.
  ///
  /// In en, this message translates to:
  /// **'Description'**
  String get employer_description;

  /// No description provided for @employer_category.
  ///
  /// In en, this message translates to:
  /// **'Category'**
  String get employer_category;

  /// No description provided for @employer_wage.
  ///
  /// In en, this message translates to:
  /// **'Wage (₹)'**
  String get employer_wage;

  /// No description provided for @employer_workers.
  ///
  /// In en, this message translates to:
  /// **'Workers needed'**
  String get employer_workers;

  /// No description provided for @employer_date.
  ///
  /// In en, this message translates to:
  /// **'Work date'**
  String get employer_date;

  /// No description provided for @employer_review.
  ///
  /// In en, this message translates to:
  /// **'Review job post'**
  String get employer_review;

  /// No description provided for @employer_edit.
  ///
  /// In en, this message translates to:
  /// **'Edit details'**
  String get employer_edit;

  /// No description provided for @employer_publish.
  ///
  /// In en, this message translates to:
  /// **'Publish job'**
  String get employer_publish;

  /// No description provided for @employer_published.
  ///
  /// In en, this message translates to:
  /// **'Job published'**
  String get employer_published;

  /// No description provided for @employer_cancel_job.
  ///
  /// In en, this message translates to:
  /// **'Cancel job'**
  String get employer_cancel_job;

  /// No description provided for @employer_cancelled.
  ///
  /// In en, this message translates to:
  /// **'Job cancelled'**
  String get employer_cancelled;

  /// No description provided for @employer_cancel_confirm.
  ///
  /// In en, this message translates to:
  /// **'Do you want to cancel this job?'**
  String get employer_cancel_confirm;

  /// No description provided for @common_yes.
  ///
  /// In en, this message translates to:
  /// **'Yes'**
  String get common_yes;

  /// No description provided for @common_no.
  ///
  /// In en, this message translates to:
  /// **'No'**
  String get common_no;

  /// No description provided for @job_status_open.
  ///
  /// In en, this message translates to:
  /// **'Open'**
  String get job_status_open;

  /// No description provided for @job_status_assigned.
  ///
  /// In en, this message translates to:
  /// **'Assigned'**
  String get job_status_assigned;

  /// No description provided for @job_status_completed.
  ///
  /// In en, this message translates to:
  /// **'Completed'**
  String get job_status_completed;

  /// No description provided for @job_status_cancelled.
  ///
  /// In en, this message translates to:
  /// **'Cancelled'**
  String get job_status_cancelled;

  /// No description provided for @employer_applicants.
  ///
  /// In en, this message translates to:
  /// **'Applicants'**
  String get employer_applicants;

  /// No description provided for @applicants_none.
  ///
  /// In en, this message translates to:
  /// **'No applications yet'**
  String get applicants_none;

  /// No description provided for @applicants_accept.
  ///
  /// In en, this message translates to:
  /// **'Accept'**
  String get applicants_accept;

  /// No description provided for @applicants_decline.
  ///
  /// In en, this message translates to:
  /// **'Decline'**
  String get applicants_decline;

  /// No description provided for @applicants_job_full.
  ///
  /// In en, this message translates to:
  /// **'All places are filled'**
  String get applicants_job_full;

  /// No description provided for @employer_complete.
  ///
  /// In en, this message translates to:
  /// **'Mark job complete'**
  String get employer_complete;

  /// No description provided for @employer_completed.
  ///
  /// In en, this message translates to:
  /// **'Job marked complete'**
  String get employer_completed;

  /// No description provided for @employer_complete_confirm.
  ///
  /// In en, this message translates to:
  /// **'Mark this job as complete?'**
  String get employer_complete_confirm;

  /// No description provided for @employer_complete_invalid.
  ///
  /// In en, this message translates to:
  /// **'Accept at least one worker first'**
  String get employer_complete_invalid;

  /// No description provided for @account_settings.
  ///
  /// In en, this message translates to:
  /// **'Account'**
  String get account_settings;

  /// No description provided for @account_change_password.
  ///
  /// In en, this message translates to:
  /// **'Change password'**
  String get account_change_password;

  /// No description provided for @account_old_password.
  ///
  /// In en, this message translates to:
  /// **'Current password'**
  String get account_old_password;

  /// No description provided for @account_new_password.
  ///
  /// In en, this message translates to:
  /// **'New password'**
  String get account_new_password;

  /// No description provided for @account_confirm_password.
  ///
  /// In en, this message translates to:
  /// **'Confirm new password'**
  String get account_confirm_password;

  /// No description provided for @account_password_short.
  ///
  /// In en, this message translates to:
  /// **'Use at least 8 characters'**
  String get account_password_short;

  /// No description provided for @account_password_mismatch.
  ///
  /// In en, this message translates to:
  /// **'Passwords do not match'**
  String get account_password_mismatch;

  /// No description provided for @account_password_changed.
  ///
  /// In en, this message translates to:
  /// **'Password changed'**
  String get account_password_changed;

  /// No description provided for @account_wrong_old.
  ///
  /// In en, this message translates to:
  /// **'Current password is wrong'**
  String get account_wrong_old;

  /// No description provided for @account_delete.
  ///
  /// In en, this message translates to:
  /// **'Delete my account'**
  String get account_delete;

  /// No description provided for @account_delete_confirm.
  ///
  /// In en, this message translates to:
  /// **'This will remove your account and sign you out. This cannot be undone.'**
  String get account_delete_confirm;

  /// No description provided for @account_deleted.
  ///
  /// In en, this message translates to:
  /// **'Account deleted'**
  String get account_deleted;

  /// No description provided for @account_must_change.
  ///
  /// In en, this message translates to:
  /// **'Please set a new password to continue'**
  String get account_must_change;

  /// No description provided for @help_title.
  ///
  /// In en, this message translates to:
  /// **'Help'**
  String get help_title;

  /// No description provided for @help_call_support.
  ///
  /// In en, this message translates to:
  /// **'Call support'**
  String get help_call_support;

  /// No description provided for @help_faq_apply_q.
  ///
  /// In en, this message translates to:
  /// **'How do I apply for a job?'**
  String get help_faq_apply_q;

  /// No description provided for @help_faq_apply_a.
  ///
  /// In en, this message translates to:
  /// **'Open a job and tap Apply. The employer will accept or decline.'**
  String get help_faq_apply_a;

  /// No description provided for @help_faq_phone_q.
  ///
  /// In en, this message translates to:
  /// **'When do I see the phone number?'**
  String get help_faq_phone_q;

  /// No description provided for @help_faq_phone_a.
  ///
  /// In en, this message translates to:
  /// **'Only after the employer accepts your application. This protects everyone\'s privacy.'**
  String get help_faq_phone_a;

  /// No description provided for @help_faq_pay_q.
  ///
  /// In en, this message translates to:
  /// **'How is payment done?'**
  String get help_faq_pay_q;

  /// No description provided for @help_faq_pay_a.
  ///
  /// In en, this message translates to:
  /// **'Payment is settled directly between you and the employer, outside the app.'**
  String get help_faq_pay_a;

  /// No description provided for @help_faq_report_q.
  ///
  /// In en, this message translates to:
  /// **'How do I report a problem?'**
  String get help_faq_report_q;

  /// No description provided for @help_faq_report_a.
  ///
  /// In en, this message translates to:
  /// **'Call our support number below and tell us what happened.'**
  String get help_faq_report_a;

  /// No description provided for @common_cancel.
  ///
  /// In en, this message translates to:
  /// **'Cancel'**
  String get common_cancel;

  /// No description provided for @review_rate_employer.
  ///
  /// In en, this message translates to:
  /// **'Rate employer'**
  String get review_rate_employer;

  /// No description provided for @review_rate_worker.
  ///
  /// In en, this message translates to:
  /// **'Rate worker'**
  String get review_rate_worker;

  /// No description provided for @review_comment.
  ///
  /// In en, this message translates to:
  /// **'Comment (optional)'**
  String get review_comment;

  /// No description provided for @review_submit.
  ///
  /// In en, this message translates to:
  /// **'Submit rating'**
  String get review_submit;

  /// No description provided for @review_thanks.
  ///
  /// In en, this message translates to:
  /// **'Thank you for your rating'**
  String get review_thanks;

  /// No description provided for @review_pick_stars.
  ///
  /// In en, this message translates to:
  /// **'Please choose 1 to 5 stars'**
  String get review_pick_stars;

  /// No description provided for @review_not_allowed.
  ///
  /// In en, this message translates to:
  /// **'You can rate only after the job is completed'**
  String get review_not_allowed;

  /// No description provided for @rating_1.
  ///
  /// In en, this message translates to:
  /// **'Poor'**
  String get rating_1;

  /// No description provided for @rating_2.
  ///
  /// In en, this message translates to:
  /// **'Fair'**
  String get rating_2;

  /// No description provided for @rating_3.
  ///
  /// In en, this message translates to:
  /// **'Good'**
  String get rating_3;

  /// No description provided for @rating_4.
  ///
  /// In en, this message translates to:
  /// **'Very good'**
  String get rating_4;

  /// No description provided for @rating_5.
  ///
  /// In en, this message translates to:
  /// **'Excellent'**
  String get rating_5;

  /// No description provided for @report_job.
  ///
  /// In en, this message translates to:
  /// **'Report this job'**
  String get report_job;

  /// No description provided for @report_user.
  ///
  /// In en, this message translates to:
  /// **'Report this person'**
  String get report_user;

  /// No description provided for @report_title.
  ///
  /// In en, this message translates to:
  /// **'Report a problem'**
  String get report_title;

  /// No description provided for @report_reason.
  ///
  /// In en, this message translates to:
  /// **'What went wrong?'**
  String get report_reason;

  /// No description provided for @report_submit.
  ///
  /// In en, this message translates to:
  /// **'Send report'**
  String get report_submit;

  /// No description provided for @report_sent.
  ///
  /// In en, this message translates to:
  /// **'Report sent. Thank you.'**
  String get report_sent;

  /// No description provided for @report_reason_short.
  ///
  /// In en, this message translates to:
  /// **'Please write a few words'**
  String get report_reason_short;

  /// No description provided for @consent_title.
  ///
  /// In en, this message translates to:
  /// **'Before you start'**
  String get consent_title;

  /// No description provided for @consent_intro.
  ///
  /// In en, this message translates to:
  /// **'Please read how KaamSetu uses your information.'**
  String get consent_intro;

  /// No description provided for @consent_point_1.
  ///
  /// In en, this message translates to:
  /// **'We keep your name, phone number, village and skills so we can match you with work.'**
  String get consent_point_1;

  /// No description provided for @consent_point_2.
  ///
  /// In en, this message translates to:
  /// **'Your phone number is shown to the other person only after an application is accepted.'**
  String get consent_point_2;

  /// No description provided for @consent_point_3.
  ///
  /// In en, this message translates to:
  /// **'Payment is settled directly between worker and employer, outside the app.'**
  String get consent_point_3;

  /// No description provided for @consent_point_4.
  ///
  /// In en, this message translates to:
  /// **'You can delete your account at any time from your profile.'**
  String get consent_point_4;

  /// No description provided for @consent_continue.
  ///
  /// In en, this message translates to:
  /// **'Continue'**
  String get consent_continue;

  /// No description provided for @employer_edit_job.
  ///
  /// In en, this message translates to:
  /// **'Edit job'**
  String get employer_edit_job;

  /// No description provided for @employer_save_changes.
  ///
  /// In en, this message translates to:
  /// **'Save changes'**
  String get employer_save_changes;

  /// No description provided for @employer_updated.
  ///
  /// In en, this message translates to:
  /// **'Job updated'**
  String get employer_updated;

  /// No description provided for @employer_edit_only_open.
  ///
  /// In en, this message translates to:
  /// **'Only open jobs can be edited'**
  String get employer_edit_only_open;

  /// No description provided for @profile_view.
  ///
  /// In en, this message translates to:
  /// **'View profile'**
  String get profile_view;

  /// No description provided for @profile_reviews.
  ///
  /// In en, this message translates to:
  /// **'Reviews'**
  String get profile_reviews;

  /// No description provided for @reviews_none.
  ///
  /// In en, this message translates to:
  /// **'No reviews yet'**
  String get reviews_none;

  /// No description provided for @reviews_unavailable.
  ///
  /// In en, this message translates to:
  /// **'Reviews are not available right now'**
  String get reviews_unavailable;

  /// No description provided for @public_profile_title.
  ///
  /// In en, this message translates to:
  /// **'Profile'**
  String get public_profile_title;

  /// No description provided for @applied_title.
  ///
  /// In en, this message translates to:
  /// **'Application sent'**
  String get applied_title;

  /// No description provided for @applied_body.
  ///
  /// In en, this message translates to:
  /// **'Your application was sent. The employer will accept or decline it.'**
  String get applied_body;

  /// No description provided for @applied_next_title.
  ///
  /// In en, this message translates to:
  /// **'What happens next?'**
  String get applied_next_title;

  /// No description provided for @applied_next_body.
  ///
  /// In en, this message translates to:
  /// **'Open My Applications to see when the employer has decided. If you are accepted, you will see the phone number.'**
  String get applied_next_body;

  /// No description provided for @applied_view.
  ///
  /// In en, this message translates to:
  /// **'View my applications'**
  String get applied_view;

  /// No description provided for @applied_back.
  ///
  /// In en, this message translates to:
  /// **'Back to jobs'**
  String get applied_back;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['en', 'mr'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'en':
      return AppLocalizationsEn();
    case 'mr':
      return AppLocalizationsMr();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
