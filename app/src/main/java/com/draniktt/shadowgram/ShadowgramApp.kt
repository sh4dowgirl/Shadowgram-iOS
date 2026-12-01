package com.draniktt.shadowgram

import android.app.Application

class ShadowgramApp : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }

    override fun onTerminate() {
        graph.shutdown()
        super.onTerminate()
    }
}
