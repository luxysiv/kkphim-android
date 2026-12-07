package com.kkphim.app.data

import android.content.Context
import com.kkphim.app.data.local.LocalStore
import com.kkphim.app.data.remote.Network
import com.kkphim.app.data.repo.MovieRepository

class AppContainer(context: Context) {
    val repository = MovieRepository(Network.api)
    val localStore = LocalStore(context)
}
