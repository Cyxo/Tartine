package android.content;

import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import org.xmlpull.v1.XmlPullParser;

    public class Intent implements Cloneable, Parcelable {

    public static final String ACTION_AIRPLANE_MODE_CHANGED = "android.intent.action.AIRPLANE_MODE";
    public static final String ACTION_ALL_APPS = "android.intent.action.ALL_APPS";
    public static final String ACTION_ANSWER = "android.intent.action.ANSWER";
    public static final String ACTION_APPLICATION_LOCALE_CHANGED = "android.intent.action.APPLICATION_LOCALE_CHANGED";
    public static final String ACTION_APPLICATION_PREFERENCES = "android.intent.action.APPLICATION_PREFERENCES";
    public static final String ACTION_APPLICATION_RESTRICTIONS_CHANGED = "android.intent.action.APPLICATION_RESTRICTIONS_CHANGED";
    public static final String ACTION_APP_ERROR = "android.intent.action.APP_ERROR";
    public static final String ACTION_ASSIST = "android.intent.action.ASSIST";
    public static final String ACTION_ATTACH_DATA = "android.intent.action.ATTACH_DATA";
    public static final String ACTION_AUTO_REVOKE_PERMISSIONS = "android.intent.action.AUTO_REVOKE_PERMISSIONS";
    public static final String ACTION_BATTERY_CHANGED = "android.intent.action.BATTERY_CHANGED";
    public static final String ACTION_BATTERY_LOW = "android.intent.action.BATTERY_LOW";
    public static final String ACTION_BATTERY_OKAY = "android.intent.action.BATTERY_OKAY";
    public static final String ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED";
    public static final String ACTION_BUG_REPORT = "android.intent.action.BUG_REPORT";
    public static final String ACTION_CALL = "android.intent.action.CALL";
    public static final String ACTION_CALL_BUTTON = "android.intent.action.CALL_BUTTON";
    public static final String ACTION_CAMERA_BUTTON = "android.intent.action.CAMERA_BUTTON";
    public static final String ACTION_CARRIER_SETUP = "android.intent.action.CARRIER_SETUP";
    public static final String ACTION_CHOOSER = "android.intent.action.CHOOSER";
    public static final String ACTION_CLOSE_SYSTEM_DIALOGS = "android.intent.action.CLOSE_SYSTEM_DIALOGS";
    public static final String ACTION_CONFIGURATION_CHANGED = "android.intent.action.CONFIGURATION_CHANGED";
    public static final String ACTION_CREATE_DOCUMENT = "android.intent.action.CREATE_DOCUMENT";
    public static final String ACTION_CREATE_NOTE = "android.intent.action.CREATE_NOTE";
    public static final String ACTION_CREATE_REMINDER = "android.intent.action.CREATE_REMINDER";
    public static final String ACTION_CREATE_SHORTCUT = "android.intent.action.CREATE_SHORTCUT";
    public static final String ACTION_DATE_CHANGED = "android.intent.action.DATE_CHANGED";
    public static final String ACTION_DEFAULT = "android.intent.action.VIEW";
    public static final String ACTION_DEFINE = "android.intent.action.DEFINE";
    public static final String ACTION_DELETE = "android.intent.action.DELETE";
    public static final String ACTION_DEVICE_STORAGE_LOW = "android.intent.action.DEVICE_STORAGE_LOW";
    public static final String ACTION_DEVICE_STORAGE_OK = "android.intent.action.DEVICE_STORAGE_OK";
    public static final String ACTION_DIAL = "android.intent.action.DIAL";
    public static final String ACTION_DOCK_EVENT = "android.intent.action.DOCK_EVENT";
    public static final String ACTION_DREAMING_STARTED = "android.intent.action.DREAMING_STARTED";
    public static final String ACTION_DREAMING_STOPPED = "android.intent.action.DREAMING_STOPPED";
    public static final String ACTION_EDIT = "android.intent.action.EDIT";
    public static final String ACTION_EXTERNAL_APPLICATIONS_AVAILABLE = "android.intent.action.EXTERNAL_APPLICATIONS_AVAILABLE";
    public static final String ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE = "android.intent.action.EXTERNAL_APPLICATIONS_UNAVAILABLE";
    public static final String ACTION_FACTORY_TEST = "android.intent.action.FACTORY_TEST";
    public static final String ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT";
    public static final String ACTION_GET_RESTRICTION_ENTRIES = "android.intent.action.GET_RESTRICTION_ENTRIES";
    public static final String ACTION_GTALK_SERVICE_CONNECTED = "android.intent.action.GTALK_CONNECTED";
    public static final String ACTION_GTALK_SERVICE_DISCONNECTED = "android.intent.action.GTALK_DISCONNECTED";
    public static final String ACTION_HEADSET_PLUG = "android.intent.action.HEADSET_PLUG";
    public static final String ACTION_INPUT_METHOD_CHANGED = "android.intent.action.INPUT_METHOD_CHANGED";
    public static final String ACTION_INSERT = "android.intent.action.INSERT";
    public static final String ACTION_INSERT_OR_EDIT = "android.intent.action.INSERT_OR_EDIT";
    public static final String ACTION_INSTALL_FAILURE = "android.intent.action.INSTALL_FAILURE";
    public static final String ACTION_INSTALL_PACKAGE = "android.intent.action.INSTALL_PACKAGE";
    public static final String ACTION_LAUNCH_CAPTURE_CONTENT_ACTIVITY_FOR_NOTE = "android.intent.action.LAUNCH_CAPTURE_CONTENT_ACTIVITY_FOR_NOTE";
    public static final String ACTION_LOCALE_CHANGED = "android.intent.action.LOCALE_CHANGED";
    public static final String ACTION_LOCKED_BOOT_COMPLETED = "android.intent.action.LOCKED_BOOT_COMPLETED";
    public static final String ACTION_MAIN = "android.intent.action.MAIN";
    public static final String ACTION_MANAGED_PROFILE_ADDED = "android.intent.action.MANAGED_PROFILE_ADDED";
    public static final String ACTION_MANAGED_PROFILE_AVAILABLE = "android.intent.action.MANAGED_PROFILE_AVAILABLE";
    public static final String ACTION_MANAGED_PROFILE_REMOVED = "android.intent.action.MANAGED_PROFILE_REMOVED";
    public static final String ACTION_MANAGED_PROFILE_UNAVAILABLE = "android.intent.action.MANAGED_PROFILE_UNAVAILABLE";
    public static final String ACTION_MANAGED_PROFILE_UNLOCKED = "android.intent.action.MANAGED_PROFILE_UNLOCKED";
    public static final String ACTION_MANAGE_NETWORK_USAGE = "android.intent.action.MANAGE_NETWORK_USAGE";
    public static final String ACTION_MANAGE_PACKAGE_STORAGE = "android.intent.action.MANAGE_PACKAGE_STORAGE";
    public static final String ACTION_MANAGE_UNUSED_APPS = "android.intent.action.MANAGE_UNUSED_APPS";
    public static final String ACTION_MEDIA_BAD_REMOVAL = "android.intent.action.MEDIA_BAD_REMOVAL";
    public static final String ACTION_MEDIA_BUTTON = "android.intent.action.MEDIA_BUTTON";
    public static final String ACTION_MEDIA_CHECKING = "android.intent.action.MEDIA_CHECKING";
    public static final String ACTION_MEDIA_EJECT = "android.intent.action.MEDIA_EJECT";
    public static final String ACTION_MEDIA_MOUNTED = "android.intent.action.MEDIA_MOUNTED";
    public static final String ACTION_MEDIA_NOFS = "android.intent.action.MEDIA_NOFS";
    public static final String ACTION_MEDIA_REMOVED = "android.intent.action.MEDIA_REMOVED";
    public static final String ACTION_MEDIA_SCANNER_FINISHED = "android.intent.action.MEDIA_SCANNER_FINISHED";
    public static final String ACTION_MEDIA_SCANNER_SCAN_FILE = "android.intent.action.MEDIA_SCANNER_SCAN_FILE";
    public static final String ACTION_MEDIA_SCANNER_STARTED = "android.intent.action.MEDIA_SCANNER_STARTED";
    public static final String ACTION_MEDIA_SHARED = "android.intent.action.MEDIA_SHARED";
    public static final String ACTION_MEDIA_UNMOUNTABLE = "android.intent.action.MEDIA_UNMOUNTABLE";
    public static final String ACTION_MEDIA_UNMOUNTED = "android.intent.action.MEDIA_UNMOUNTED";
    public static final String ACTION_MY_PACKAGE_REPLACED = "android.intent.action.MY_PACKAGE_REPLACED";
    public static final String ACTION_MY_PACKAGE_SUSPENDED = "android.intent.action.MY_PACKAGE_SUSPENDED";
    public static final String ACTION_MY_PACKAGE_UNSUSPENDED = "android.intent.action.MY_PACKAGE_UNSUSPENDED";
    public static final String ACTION_NEW_OUTGOING_CALL = "android.intent.action.NEW_OUTGOING_CALL";
    public static final String ACTION_OPEN_DOCUMENT = "android.intent.action.OPEN_DOCUMENT";
    public static final String ACTION_OPEN_DOCUMENT_TREE = "android.intent.action.OPEN_DOCUMENT_TREE";
    public static final String ACTION_PACKAGES_SUSPENDED = "android.intent.action.PACKAGES_SUSPENDED";
    public static final String ACTION_PACKAGES_UNSUSPENDED = "android.intent.action.PACKAGES_UNSUSPENDED";
    public static final String ACTION_PACKAGE_ADDED = "android.intent.action.PACKAGE_ADDED";
    public static final String ACTION_PACKAGE_CHANGED = "android.intent.action.PACKAGE_CHANGED";
    public static final String ACTION_PACKAGE_DATA_CLEARED = "android.intent.action.PACKAGE_DATA_CLEARED";
    public static final String ACTION_PACKAGE_FIRST_LAUNCH = "android.intent.action.PACKAGE_FIRST_LAUNCH";
    public static final String ACTION_PACKAGE_FULLY_REMOVED = "android.intent.action.PACKAGE_FULLY_REMOVED";
    public static final String ACTION_PACKAGE_INSTALL = "android.intent.action.PACKAGE_INSTALL";
    public static final String ACTION_PACKAGE_NEEDS_VERIFICATION = "android.intent.action.PACKAGE_NEEDS_VERIFICATION";
    public static final String ACTION_PACKAGE_REMOVED = "android.intent.action.PACKAGE_REMOVED";
    public static final String ACTION_PACKAGE_REPLACED = "android.intent.action.PACKAGE_REPLACED";
    public static final String ACTION_PACKAGE_RESTARTED = "android.intent.action.PACKAGE_RESTARTED";
    public static final String ACTION_PACKAGE_UNSTOPPED = "android.intent.action.PACKAGE_UNSTOPPED";
    public static final String ACTION_PACKAGE_VERIFIED = "android.intent.action.PACKAGE_VERIFIED";
    public static final String ACTION_PASTE = "android.intent.action.PASTE";
    public static final String ACTION_PICK = "android.intent.action.PICK";
    public static final String ACTION_PICK_ACTIVITY = "android.intent.action.PICK_ACTIVITY";
    public static final String ACTION_POWER_CONNECTED = "android.intent.action.ACTION_POWER_CONNECTED";
    public static final String ACTION_POWER_DISCONNECTED = "android.intent.action.ACTION_POWER_DISCONNECTED";
    public static final String ACTION_POWER_USAGE_SUMMARY = "android.intent.action.POWER_USAGE_SUMMARY";
    public static final String ACTION_PROCESS_TEXT = "android.intent.action.PROCESS_TEXT";
    public static final String ACTION_PROFILE_ACCESSIBLE = "android.intent.action.PROFILE_ACCESSIBLE";
    public static final String ACTION_PROFILE_ADDED = "android.intent.action.PROFILE_ADDED";
    public static final String ACTION_PROFILE_AVAILABLE = "android.intent.action.PROFILE_AVAILABLE";
    public static final String ACTION_PROFILE_INACCESSIBLE = "android.intent.action.PROFILE_INACCESSIBLE";
    public static final String ACTION_PROFILE_REMOVED = "android.intent.action.PROFILE_REMOVED";
    public static final String ACTION_PROFILE_UNAVAILABLE = "android.intent.action.PROFILE_UNAVAILABLE";
    public static final String ACTION_PROVIDER_CHANGED = "android.intent.action.PROVIDER_CHANGED";
    public static final String ACTION_QUICK_CLOCK = "android.intent.action.QUICK_CLOCK";
    public static final String ACTION_QUICK_VIEW = "android.intent.action.QUICK_VIEW";
    public static final String ACTION_REBOOT = "android.intent.action.REBOOT";
    public static final String ACTION_RUN = "android.intent.action.RUN";
    public static final String ACTION_SAFETY_CENTER = "android.intent.action.SAFETY_CENTER";
    public static final String ACTION_SCREEN_OFF = "android.intent.action.SCREEN_OFF";
    public static final String ACTION_SCREEN_ON = "android.intent.action.SCREEN_ON";
    public static final String ACTION_SEARCH = "android.intent.action.SEARCH";
    public static final String ACTION_SEARCH_LONG_PRESS = "android.intent.action.SEARCH_LONG_PRESS";
    public static final String ACTION_SEND = "android.intent.action.SEND";
    public static final String ACTION_SENDTO = "android.intent.action.SENDTO";
    public static final String ACTION_SEND_MULTIPLE = "android.intent.action.SEND_MULTIPLE";
    public static final String ACTION_SET_WALLPAPER = "android.intent.action.SET_WALLPAPER";
    public static final String ACTION_SHOW_APP_INFO = "android.intent.action.SHOW_APP_INFO";
    public static final String ACTION_SHOW_WORK_APPS = "android.intent.action.SHOW_WORK_APPS";
    public static final String ACTION_SHUTDOWN = "android.intent.action.ACTION_SHUTDOWN";
    public static final String ACTION_SYNC = "android.intent.action.SYNC";
    public static final String ACTION_SYSTEM_TUTORIAL = "android.intent.action.SYSTEM_TUTORIAL";
    public static final String ACTION_TIMEZONE_CHANGED = "android.intent.action.TIMEZONE_CHANGED";
    public static final String ACTION_TIME_CHANGED = "android.intent.action.TIME_SET";
    public static final String ACTION_TIME_TICK = "android.intent.action.TIME_TICK";
    public static final String ACTION_TRANSLATE = "android.intent.action.TRANSLATE";
    public static final String ACTION_UID_REMOVED = "android.intent.action.UID_REMOVED";
    public static final String ACTION_UMS_CONNECTED = "android.intent.action.UMS_CONNECTED";
    public static final String ACTION_UMS_DISCONNECTED = "android.intent.action.UMS_DISCONNECTED";
    public static final String ACTION_UNARCHIVE_PACKAGE = "android.intent.action.UNARCHIVE_PACKAGE";
    public static final String ACTION_UNINSTALL_PACKAGE = "android.intent.action.UNINSTALL_PACKAGE";
    public static final String ACTION_USER_BACKGROUND = "android.intent.action.USER_BACKGROUND";
    public static final String ACTION_USER_FOREGROUND = "android.intent.action.USER_FOREGROUND";
    public static final String ACTION_USER_INITIALIZE = "android.intent.action.USER_INITIALIZE";
    public static final String ACTION_USER_PRESENT = "android.intent.action.USER_PRESENT";
    public static final String ACTION_USER_UNLOCKED = "android.intent.action.USER_UNLOCKED";
    public static final String ACTION_VIEW = "android.intent.action.VIEW";
    public static final String ACTION_VIEW_LOCUS = "android.intent.action.VIEW_LOCUS";
    public static final String ACTION_VIEW_PERMISSION_USAGE = "android.intent.action.VIEW_PERMISSION_USAGE";
    public static final String ACTION_VIEW_PERMISSION_USAGE_FOR_PERIOD = "android.intent.action.VIEW_PERMISSION_USAGE_FOR_PERIOD";
    public static final String ACTION_VOICE_COMMAND = "android.intent.action.VOICE_COMMAND";
    public static final String ACTION_WALLPAPER_CHANGED = "android.intent.action.WALLPAPER_CHANGED";
    public static final String ACTION_WEB_SEARCH = "android.intent.action.WEB_SEARCH";
    public static final int CAPTURE_CONTENT_FOR_NOTE_BLOCKED_BY_ADMIN = 4;
    public static final int CAPTURE_CONTENT_FOR_NOTE_FAILED = 1;
    public static final int CAPTURE_CONTENT_FOR_NOTE_SUCCESS = 0;
    public static final int CAPTURE_CONTENT_FOR_NOTE_USER_CANCELED = 2;
    public static final int CAPTURE_CONTENT_FOR_NOTE_WINDOW_MODE_UNSUPPORTED = 3;
    public static final String CATEGORY_ACCESSIBILITY_SHORTCUT_TARGET = "android.intent.category.ACCESSIBILITY_SHORTCUT_TARGET";
    public static final String CATEGORY_ALTERNATIVE = "android.intent.category.ALTERNATIVE";
    public static final String CATEGORY_APP_BROWSER = "android.intent.category.APP_BROWSER";
    public static final String CATEGORY_APP_CALCULATOR = "android.intent.category.APP_CALCULATOR";
    public static final String CATEGORY_APP_CALENDAR = "android.intent.category.APP_CALENDAR";
    public static final String CATEGORY_APP_CONTACTS = "android.intent.category.APP_CONTACTS";
    public static final String CATEGORY_APP_EMAIL = "android.intent.category.APP_EMAIL";
    public static final String CATEGORY_APP_FILES = "android.intent.category.APP_FILES";
    public static final String CATEGORY_APP_FITNESS = "android.intent.category.APP_FITNESS";
    public static final String CATEGORY_APP_GALLERY = "android.intent.category.APP_GALLERY";
    public static final String CATEGORY_APP_MAPS = "android.intent.category.APP_MAPS";
    public static final String CATEGORY_APP_MARKET = "android.intent.category.APP_MARKET";
    public static final String CATEGORY_APP_MESSAGING = "android.intent.category.APP_MESSAGING";
    public static final String CATEGORY_APP_MUSIC = "android.intent.category.APP_MUSIC";
    public static final String CATEGORY_APP_WEATHER = "android.intent.category.APP_WEATHER";
    public static final String CATEGORY_BROWSABLE = "android.intent.category.BROWSABLE";
    public static final String CATEGORY_CAR_DOCK = "android.intent.category.CAR_DOCK";
    public static final String CATEGORY_CAR_MODE = "android.intent.category.CAR_MODE";
    public static final String CATEGORY_DEFAULT = "android.intent.category.DEFAULT";
    public static final String CATEGORY_DESK_DOCK = "android.intent.category.DESK_DOCK";
    public static final String CATEGORY_DEVELOPMENT_PREFERENCE = "android.intent.category.DEVELOPMENT_PREFERENCE";
    public static final String CATEGORY_EMBED = "android.intent.category.EMBED";
    public static final String CATEGORY_FRAMEWORK_INSTRUMENTATION_TEST = "android.intent.category.FRAMEWORK_INSTRUMENTATION_TEST";
    public static final String CATEGORY_HE_DESK_DOCK = "android.intent.category.HE_DESK_DOCK";
    public static final String CATEGORY_HOME = "android.intent.category.HOME";
    public static final String CATEGORY_INFO = "android.intent.category.INFO";
    public static final String CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER";
    public static final String CATEGORY_LEANBACK_LAUNCHER = "android.intent.category.LEANBACK_LAUNCHER";
    public static final String CATEGORY_LE_DESK_DOCK = "android.intent.category.LE_DESK_DOCK";
    public static final String CATEGORY_MONKEY = "android.intent.category.MONKEY";
    public static final String CATEGORY_OPENABLE = "android.intent.category.OPENABLE";
    public static final String CATEGORY_PREFERENCE = "android.intent.category.PREFERENCE";
    public static final String CATEGORY_SAMPLE_CODE = "android.intent.category.SAMPLE_CODE";
    public static final String CATEGORY_SECONDARY_HOME = "android.intent.category.SECONDARY_HOME";
    public static final String CATEGORY_SELECTED_ALTERNATIVE = "android.intent.category.SELECTED_ALTERNATIVE";
    public static final String CATEGORY_TAB = "android.intent.category.TAB";
    public static final String CATEGORY_TEST = "android.intent.category.TEST";
    public static final String CATEGORY_TYPED_OPENABLE = "android.intent.category.TYPED_OPENABLE";
    public static final String CATEGORY_UNIT_TEST = "android.intent.category.UNIT_TEST";
    public static final String CATEGORY_VOICE = "android.intent.category.VOICE";
    public static final String CATEGORY_VR_HOME = "android.intent.category.VR_HOME";
    public static final int CHOOSER_CONTENT_TYPE_ALBUM = 1;
    public static Parcelable.Creator CREATOR;
    public static final String EXTRA_ALARM_COUNT = "android.intent.extra.ALARM_COUNT";
    public static final String EXTRA_ALLOW_MULTIPLE = "android.intent.extra.ALLOW_MULTIPLE";
    public static final String EXTRA_ALLOW_REPLACE = "android.intent.extra.ALLOW_REPLACE";
    public static final String EXTRA_ALTERNATE_INTENTS = "android.intent.extra.ALTERNATE_INTENTS";
    public static final String EXTRA_ARCHIVAL = "android.intent.extra.ARCHIVAL";
    public static final String EXTRA_ASSIST_CONTEXT = "android.intent.extra.ASSIST_CONTEXT";
    public static final String EXTRA_ASSIST_INPUT_DEVICE_ID = "android.intent.extra.ASSIST_INPUT_DEVICE_ID";
    public static final String EXTRA_ASSIST_INPUT_HINT_KEYBOARD = "android.intent.extra.ASSIST_INPUT_HINT_KEYBOARD";
    public static final String EXTRA_ASSIST_PACKAGE = "android.intent.extra.ASSIST_PACKAGE";
    public static final String EXTRA_ASSIST_UID = "android.intent.extra.ASSIST_UID";
    public static final String EXTRA_ATTRIBUTION_TAGS = "android.intent.extra.ATTRIBUTION_TAGS";
    public static final String EXTRA_AUTO_LAUNCH_SINGLE_CHOICE = "android.intent.extra.AUTO_LAUNCH_SINGLE_CHOICE";
    public static final String EXTRA_BCC = "android.intent.extra.BCC";
    public static final String EXTRA_BUG_REPORT = "android.intent.extra.BUG_REPORT";
    public static final String EXTRA_CAPTURE_CONTENT_FOR_NOTE_STATUS_CODE = "android.intent.extra.CAPTURE_CONTENT_FOR_NOTE_STATUS_CODE";
    public static final String EXTRA_CC = "android.intent.extra.CC";
    public static final String EXTRA_CHANGED_COMPONENT_NAME = "android.intent.extra.changed_component_name";
    public static final String EXTRA_CHANGED_COMPONENT_NAME_LIST = "android.intent.extra.changed_component_name_list";
    public static final String EXTRA_CHANGED_PACKAGE_LIST = "android.intent.extra.changed_package_list";
    public static final String EXTRA_CHANGED_UID_LIST = "android.intent.extra.changed_uid_list";
    public static final String EXTRA_CHOOSER_ADDITIONAL_CONTENT_URI = "android.intent.extra.CHOOSER_ADDITIONAL_CONTENT_URI";
    public static final String EXTRA_CHOOSER_CONTENT_TYPE_HINT = "android.intent.extra.CHOOSER_CONTENT_TYPE_HINT";
    public static final String EXTRA_CHOOSER_CUSTOM_ACTIONS = "android.intent.extra.CHOOSER_CUSTOM_ACTIONS";
    public static final String EXTRA_CHOOSER_FOCUSED_ITEM_POSITION = "android.intent.extra.CHOOSER_FOCUSED_ITEM_POSITION";
    public static final String EXTRA_CHOOSER_MODIFY_SHARE_ACTION = "android.intent.extra.CHOOSER_MODIFY_SHARE_ACTION";
    public static final String EXTRA_CHOOSER_REFINEMENT_INTENT_SENDER = "android.intent.extra.CHOOSER_REFINEMENT_INTENT_SENDER";
    public static final String EXTRA_CHOOSER_RESULT = "android.intent.extra.CHOOSER_RESULT";
    public static final String EXTRA_CHOOSER_RESULT_INTENT_SENDER = "android.intent.extra.CHOOSER_RESULT_INTENT_SENDER";
    public static final String EXTRA_CHOOSER_TARGETS = "android.intent.extra.CHOOSER_TARGETS";
    public static final String EXTRA_CHOSEN_COMPONENT = "android.intent.extra.CHOSEN_COMPONENT";
    public static final String EXTRA_CHOSEN_COMPONENT_INTENT_SENDER = "android.intent.extra.CHOSEN_COMPONENT_INTENT_SENDER";
    public static final String EXTRA_COMPONENT_NAME = "android.intent.extra.COMPONENT_NAME";
    public static final String EXTRA_CONTENT_ANNOTATIONS = "android.intent.extra.CONTENT_ANNOTATIONS";
    public static final String EXTRA_CONTENT_QUERY = "android.intent.extra.CONTENT_QUERY";
    public static final String EXTRA_DATA_REMOVED = "android.intent.extra.DATA_REMOVED";
    public static final String EXTRA_DOCK_STATE = "android.intent.extra.DOCK_STATE";
    public static final int EXTRA_DOCK_STATE_CAR = 2;
    public static final int EXTRA_DOCK_STATE_DESK = 1;
    public static final int EXTRA_DOCK_STATE_HE_DESK = 4;
    public static final int EXTRA_DOCK_STATE_LE_DESK = 3;
    public static final int EXTRA_DOCK_STATE_UNDOCKED = 0;
    public static final String EXTRA_DONT_KILL_APP = "android.intent.extra.DONT_KILL_APP";
    public static final String EXTRA_DURATION_MILLIS = "android.intent.extra.DURATION_MILLIS";
    public static final String EXTRA_EMAIL = "android.intent.extra.EMAIL";
    public static final String EXTRA_END_TIME = "android.intent.extra.END_TIME";
    public static final String EXTRA_EXCLUDE_COMPONENTS = "android.intent.extra.EXCLUDE_COMPONENTS";
    public static final String EXTRA_FROM_STORAGE = "android.intent.extra.FROM_STORAGE";
    public static final String EXTRA_HTML_TEXT = "android.intent.extra.HTML_TEXT";
    public static final String EXTRA_INDEX = "android.intent.extra.INDEX";
    public static final String EXTRA_INITIAL_INTENTS = "android.intent.extra.INITIAL_INTENTS";
    public static final String EXTRA_INSTALLER_PACKAGE_NAME = "android.intent.extra.INSTALLER_PACKAGE_NAME";
    public static final String EXTRA_INTENT = "android.intent.extra.INTENT";
    public static final String EXTRA_KEY_EVENT = "android.intent.extra.KEY_EVENT";
    public static final String EXTRA_LOCALE_LIST = "android.intent.extra.LOCALE_LIST";
    public static final String EXTRA_LOCAL_ONLY = "android.intent.extra.LOCAL_ONLY";
    public static final String EXTRA_LOCUS_ID = "android.intent.extra.LOCUS_ID";
    public static final String EXTRA_METADATA_TEXT = "android.intent.extra.METADATA_TEXT";
    public static final String EXTRA_MIME_TYPES = "android.intent.extra.MIME_TYPES";
    public static final String EXTRA_NOT_UNKNOWN_SOURCE = "android.intent.extra.NOT_UNKNOWN_SOURCE";
    public static final String EXTRA_ORIGINATING_URI = "android.intent.extra.ORIGINATING_URI";
    public static final String EXTRA_PACKAGES = "android.intent.extra.PACKAGES";
    public static final String EXTRA_PACKAGE_NAME = "android.intent.extra.PACKAGE_NAME";
    public static final String EXTRA_PERMISSION_GROUP_NAME = "android.intent.extra.PERMISSION_GROUP_NAME";
    public static final String EXTRA_PHONE_NUMBER = "android.intent.extra.PHONE_NUMBER";
    public static final String EXTRA_PROCESS_TEXT = "android.intent.extra.PROCESS_TEXT";
    public static final String EXTRA_PROCESS_TEXT_READONLY = "android.intent.extra.PROCESS_TEXT_READONLY";
    public static final String EXTRA_QUICK_VIEW_FEATURES = "android.intent.extra.QUICK_VIEW_FEATURES";
    public static final String EXTRA_QUIET_MODE = "android.intent.extra.QUIET_MODE";
    public static final String EXTRA_REFERRER = "android.intent.extra.REFERRER";
    public static final String EXTRA_REFERRER_NAME = "android.intent.extra.REFERRER_NAME";
    public static final String EXTRA_REMOTE_INTENT_TOKEN = "android.intent.extra.remote_intent_token";
    public static final String EXTRA_REPLACEMENT_EXTRAS = "android.intent.extra.REPLACEMENT_EXTRAS";
    public static final String EXTRA_REPLACING = "android.intent.extra.REPLACING";
    public static final String EXTRA_RESTRICTIONS_BUNDLE = "android.intent.extra.restrictions_bundle";
    public static final String EXTRA_RESTRICTIONS_INTENT = "android.intent.extra.restrictions_intent";
    public static final String EXTRA_RESTRICTIONS_LIST = "android.intent.extra.restrictions_list";
    public static final String EXTRA_RESULT_RECEIVER = "android.intent.extra.RESULT_RECEIVER";
    public static final String EXTRA_RETURN_RESULT = "android.intent.extra.RETURN_RESULT";
    public static final String EXTRA_SHORTCUT_ICON = "android.intent.extra.shortcut.ICON";
    public static final String EXTRA_SHORTCUT_ICON_RESOURCE = "android.intent.extra.shortcut.ICON_RESOURCE";
    public static final String EXTRA_SHORTCUT_ID = "android.intent.extra.shortcut.ID";
    public static final String EXTRA_SHORTCUT_INTENT = "android.intent.extra.shortcut.INTENT";
    public static final String EXTRA_SHORTCUT_NAME = "android.intent.extra.shortcut.NAME";
    public static final String EXTRA_SHUTDOWN_USERSPACE_ONLY = "android.intent.extra.SHUTDOWN_USERSPACE_ONLY";
    public static final String EXTRA_SPLIT_NAME = "android.intent.extra.SPLIT_NAME";
    public static final String EXTRA_START_TIME = "android.intent.extra.START_TIME";
    public static final String EXTRA_STREAM = "android.intent.extra.STREAM";
    public static final String EXTRA_SUBJECT = "android.intent.extra.SUBJECT";
    public static final String EXTRA_SUSPENDED_PACKAGE_EXTRAS = "android.intent.extra.SUSPENDED_PACKAGE_EXTRAS";
    public static final String EXTRA_TEMPLATE = "android.intent.extra.TEMPLATE";
    public static final String EXTRA_TEXT = "android.intent.extra.TEXT";
    public static final String EXTRA_TIME = "android.intent.extra.TIME";
    public static final String EXTRA_TIMEZONE = "time-zone";
    public static final String EXTRA_TITLE = "android.intent.extra.TITLE";
    public static final String EXTRA_UID = "android.intent.extra.UID";
    public static final String EXTRA_USER = "android.intent.extra.USER";
    public static final String EXTRA_USER_INITIATED = "android.intent.extra.USER_INITIATED";
    public static final String EXTRA_USE_STYLUS_MODE = "android.intent.extra.USE_STYLUS_MODE";
    public static final int FILL_IN_ACTION = 1;
    public static final int FILL_IN_CATEGORIES = 4;
    public static final int FILL_IN_CLIP_DATA = 128;
    public static final int FILL_IN_COMPONENT = 8;
    public static final int FILL_IN_DATA = 2;
    public static final int FILL_IN_IDENTIFIER = 256;
    public static final int FILL_IN_PACKAGE = 16;
    public static final int FILL_IN_SELECTOR = 64;
    public static final int FILL_IN_SOURCE_BOUNDS = 32;
    public static final int FLAG_ACTIVITY_BROUGHT_TO_FRONT = 4194304;
    public static final int FLAG_ACTIVITY_CLEAR_TASK = 32768;
    public static final int FLAG_ACTIVITY_CLEAR_TOP = 67108864;
    public static final int FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET = 524288;
    public static final int FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS = 8388608;
    public static final int FLAG_ACTIVITY_FORWARD_RESULT = 33554432;
    public static final int FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY = 1048576;
    public static final int FLAG_ACTIVITY_LAUNCH_ADJACENT = 4096;
    public static final int FLAG_ACTIVITY_MATCH_EXTERNAL = 2048;
    public static final int FLAG_ACTIVITY_MULTIPLE_TASK = 134217728;
    public static final int FLAG_ACTIVITY_NEW_DOCUMENT = 524288;
    public static final int FLAG_ACTIVITY_NEW_TASK = 268435456;
    public static final int FLAG_ACTIVITY_NO_ANIMATION = 65536;
    public static final int FLAG_ACTIVITY_NO_HISTORY = 1073741824;
    public static final int FLAG_ACTIVITY_NO_USER_ACTION = 262144;
    public static final int FLAG_ACTIVITY_PREVIOUS_IS_TOP = 16777216;
    public static final int FLAG_ACTIVITY_REORDER_TO_FRONT = 131072;
    public static final int FLAG_ACTIVITY_REQUIRE_DEFAULT = 512;
    public static final int FLAG_ACTIVITY_REQUIRE_NON_BROWSER = 1024;
    public static final int FLAG_ACTIVITY_RESET_TASK_IF_NEEDED = 2097152;
    public static final int FLAG_ACTIVITY_RETAIN_IN_RECENTS = 8192;
    public static final int FLAG_ACTIVITY_SINGLE_TOP = 536870912;
    public static final int FLAG_ACTIVITY_TASK_ON_HOME = 16384;
    public static final int FLAG_DEBUG_LOG_RESOLUTION = 8;
    public static final int FLAG_DIRECT_BOOT_AUTO = 256;
    public static final int FLAG_EXCLUDE_STOPPED_PACKAGES = 16;
    public static final int FLAG_FROM_BACKGROUND = 4;
    public static final int FLAG_GRANT_PERSISTABLE_URI_PERMISSION = 64;
    public static final int FLAG_GRANT_PREFIX_URI_PERMISSION = 128;
    public static final int FLAG_GRANT_READ_URI_PERMISSION = 1;
    public static final int FLAG_GRANT_WRITE_URI_PERMISSION = 2;
    public static final int FLAG_INCLUDE_STOPPED_PACKAGES = 32;
    public static final int FLAG_RECEIVER_FOREGROUND = 268435456;
    public static final int FLAG_RECEIVER_NO_ABORT = 134217728;
    public static final int FLAG_RECEIVER_REGISTERED_ONLY = 1073741824;
    public static final int FLAG_RECEIVER_REPLACE_PENDING = 536870912;
    public static final int FLAG_RECEIVER_VISIBLE_TO_INSTANT_APPS = 2097152;
    public static final String METADATA_DOCK_HOME = "android.dock_home";
    public static final int URI_ALLOW_UNSAFE = 4;
    public static final int URI_ANDROID_APP_SCHEME = 2;
    public static final int URI_INTENT_SCHEME = 1;

    // AOSP frameworks-base core/java/android/content/Intent.java state. The
    // shell keeps only the fields its ported methods read or write; the
    // skeleton carries no private state, so this is the class's whole state.
    private String mAction;
    private Uri mData;
    private String mType;
    private int mFlags;
    private Bundle mExtras;
    private ClipData mClipData;
    private ComponentName mComponent;
    private String mPackage;
    private Set<String> mCategories;

    public Intent() {
        // AOSP frameworks-base core/java/android/content/Intent.java:7906-7908
        // Intent(): empty body. Nothing else to initialize on the shell.
    }

    /** AOSP Intent(Context, Class): empty intent targeted at the class. */
    public Intent(Context arg0, Class arg1) {
        this();
        setClass(arg0, arg1);
    }

    /** AOSP Intent(Intent): copy every launch-relevant field. */
    public Intent(Intent arg0) {
        if (arg0 == null) {
            throw new NullPointerException("intent");
        }
        mAction = arg0.mAction;
        mData = arg0.mData;
        mType = arg0.mType;
        mFlags = arg0.mFlags;
        mComponent = arg0.mComponent;
        mPackage = arg0.mPackage;
        mClipData = arg0.mClipData;
        mExtras = arg0.mExtras == null ? null : new Bundle(arg0.mExtras);
        mCategories = arg0.mCategories == null
                ? null : new LinkedHashSet<>(arg0.mCategories);
    }

    /** AOSP Intent(String action): {@code setAction(action)}. */
    public Intent(String arg0) {
        setAction(arg0);
    }

    /** AOSP Intent(String action, Uri uri): action + data. */
    public Intent(String arg0, Uri arg1) {
        mAction = arg0 != null ? arg0.intern() : null;
        mData = arg1;
    }

    /** AOSP Intent(String action, Uri uri, Context, Class): action + data + target. */
    public Intent(String arg0, Uri arg1, Context arg2, Class arg3) {
        this();
        setAction(arg0);
        mData = arg1;
        setClass(arg2, arg3);
    }

    /** AOSP Intent.addCategory: add the interned category to the set. */
    public Intent addCategory(String arg0) {
        if (arg0 == null) {
            throw new NullPointerException("category");
        }
        if (mCategories == null) {
            mCategories = new LinkedHashSet<>();
        }
        mCategories.add(arg0.intern());
        return this;
    }

    /** AOSP Intent.addFlags: OR the flags into mFlags. */
    public Intent addFlags(int arg0) {
        mFlags |= arg0;
        return this;
    }

    /** AOSP Intent.clone: a field copy (the copy constructor). */
    public Object clone() {
        return new Intent(this);
    }

    public Intent cloneFilter() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->cloneFilter()Landroid/content/Intent;");
    }

    public static Intent createChooser(Intent arg0, CharSequence arg1) {
        return createChooser(arg0, arg1, null);
    }

    /**
     * AOSP {@code Intent#createChooser}: builds an {@code ACTION_CHOOSER}
     * intent wrapping the target, carrying the optional title and chosen-
     * component sender, and migrating the target's URI-permission flags and
     * clip data. The migration leg needs {@code setClipData} (a gap) only when
     * the target actually requests URI permissions.
     */
    public static Intent createChooser(Intent arg0, CharSequence arg1,
            IntentSender arg2) {
        Intent intent = new Intent(ACTION_CHOOSER);
        intent.putExtra(EXTRA_INTENT, arg0);
        if (arg1 != null) {
            intent.putExtra(EXTRA_TITLE, arg1);
        }
        if (arg2 != null) {
            intent.putExtra(EXTRA_CHOSEN_COMPONENT_INTENT_SENDER, arg2);
        }

        // Migrate any clip data and URI-permission flags from the target.
        int permFlags = arg0.getFlags()
                & (FLAG_GRANT_READ_URI_PERMISSION
                | FLAG_GRANT_WRITE_URI_PERMISSION
                | FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | FLAG_GRANT_PREFIX_URI_PERMISSION);
        if (permFlags != 0) {
            ClipData targetClipData = arg0.getClipData();
            if (targetClipData == null && arg0.getData() != null) {
                ClipData.Item item = new ClipData.Item(arg0.getData());
                String[] mimeTypes = arg0.getType() != null
                        ? new String[] {arg0.getType()} : new String[] {};
                targetClipData = new ClipData(null, mimeTypes, item);
            }
            if (targetClipData != null) {
                intent.setClipData(targetClipData);
                intent.addFlags(permFlags);
            }
        }
        return intent;
    }

    public int describeContents() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->describeContents()I");
    }

    /**
     * AOSP Intent.fillIn: copy the parts of {@code other} this intent leaves
     * unspecified, gated by the matching {@code FILL_IN_*} bits. Extras merge
     * in the other intent's values under this intent's own keys, the flags
     * union, and the return value reports the copied fields.
     */
    public int fillIn(Intent other, int flags) {
        if (other == null) {
            throw new NullPointerException("other");
        }
        int changes = 0;
        if (other.mAction != null
                && (mAction == null || (flags & FILL_IN_ACTION) != 0)) {
            mAction = other.mAction;
            changes |= FILL_IN_ACTION;
        }
        if ((other.mData != null || other.mType != null)
                && ((mData == null && mType == null)
                        || (flags & FILL_IN_DATA) != 0)) {
            mData = other.mData;
            mType = other.mType;
            changes |= FILL_IN_DATA;
        }
        if (other.mCategories != null
                && (mCategories == null || (flags & FILL_IN_CATEGORIES) != 0)) {
            mCategories = new LinkedHashSet<>(other.mCategories);
            changes |= FILL_IN_CATEGORIES;
        }
        if (other.mPackage != null
                && (mPackage == null || (flags & FILL_IN_PACKAGE) != 0)) {
            mPackage = other.mPackage;
            changes |= FILL_IN_PACKAGE;
        }
        if (other.mClipData != null
                && (mClipData == null || (flags & FILL_IN_CLIP_DATA) != 0)) {
            mClipData = other.mClipData;
            changes |= FILL_IN_CLIP_DATA;
        }
        if (other.mComponent != null && (flags & FILL_IN_COMPONENT) != 0) {
            mComponent = other.mComponent;
            changes |= FILL_IN_COMPONENT;
        }
        mFlags |= other.mFlags;
        if (mExtras == null) {
            if (other.mExtras != null) {
                mExtras = new Bundle(other.mExtras);
            }
        } else if (other.mExtras != null) {
            Bundle merged = new Bundle(other.mExtras);
            merged.putAll(mExtras);
            mExtras = merged;
        }
        return changes;
    }

    /**
     * AOSP Intent.filterEquals: same action, data, type, identifier,
     * package, component and categories (extras excluded).
     */
    public boolean filterEquals(Intent arg0) {
        if (arg0 == null) {
            return false;
        }
        if (!java.util.Objects.equals(mAction, arg0.mAction)) {
            return false;
        }
        if (!java.util.Objects.equals(mData, arg0.mData)) {
            return false;
        }
        if (!java.util.Objects.equals(mType, arg0.mType)) {
            return false;
        }
        if (!java.util.Objects.equals(mPackage, arg0.mPackage)) {
            return false;
        }
        if (!java.util.Objects.equals(mComponent, arg0.mComponent)) {
            return false;
        }
        return mCategories == null ? arg0.mCategories == null
                : mCategories.equals(arg0.mCategories);
    }

    /** AOSP Intent.filterHashCode: the hash over the filterEquals fields. */
    public int filterHashCode() {
        int code = 0;
        code += mAction != null ? mAction.hashCode() : 0;
        code += mData != null ? mData.hashCode() : 0;
        code += mType != null ? mType.hashCode() : 0;
        code += mPackage != null ? mPackage.hashCode() : 0;
        code += mComponent != null ? mComponent.hashCode() : 0;
        code += mCategories != null ? mCategories.hashCode() : 0;
        return code;
    }

    /** AOSP Intent.getAction: the action string, or null. */
    public String getAction() {
        return mAction;
    }

    /** AOSP Intent.getBooleanArrayExtra: typed extra or null. */
    public boolean[] getBooleanArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getBooleanArray(arg0);
    }

    /** AOSP Intent.getBooleanExtra: typed extra or the caller's default. */
    public boolean getBooleanExtra(String arg0, boolean arg1) {
        return mExtras == null ? arg1 : mExtras.getBoolean(arg0, arg1);
    }

    /** AOSP Intent.getBundleExtra: typed extra or null. */
    public Bundle getBundleExtra(String arg0) {
        return mExtras == null ? null : mExtras.getBundle(arg0);
    }

    /** AOSP Intent.getByteArrayExtra: typed extra or null. */
    public byte[] getByteArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getByteArray(arg0);
    }

    /** AOSP Intent.getByteExtra: typed extra or the caller's default. */
    public byte getByteExtra(String arg0, byte arg1) {
        return mExtras == null ? arg1 : mExtras.getByte(arg0, arg1);
    }

    /** AOSP Intent.getCategories: the category set, or null when empty. */
    public Set<String> getCategories() {
        return mCategories == null || mCategories.isEmpty()
                ? null : new LinkedHashSet<>(mCategories);
    }

    /** AOSP Intent.getCharArrayExtra: typed extra or null. */
    public char[] getCharArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getCharArray(arg0);
    }

    /** AOSP Intent.getCharExtra: typed extra or the caller's default. */
    public char getCharExtra(String arg0, char arg1) {
        return mExtras == null ? arg1 : mExtras.getChar(arg0, arg1);
    }

    /** AOSP Intent.getCharSequenceArrayExtra: typed extra or null. */
    public CharSequence[] getCharSequenceArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getCharSequenceArray(arg0);
    }

    /** AOSP Intent.getCharSequenceArrayListExtra: typed extra or null. */
    public ArrayList<CharSequence> getCharSequenceArrayListExtra(String arg0) {
        return mExtras == null ? null : mExtras.getCharSequenceArrayList(arg0);
    }

    /** AOSP Intent.getCharSequenceExtra: typed extra or null. */
    public CharSequence getCharSequenceExtra(String arg0) {
        return mExtras == null ? null : mExtras.getCharSequence(arg0);
    }

    /** AOSP Intent.getClipData: the clip data, or null. */
    public ClipData getClipData() {
        return mClipData;
    }

    /** AOSP Intent.getComponent: the explicit target, or null. */
    public ComponentName getComponent() {
        return mComponent;
    }

    /** AOSP Intent.getData: the data URI, or null. */
    public Uri getData() {
        return mData;
    }

    /** AOSP Intent.getDataString: the data URI as text, or null. */
    public String getDataString() {
        return mData != null ? mData.toString() : null;
    }

    /** AOSP Intent.getDoubleArrayExtra: typed extra or null. */
    public double[] getDoubleArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getDoubleArray(arg0);
    }

    /** AOSP Intent.getDoubleExtra: typed extra or the caller's default. */
    public double getDoubleExtra(String arg0, double arg1) {
        return mExtras == null ? arg1 : mExtras.getDouble(arg0, arg1);
    }

    /** AOSP Intent.getExtras: a defensive copy of mExtras, or null. */
    public Bundle getExtras() {
        return (mExtras != null) ? new Bundle(mExtras) : null;
    }

    /** AOSP Intent.getFlags: the flag word. */
    public int getFlags() {
        return mFlags;
    }

    /** AOSP Intent.getFloatArrayExtra: typed extra or null. */
    public float[] getFloatArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getFloatArray(arg0);
    }

    /** AOSP Intent.getFloatExtra: typed extra or the caller's default. */
    public float getFloatExtra(String arg0, float arg1) {
        return mExtras == null ? arg1 : mExtras.getFloat(arg0, arg1);
    }

    public String getIdentifier() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->getIdentifier()Ljava/lang/String;");
    }

    /** AOSP Intent.getIntArrayExtra: typed extra or null. */
    public int[] getIntArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getIntArray(arg0);
    }

    /** AOSP Intent.getIntExtra: typed extra or the caller's default. */
    public int getIntExtra(String arg0, int arg1) {
        return mExtras == null ? arg1 : mExtras.getInt(arg0, arg1);
    }

    /** AOSP Intent.getIntegerArrayListExtra: typed extra or null. */
    public ArrayList<Integer> getIntegerArrayListExtra(String arg0) {
        return mExtras == null ? null : mExtras.getIntegerArrayList(arg0);
    }

    public static Intent getIntent(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->getIntent(Ljava/lang/String;)Landroid/content/Intent;");
    }

    public static Intent getIntentOld(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->getIntentOld(Ljava/lang/String;)Landroid/content/Intent;");
    }

    /** AOSP Intent.getLongArrayExtra: typed extra or null. */
    public long[] getLongArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getLongArray(arg0);
    }

    /** AOSP Intent.getLongExtra: typed extra or the caller's default. */
    public long getLongExtra(String arg0, long arg1) {
        return mExtras == null ? arg1 : mExtras.getLong(arg0, arg1);
    }

    /** AOSP Intent.getPackage: the package restriction, or null. */
    public String getPackage() {
        return mPackage;
    }

    /** AOSP Intent.getParcelableArrayExtra: typed extra or null. */
    public Parcelable[] getParcelableArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getParcelableArray(arg0);
    }

    /** AOSP Intent.getParcelableArrayExtra(key, clazz). */
    public <T> T[] getParcelableArrayExtra(String arg0, Class<T> arg1) {
        return mExtras == null ? null : mExtras.getParcelableArray(arg0, arg1);
    }

    /** AOSP Intent.getParcelableArrayListExtra: typed extra or null. */
    public <T> ArrayList<T> getParcelableArrayListExtra(String arg0) {
        return mExtras == null ? null : mExtras.getParcelableArrayList(arg0);
    }

    /** AOSP Intent.getParcelableArrayListExtra(key, clazz). */
    public <T> ArrayList<T> getParcelableArrayListExtra(String arg0,
            Class<? extends T> arg1) {
        return mExtras == null
                ? null : mExtras.getParcelableArrayList(arg0, arg1);
    }

    /**
     * AOSP Intent.getParcelableExtra: typed extra or null. Parcelable-bounded
     * so the erased return type matches the platform method.
     */
    public <T extends Parcelable> T getParcelableExtra(String arg0) {
        return mExtras == null ? null : mExtras.getParcelable(arg0);
    }

    /** AOSP Intent.getParcelableExtra(key, clazz). */
    public <T> T getParcelableExtra(String arg0, Class<T> arg1) {
        return mExtras == null ? null : mExtras.getParcelable(arg0, arg1);
    }

    /** AOSP Intent.getScheme: the data URI's scheme, or null. */
    public String getScheme() {
        return mData != null ? mData.getScheme() : null;
    }

    public Intent getSelector() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->getSelector()Landroid/content/Intent;");
    }

    /** AOSP Intent.getSerializableExtra: typed extra or null. */
    public Serializable getSerializableExtra(String arg0) {
        return mExtras == null ? null : mExtras.getSerializable(arg0);
    }

    /**
     * AOSP Intent.getSerializableExtra(key, clazz). The type variable is
     * Serializable-bounded like the platform's, so the erased return type
     * stays {@code java.io.Serializable} for translated callers.
     */
    public <T extends Serializable> T getSerializableExtra(String arg0,
            Class<T> arg1) {
        return mExtras == null ? null : mExtras.getSerializable(arg0, arg1);
    }

    /** AOSP Intent.getShortArrayExtra: typed extra or null. */
    public short[] getShortArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getShortArray(arg0);
    }

    /** AOSP Intent.getShortExtra: typed extra or the caller's default. */
    public short getShortExtra(String arg0, short arg1) {
        return mExtras == null ? arg1 : mExtras.getShort(arg0, arg1);
    }

    public Rect getSourceBounds() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->getSourceBounds()Landroid/graphics/Rect;");
    }

    /** AOSP Intent.getStringArrayExtra: typed extra or null. */
    public String[] getStringArrayExtra(String arg0) {
        return mExtras == null ? null : mExtras.getStringArray(arg0);
    }

    /** AOSP Intent.getStringArrayListExtra: typed extra or null. */
    public ArrayList<String> getStringArrayListExtra(String arg0) {
        return mExtras == null ? null : mExtras.getStringArrayList(arg0);
    }

    /** AOSP Intent.getStringExtra: typed extra or null. */
    public String getStringExtra(String arg0) {
        return mExtras == null ? null : mExtras.getString(arg0);
    }

    /** AOSP Intent.getType: the explicit MIME type, or null. */
    public String getType() {
        return mType;
    }

    /** AOSP Intent.hasCategory. */
    public boolean hasCategory(String arg0) {
        return mCategories != null && mCategories.contains(arg0);
    }

    /** AOSP Intent.hasExtra: false when the intent carries no extras. */
    public boolean hasExtra(String arg0) {
        return mExtras != null && mExtras.containsKey(arg0);
    }

    public boolean hasFileDescriptors() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->hasFileDescriptors()Z");
    }

    public boolean isMismatchingFilter() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->isMismatchingFilter()Z");
    }

    /** AOSP Intent.makeMainActivity: MAIN + LAUNCHER + NEW_TASK. */
    public static Intent makeMainActivity(ComponentName arg0) {
        return new Intent(ACTION_MAIN)
                .setComponent(arg0)
                .addCategory(CATEGORY_LAUNCHER)
                .addFlags(FLAG_ACTIVITY_NEW_TASK);
    }

    public static Intent makeMainSelectorActivity(String arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->makeMainSelectorActivity(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;");
    }

    public static Intent makeRestartActivityTask(ComponentName arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->makeRestartActivityTask(Landroid/content/ComponentName;)Landroid/content/Intent;");
    }

    /** AOSP Intent.normalizeMimeType: lower-case the type, default octet-stream. */
    public static String normalizeMimeType(String arg0) {
        if (arg0 == null) {
            return null;
        }
        String type = arg0.trim();
        if (type.isEmpty()) {
            return null;
        }
        return type.toLowerCase(java.util.Locale.ROOT);
    }

    public static Intent parseIntent(Resources arg0, XmlPullParser arg1, AttributeSet arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->parseIntent(Landroid/content/res/Resources;Lorg/xmlpull/v1/XmlPullParser;Landroid/util/AttributeSet;)Landroid/content/Intent;");
    }

    public static Intent parseUri(String arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->parseUri(Ljava/lang/String;I)Landroid/content/Intent;");
    }

    /** AOSP Intent.putCharSequenceArrayListExtra. */
    public Intent putCharSequenceArrayListExtra(String arg0, ArrayList<CharSequence> arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putCharSequenceArrayList(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, Bundle): lazily creates mExtras. */
    public Intent putExtra(String arg0, Bundle arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putBundle(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, Parcelable): lazily creates mExtras. */
    public Intent putExtra(String arg0, Parcelable arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putParcelable(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, Parcelable[]). */
    public Intent putExtra(String arg0, Parcelable[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putParcelableArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, boolean). */
    public Intent putExtra(String arg0, boolean arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putBoolean(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, boolean[]). */
    public Intent putExtra(String arg0, boolean[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putBooleanArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, byte). */
    public Intent putExtra(String arg0, byte arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putByte(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, byte[]). */
    public Intent putExtra(String arg0, byte[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putByteArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, char). */
    public Intent putExtra(String arg0, char arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putChar(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, char[]). */
    public Intent putExtra(String arg0, char[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putCharArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, double). */
    public Intent putExtra(String arg0, double arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putDouble(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, double[]). */
    public Intent putExtra(String arg0, double[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putDoubleArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, float). */
    public Intent putExtra(String arg0, float arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putFloat(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, float[]). */
    public Intent putExtra(String arg0, float[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putFloatArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, int). */
    public Intent putExtra(String arg0, int arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putInt(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, int[]). */
    public Intent putExtra(String arg0, int[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putIntArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, Serializable). */
    public Intent putExtra(String arg0, Serializable arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putSerializable(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, CharSequence): lazily creates mExtras. */
    public Intent putExtra(String arg0, CharSequence arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putCharSequence(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, CharSequence[]). */
    public Intent putExtra(String arg0, CharSequence[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putCharSequenceArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, String): lazily creates mExtras. */
    public Intent putExtra(String arg0, String arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putString(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, String[]). */
    public Intent putExtra(String arg0, String[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putStringArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, long). */
    public Intent putExtra(String arg0, long arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putLong(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, long[]). */
    public Intent putExtra(String arg0, long[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putLongArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, short). */
    public Intent putExtra(String arg0, short arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putShort(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtra(String, short[]). */
    public Intent putExtra(String arg0, short[] arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putShortArray(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putExtras(Intent): copy the target's extras. */
    public Intent putExtras(Intent arg0) {
        return putExtras(arg0.getExtras());
    }

    /** AOSP Intent.putExtras(Bundle): lazily creates mExtras, then copies. */
    public Intent putExtras(Bundle arg0) {
        if (arg0 != null) {
            if (mExtras == null) {
                mExtras = new Bundle(arg0);
            } else {
                mExtras.putAll(arg0);
            }
        }
        return this;
    }

    /** AOSP Intent.putIntegerArrayListExtra. */
    public Intent putIntegerArrayListExtra(String arg0, ArrayList<Integer> arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putIntegerArrayList(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putParcelableArrayListExtra. */
    public Intent putParcelableArrayListExtra(String arg0,
            ArrayList<? extends Parcelable> arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putParcelableArrayList(arg0, arg1);
        return this;
    }

    /** AOSP Intent.putStringArrayListExtra. */
    public Intent putStringArrayListExtra(String arg0, ArrayList<String> arg1) {
        if (mExtras == null) {
            mExtras = new Bundle();
        }
        mExtras.putStringArrayList(arg0, arg1);
        return this;
    }

    public void readFromParcel(Parcel arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->readFromParcel(Landroid/os/Parcel;)V");
    }

    /** AOSP Intent.removeCategory. */
    public void removeCategory(String arg0) {
        if (mCategories != null) {
            mCategories.remove(arg0);
        }
    }

    /** AOSP Intent.removeExtra. */
    public void removeExtra(String arg0) {
        if (mExtras != null) {
            mExtras.remove(arg0);
        }
    }

    /** AOSP Intent.removeFlags: clear the given bits. */
    public void removeFlags(int arg0) {
        mFlags &= ~arg0;
    }

    public void removeLaunchSecurityProtection() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->removeLaunchSecurityProtection()V");
    }

    public Intent replaceExtras(Intent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->replaceExtras(Landroid/content/Intent;)Landroid/content/Intent;");
    }

    public Intent replaceExtras(Bundle arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->replaceExtras(Landroid/os/Bundle;)Landroid/content/Intent;");
    }

    /**
     * AOSP Intent.resolveActivity: the explicit component, else the installed
     * activity table's best match. Only same-app targets resolve on the shell.
     */
    public ComponentName resolveActivity(PackageManager arg0) {
        if (mComponent != null) {
            return mComponent;
        }
        tartine.fw.ActivityTaskManager.ResolvedActivity resolved =
                tartine.fw.ActivityTaskManager.resolve(this);
        return resolved == null ? null : new ComponentName(
                tartine.fw.ActivityTaskManager.packageName(),
                resolved.className());
    }

    public ActivityInfo resolveActivityInfo(PackageManager arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->resolveActivityInfo(Landroid/content/pm/PackageManager;I)Landroid/content/pm/ActivityInfo;");
    }

    /**
     * AOSP Intent.resolveType: the explicit MIME type wins; a content URI
     * otherwise asks its provider for the type.
     */
    public String resolveType(ContentResolver arg0) {
        if (mType != null) {
            return mType;
        }
        if (mData != null && ContentResolver.SCHEME_CONTENT.equals(
                mData.getScheme())) {
            return arg0.getType(mData);
        }
        return null;
    }

    /** AOSP Intent.resolveType(Context): use the context's resolver. */
    public String resolveType(Context arg0) {
        return resolveType(arg0.getContentResolver());
    }

    /**
     * AOSP Intent.resolveTypeIfNeeded: explicit intents never consult the
     * resolver, which keeps ordinary broadcast matching provider-free.
     */
    public String resolveTypeIfNeeded(ContentResolver arg0) {
        return mComponent != null ? mType : resolveType(arg0);
    }

    /** AOSP Intent.setAction: intern the non-null action to save memory. */
    public Intent setAction(String arg0) {
        mAction = arg0 != null ? arg0.intern() : null;
        return this;
    }

    /** AOSP Intent.setClass(Context, Class): explicit component. */
    public Intent setClass(Context arg0, Class<?> arg1) {
        mComponent = new ComponentName(arg0, arg1);
        return this;
    }

    /** AOSP Intent.setClassName(Context, String). */
    public Intent setClassName(Context arg0, String arg1) {
        mComponent = new ComponentName(arg0, arg1);
        return this;
    }

    /** AOSP Intent.setClassName(String, String). */
    public Intent setClassName(String arg0, String arg1) {
        mComponent = new ComponentName(arg0, arg1);
        return this;
    }

    /** AOSP Intent.setClipData: plain field store. */
    public void setClipData(ClipData arg0) {
        mClipData = arg0;
    }

    /** AOSP Intent.setComponent: plain field store. */
    public Intent setComponent(ComponentName arg0) {
        mComponent = arg0;
        return this;
    }

    /** AOSP Intent.setData: the data URI. */
    public Intent setData(Uri arg0) {
        mData = arg0;
        mType = null;
        return this;
    }

    /** AOSP Intent.setDataAndNormalize: setData + normalizeMimeType(null). */
    public Intent setDataAndNormalize(Uri arg0) {
        return setData(arg0);
    }

    /** AOSP Intent.setDataAndType: data URI plus MIME type. */
    public Intent setDataAndType(Uri arg0, String arg1) {
        mData = arg0;
        mType = arg1;
        return this;
    }

    /** AOSP Intent.setDataAndTypeAndNormalize: normalize the MIME type. */
    public Intent setDataAndTypeAndNormalize(Uri arg0, String arg1) {
        return setDataAndType(arg0, normalizeMimeType(arg1));
    }

    public void setExtrasClassLoader(ClassLoader arg0) {
        // AOSP: the extras bundle carries the unmarshalling loader; intents
        // without extras have nothing to update (a later putExtras keeps the
        // bundle's own loader).
        if (mExtras != null) {
            mExtras.setClassLoader(arg0);
        }
    }

    /** AOSP Intent.setFlags: replace the flag word. */
    public Intent setFlags(int arg0) {
        mFlags = arg0;
        return this;
    }

    public Intent setIdentifier(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->setIdentifier(Ljava/lang/String;)Landroid/content/Intent;");
    }

    /** AOSP Intent.setPackage: restrict implicit resolution to one package. */
    public Intent setPackage(String arg0) {
        mPackage = arg0;
        return this;
    }

    public void setSelector(Intent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->setSelector(Landroid/content/Intent;)V");
    }

    public void setSourceBounds(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->setSourceBounds(Landroid/graphics/Rect;)V");
    }

    /** AOSP Intent.setType: plain field store. */
    public Intent setType(String arg0) {
        mType = arg0;
        return this;
    }

    /** AOSP Intent.setTypeAndNormalize. */
    public Intent setTypeAndNormalize(String arg0) {
        return setType(normalizeMimeType(arg0));
    }

    /** AOSP Intent.toString: the launch-relevant fields (no extras dump). */
    public String toString() {
        StringBuilder b = new StringBuilder("Intent {");
        if (mAction != null) {
            b.append(" act=").append(mAction);
        }
        if (mCategories != null) {
            b.append(" cat=").append(mCategories);
        }
        if (mData != null) {
            b.append(" dat=").append(mData);
        }
        if (mType != null) {
            b.append(" typ=").append(mType);
        }
        if (mFlags != 0) {
            b.append(" flg=0x").append(Integer.toHexString(mFlags));
        }
        if (mPackage != null) {
            b.append(" pkg=").append(mPackage);
        }
        if (mComponent != null) {
            b.append(" cmp=").append(mComponent.flattenToShortString());
        }
        if (mExtras != null) {
            b.append(" (has extras)");
        }
        return b.append(" }").toString();
    }

    public String toURI() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->toURI()Ljava/lang/String;");
    }

    public String toUri(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->toUri(I)Ljava/lang/String;");
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/Intent;->writeToParcel(Landroid/os/Parcel;I)V");
    }
    }
