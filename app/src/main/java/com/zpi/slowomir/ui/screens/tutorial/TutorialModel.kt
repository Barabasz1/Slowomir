package com.zpi.slowomir.ui.screens.tutorial

import androidx.annotation.StringRes
import com.zpi.slowomir.R

enum class TutorialStepType {
    WAKE_WORD,
    GESTURES,
    NAVIGATION,
    LABELS,
    GRID,
    MEDIA,
    PHONE,
    TEXT_EDIT,
    MACROS,
    PREDICTION,
}

data class TutorialPageData(
    val id: TutorialStepType,
    @StringRes val titleRes: Int,
    @StringRes val hintRes: Int,
    val sequenceStepsRes: List<Int> = emptyList(),
    val commandChipsRes: List<Int> = emptyList(),
)

val tutorialPages: List<TutorialPageData> = listOf(
    TutorialPageData(
        id = TutorialStepType.WAKE_WORD,
        titleRes = R.string.tutorial_wake_title,
        hintRes = R.string.tutorial_wake_hint,
        commandChipsRes = listOf(
            R.string.tutorial_cmd_slowomir,
            R.string.tutorial_cmd_sleep,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.GESTURES,
        titleRes = R.string.tutorial_gestures_title,
        hintRes = R.string.tutorial_gestures_hint,
        commandChipsRes = listOf(
            R.string.tutorial_cmd_scroll_vertical,
            R.string.tutorial_cmd_scroll_horizontal,
            R.string.tutorial_cmd_zoom,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.NAVIGATION,
        titleRes = R.string.tutorial_nav_title,
        hintRes = R.string.tutorial_nav_hint,
        commandChipsRes = listOf(
            R.string.tutorial_cmd_back,
            R.string.tutorial_cmd_home,
            R.string.tutorial_cmd_recent,
            R.string.tutorial_cmd_apps,
            R.string.tutorial_cmd_open_app,
            R.string.tutorial_cmd_notifications,
            R.string.tutorial_cmd_quick_settings,
            R.string.tutorial_cmd_screenshot,
            R.string.tutorial_cmd_lock,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.LABELS,
        titleRes = R.string.tutorial_labels_title,
        hintRes = R.string.tutorial_labels_hint,
        sequenceStepsRes = listOf(
            R.string.tutorial_labels_seq_1,
            R.string.tutorial_labels_seq_2,
        ),
        commandChipsRes = listOf(
            R.string.tutorial_cmd_tap_start,
            R.string.tutorial_cmd_hold_name,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.GRID,
        titleRes = R.string.tutorial_grid_title,
        hintRes = R.string.tutorial_grid_hint,
        sequenceStepsRes = listOf(
            R.string.tutorial_grid_seq_1,
            R.string.tutorial_grid_seq_2,
            R.string.tutorial_grid_seq_3,
            R.string.tutorial_grid_seq_4,
        ),
        commandChipsRes = listOf(
            R.string.tutorial_cmd_undivide,
            R.string.tutorial_cmd_hide_grid,
            R.string.tutorial_cmd_grid_adjust,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.MEDIA,
        titleRes = R.string.tutorial_media_title,
        hintRes = R.string.tutorial_media_hint,
        commandChipsRes = listOf(
            R.string.tutorial_cmd_volume_up,
            R.string.tutorial_cmd_volume_down,
            R.string.tutorial_cmd_play_pause,
            R.string.tutorial_cmd_tracks,
            R.string.tutorial_cmd_seek,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.PHONE,
        titleRes = R.string.tutorial_phone_title,
        hintRes = R.string.tutorial_phone_hint,
        commandChipsRes = listOf(
            R.string.tutorial_cmd_call,
            R.string.tutorial_cmd_sms,
            R.string.tutorial_cmd_answer_decline,
            R.string.tutorial_cmd_end_call,
            R.string.tutorial_cmd_speaker,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.TEXT_EDIT,
        titleRes = R.string.tutorial_text_title,
        hintRes = R.string.tutorial_text_hint,
        sequenceStepsRes = listOf(
            R.string.tutorial_text_seq_1,
            R.string.tutorial_text_seq_2,
            R.string.tutorial_text_seq_3,
            R.string.tutorial_text_seq_4,
            R.string.tutorial_text_seq_5,
        ),
        commandChipsRes = listOf(
            R.string.tutorial_cmd_keyboard,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.MACROS,
        titleRes = R.string.tutorial_macros_title,
        hintRes = R.string.tutorial_macros_hint,
        sequenceStepsRes = listOf(
            R.string.tutorial_macros_seq_1,
            R.string.tutorial_macros_seq_2,
            R.string.tutorial_macros_seq_3,
            R.string.tutorial_macros_seq_4,
        ),
        commandChipsRes = listOf(
            R.string.tutorial_cmd_macro_undo,
        ),
    ),
    TutorialPageData(
        id = TutorialStepType.PREDICTION,
        titleRes = R.string.tutorial_prediction_title,
        hintRes = R.string.tutorial_prediction_hint,
        commandChipsRes = listOf(
            R.string.tutorial_cmd_yes,
            R.string.tutorial_cmd_no,
        ),
    ),
)
