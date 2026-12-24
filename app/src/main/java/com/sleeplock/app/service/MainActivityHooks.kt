package com.sleeplock.app.service

import com.sleeplock.app.MainActivity

/** 供非 Activity 代码引用 MainActivity 常量，避免循环 import 问题。 */
object MainActivityHooks {
    fun activityClass(): Class<*> = MainActivity::class.java

    fun showInterceptAction(): String = MainActivity.ACTION_SHOW_INTERCEPT
}