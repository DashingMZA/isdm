// Copyright 2026 Subhra Das Gupta

package isdm.core.media.muxer.transmux.ts

/** Thrown when an audio/video stream uses a codec the native transmuxer can't handle; the mux fails. */
class UnsupportedCodecException(message: String) : Exception(message)
