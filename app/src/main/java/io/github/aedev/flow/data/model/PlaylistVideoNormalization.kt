package io.github.aedev.flow.data.model

/** Keeps playlist rows representable by Flow's ID-keyed Room and Compose list paths. */
internal fun List<Video>.normalizePlaylistVideos(): List<Video> =
    asSequence()
        .filter { it.id.isNotBlank() }
        .distinctBy { it.id }
        .toList()
