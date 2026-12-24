package com.sleeplock.core.enforce

/** 一晚的结果：SUCCESS 完成任务解锁，BREACH 使用紧急出口/再玩超时破戒。 */
enum class NightOutcome { SUCCESS, BREACH }