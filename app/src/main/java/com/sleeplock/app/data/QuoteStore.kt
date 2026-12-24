package com.sleeplock.app.data

import android.content.Context
import kotlin.random.Random

/** 拦截页文案库：默认 20 条，可增删。 */
class QuoteStore(context: Context) {

    private val sp = context.getSharedPreferences("quotes", Context.MODE_PRIVATE)

    val quotes: MutableList<String>
        get() = (sp.getStringSet(KEY_SET, null) ?: DEFAULT).toMutableList()

    fun add(quote: String) {
        val next = quotes.apply { add(quote.trim()) }
        sp.edit().putStringSet(KEY_SET, next.toSet()).apply()
    }

    fun remove(quote: String) {
        val next = quotes.filterNot { it == quote }
        sp.edit().putStringSet(KEY_SET, next.toSet()).apply()
    }

    fun random(): String {
        val list = quotes
        return if (list.isEmpty()) DEFAULT.first() else list[Random.nextInt(list.size)]
    }

    companion object {
        private const val KEY_SET = "quote_set"

        val DEFAULT: List<String> = listOf(
            "你真的要玩手机嘛！！！该睡觉了宝宝",
            "夜已深，放下手机，让眼睛和大脑都休息一下吧。",
            "明天还有更重要的事情等你，现在就睡吧。",
            "手机的蓝光正在偷走你的睡眠，关掉它。",
            "再玩半小时，明天你会后悔一小时。",
            "睡眠是最高效的充电，别浪费在屏幕上。",
            "宝宝，现在是你和枕头的时间。",
            "夜深了，手机也需要休息，你也一样。",
            "你今天的努力已经够了，剩下的交给睡眠。",
            "熬夜一时爽，起床火葬场——该睡了！",
            "把手机放下，闭上眼睛，晚安。",
            "真正的勇士，敢于在深夜放下手机。",
            "你的黑眼圈正在抗议，快去睡觉！",
            "梦里什么都有，但是先得睡着。",
            "守护睡眠，从放下手机开始。",
            "现在是 00:00 困难模式，请选择睡觉。",
            "月亮都困了，你还不睡吗？",
            "早睡一小时，明天精神百倍。",
            "你困了，手机也累了，各回各家。",
            "晚安，世界。晚安，你。",
        )
    }
}