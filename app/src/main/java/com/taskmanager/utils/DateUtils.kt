package com.taskmanager.utils

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Utility functions cho xử lý ngày giờ.
 * Tương ứng với parseDateTime() và format patterns trong TaskDAO.java.
 */
object DateUtils {

    private val DB_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val INPUT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    /**
     * Parse string ISO thành LocalDateTime để hiển thị.
     */
    fun parseIso(dateStr: String?): LocalDateTime? {
        if (dateStr.isNullOrEmpty()) return null
        return try {
            LocalDateTime.parse(dateStr, DB_FORMATTER)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Format LocalDateTime thành chuỗi hiển thị thân thiện.
     * Ví dụ: "15/01/2026 09:00"
     */
    fun formatDisplay(dateStr: String?): String {
        val dt = parseIso(dateStr) ?: return ""
        return dt.format(DISPLAY_FORMATTER)
    }

    /**
     * Format cho input field (yyyy-MM-ddTHH:mm).
     */
    fun formatForInput(dateStr: String?): String {
        val dt = parseIso(dateStr) ?: return ""
        return dt.format(INPUT_FORMATTER)
    }

    /**
     * Parse từ input field thành ISO string lưu vào DB.
     */
    fun parseFromInput(inputStr: String): String? {
        if (inputStr.isEmpty()) return null
        return try {
            val dt = LocalDateTime.parse(inputStr, INPUT_FORMATTER)
            dt.format(DB_FORMATTER)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Lấy ISO string của thời điểm hiện tại.
     */
    fun nowIso(): String = LocalDateTime.now().format(DB_FORMATTER)
}
