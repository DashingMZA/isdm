// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core.media.muxer.transmux.ts

/** Thrown when an audio/video stream uses a codec the native transmuxer can't handle; the mux fails. */
class UnsupportedCodecException(message: String) : Exception(message)
