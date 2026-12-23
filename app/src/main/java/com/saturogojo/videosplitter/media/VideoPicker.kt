package com.saturogojo.videosplitter.media

import androidx.activity.result.contract.ActivityResultContracts

/** Picker contracts kept in one place so the app never asks for broad media storage access. */
object VideoPicker {
    val photoPickerRequest =
        androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)

    fun documentMimeTypes(): Array<String> = arrayOf("video/*")
}
