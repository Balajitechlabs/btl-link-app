package com.balajitechlabs.btllink.ipc

import android.net.Uri

object BtlPluginContract {
    const val PLUGIN_PACKAGE = "com.balajitechlabs.btllink"
    const val AUTHORITY = "com.balajitechlabs.btllink.plugin"

    val STATE_URI: Uri = Uri.parse("content://$AUTHORITY/state")
    val HISTORY_URI: Uri = Uri.parse("content://$AUTHORITY/history")
    val SETTINGS_URI: Uri = Uri.parse("content://$AUTHORITY/settings")

    const val METHOD_GET_STATE = "get_state"
    const val METHOD_SET_SETTING = "set_setting"
    const val METHOD_SHORTEN = "shorten"
    const val METHOD_CHECK_ALIAS = "check_alias"
    const val METHOD_REFRESH_STATUSES = "refresh_statuses"
    const val METHOD_DELETE_LINK = "delete_link"
    const val METHOD_CLEAR_ALL = "clear_all"

    const val SETTING_DEFAULT_EXPIRATION = "default_expiration"
    const val SETTING_AUTO_STRIP_TRACKING = "auto_strip_tracking"
    const val SETTING_AUTO_COPY = "auto_copy"
    const val SETTING_NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val SETTING_SHOW_IN_SHARE_SHEET = "show_in_share_sheet"
    const val SETTING_SHOW_HISTORY_IN_SHARE_SHEET = "show_history_in_share_sheet"
    const val SETTING_SHARE_SHEET_SIMPLE_MODE = "share_sheet_simple_mode"

    const val EXTRA_OK = "ok"
    const val EXTRA_HISTORY_JSON = "history_json"
    const val EXTRA_SHORT_URL = "short_url"
    const val EXTRA_ALIAS_STATUS = "alias_status"
    const val EXTRA_ERROR_TYPE = "error_type"
    const val EXTRA_ERROR_MESSAGE = "error_message"
    const val EXTRA_ERROR_SLUG = "error_slug"
    const val EXTRA_ERROR_OFFLINE = "error_offline"

    const val EXTRA_URL = "url"
    const val EXTRA_EXPIRATION = "expiration"
    const val EXTRA_ALIAS = "alias"
    const val EXTRA_PASSCODE = "passcode"
    const val EXTRA_STRIP_TRACKING = "strip_tracking"
    const val EXTRA_ITEM_ID = "item_id"
    const val EXTRA_SETTING_KEY = "setting_key"
    const val EXTRA_SETTING_BOOL = "setting_bool"
    const val EXTRA_SETTING_STRING = "setting_string"
}
