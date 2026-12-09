package com.gymlog.app

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.crossfade
import com.gymlog.app.data.GymRepository
import com.gymlog.app.data.catalog.ExerciseCatalogDatabase
import com.gymlog.app.data.workout.UserWorkoutDatabase

class GymLogApp : Application(), SingletonImageLoader.Factory {

    lateinit var repository: GymRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val catalogDb = ExerciseCatalogDatabase.getInstance(this)
        val workoutDb = UserWorkoutDatabase.getInstance(this)
        repository = GymRepository(catalogDb.exerciseDao(), workoutDb.workoutDao())
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }
}
