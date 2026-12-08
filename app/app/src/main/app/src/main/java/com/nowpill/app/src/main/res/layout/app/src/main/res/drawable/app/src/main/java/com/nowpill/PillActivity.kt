package com.nowpill

import android.app.Activity
import android.content.Intent
import android.media.session.MediaController
import android.media.session.MediaMetadata
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView

class PillActivity : Activity() {

    private var ctl: MediaController? = null
    private val handler = Handler(Looper.getMainLooper())
    private val closer = Runnable { finish() }

    private lateinit var titleView: TextView
    private lateinit var artistView: TextView
    private lateinit var playView: TextView

    private val cb = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            refresh()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pill)

        titleView = findViewById(R.id.title)
        artistView = findViewById(R.id.artist)
        playView = findViewById(R.id.btnPlay)

        findViewById<TextView>(R.id.btnPrev).setOnClickListener {
            ctl?.transportControls?.skipToPrevious()
            restartTimer()
        }
        playView.setOnClickListener {
            val playing = ctl?.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) ctl?.transportControls?.pause()
            else ctl?.transportControls?.play()
            restartTimer()
        }
        findViewById<TextView>(R.id.btnNext).setOnClickListener {
            ctl?.transportControls?.skipToNext()
            restartTimer()
        }
        findViewById<android.view.View>(R.id.root).setOnClickListener {
            finish()
        }

        bind()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        bind()
    }

    private fun bind() {
        ctl?.unregisterCallback(cb)
        ctl = MediaListener.controller
        val c = ctl
        if (c == null) {
            finish()
            return
        }
        c.registerCallback(cb)
        refresh()
        restartTimer()
    }

    private fun refresh() {
        val c = ctl ?: return
        val md = c.metadata
        titleView.text = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Unknown"
        artistView.text = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        playView.text = if (playing) "⏸" else "▶"
    }

    private fun restartTimer() {
        handler.removeCallbacks(closer)
        handler.postDelayed(closer, 8000)
    }

    override fun onDestroy() {
        handler.removeCallbacks(closer)
        ctl?.unregisterCallback(cb)
        super.onDestroy()
    }
}
