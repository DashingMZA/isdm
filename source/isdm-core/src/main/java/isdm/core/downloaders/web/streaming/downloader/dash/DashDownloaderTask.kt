// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core.downloaders.web.streaming.downloader.dash

import isdm.core.CoreConfig
import isdm.core.downloaders.*
import isdm.core.downloaders.web.http.ChunkStatus
import isdm.core.downloaders.web.loadDashState
import isdm.core.downloaders.web.saveState
import isdm.core.downloaders.web.streaming.downloader.DashTaskContext
import isdm.core.downloaders.web.streaming.downloader.SUBS_TAG
import isdm.core.downloaders.web.streaming.downloader.StreamingChunk
import isdm.core.downloaders.web.streaming.downloader.StreamingDownloaderTask
import isdm.core.media.muxer.Muxer
import isdm.core.media.muxer.MuxContainer
import isdm.core.network.http.PoolingHttpClient
import isdm.core.util.CoreUtils
import java.util.concurrent.atomic.AtomicReference

fun makeContext(
    taskInfo: DashDownloadTaskInfo, http: PoolingHttpClient, host: DownloadHost, configDir: String,
): DashTaskContext {
    loadDashState(id = taskInfo.id, configDir = configDir, http = http, host = host).onSuccess { return it }
    return DashTaskContext(
        id = taskInfo.id,
        chunks = taskInfo.audioSegments.mapIndexed { index, s ->
            StreamingChunk(
                id = CoreUtils.uniqueId(),
                sequence = index.toLong(),
                status = AtomicReference(ChunkStatus.Ready),
                url = s.url.toString(),
                keyUrl = null,
                iv = null,
                byteRange = s.range,
                tag = "AUDIO",
                error = AtomicReference(null),
                fileHandle = AtomicReference(null),
                encrypted = false,
                duration = s.duration,
                init = s.init,
            )
        } + taskInfo.videoSegments.mapIndexed { index, s ->
            StreamingChunk(
                id = CoreUtils.uniqueId(),
                sequence = index.toLong(),
                status = AtomicReference(ChunkStatus.Ready),
                url = s.url.toString(),
                keyUrl = null,
                iv = null,
                byteRange = s.range,
                tag = "VIDEO",
                error = AtomicReference(null),
                fileHandle = AtomicReference(null),
                encrypted = false,
                duration = s.duration,
                init = s.init,
            )
        } + taskInfo.subtitles.take(1).flatMap { it.segments }.mapIndexed { index, s ->
            StreamingChunk(
                id = CoreUtils.uniqueId(),
                sequence = index.toLong(),
                status = AtomicReference(ChunkStatus.Ready),
                url = s.url.toString(),
                keyUrl = null,
                iv = null,
                byteRange = s.range,
                tag = SUBS_TAG,
                error = AtomicReference(null),
                fileHandle = AtomicReference(null),
                encrypted = false
            )
        },
        httpClient = http,
        downloadHost = host,
        tempFolder = taskInfo.tempDir,
        tempFileName = "${taskInfo.id}.mp4",
        url = taskInfo.url,
        headers = taskInfo.headers,
        cookie = taskInfo.cookie,
        audioMime = taskInfo.audioMime,
        videoMime = taskInfo.videoMime,
        hasSeparateStreams = true,
    )
}

//fun loadContext(
//    id: Long,
//    configDir: String,
//    http: PoolingHttpClient,
//    host: DownloadHost,
//) = loadDashState(id = id, configDir = configDir, http = http, host = host).getOrThrow()

class DashDownloaderTask : StreamingDownloaderTask {
//    constructor(
//        id: Long,
//        configDir: String,
//        http: PoolingHttpClient,
//        host: DownloadHost,
//        muxer: Muxer,
//        config: CoreConfig
//    ) : super(
//        loadContext(id, configDir, http, host),
//        configDir,
//        muxer,
//        config
//    )

    constructor(
        taskInfo: DashDownloadTaskInfo,
        http: PoolingHttpClient,
        muxer: Muxer,
        host: DownloadHost,
        configDir: String,
        config: CoreConfig
    ) : super(
        makeContext(taskInfo, http, host, configDir), configDir, muxer, config, taskInfo.maxPiece,
        taskInfo.subtitles.firstOrNull()
    )

    override fun initDownload(): DownloadStatusInfo.InitInfo? {
        return DownloadStatusInfo.InitInfo(
            id = context.id,
            url = (context as DashTaskContext).url,
            isRedirect = false,
            fileSize = null,
            contentDisposition = null,
            contentType = null,
            videoExt = fileExt()
        )
    }

    /** The part file's extension: the container the MIME types suggest; the mux may still choose another. */
    override fun fileExt(): String =
        "." + (context as DashTaskContext).let { MuxContainer.forStreams(it.videoMime, it.audioMime) }

    override fun downloadType(): DownloadType = DownloadType.Dash

    override fun saveContext() {
        synchronized(this) {
            saveState(context as DashTaskContext, configDir)
        }
    }

    override fun isIndependentSegment() = false

    override fun postProcessChunks() {
        //NO op
    }
}