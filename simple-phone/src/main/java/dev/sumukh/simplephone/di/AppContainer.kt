package dev.sumukh.simplephone.di

import android.content.Context

/** Manual dependency container. Feature dependencies are added as modules land. */
class AppContainer(
    context: Context,
) {
    val appContext: Context = context.applicationContext
}
