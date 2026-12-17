package com.rejowan.pdfreaderpro.data.mapper

import com.rejowan.pdfreaderpro.presentation.screens.reader.PointerShapeType
import com.rejowan.pdfreaderpro.presentation.screens.reader.TeacherPointerShape
import org.json.JSONArray
import org.json.JSONObject

const val ANNOTATION_TYPE_POINTER_SHAPE = "pointer_shape"

/**
 * Teacher drawing shapes (arrows, rectangles, circles, lines and text) are stored as a
 * single JSON array in one annotation row per PDF, so they survive app restarts and are
 * included in the PDF save/export flow. The annotations table schema is unchanged.
 */
fun encodePointerShapes(shapes: List<TeacherPointerShape>): String {
    val array = JSONArray()
    shapes.forEach { shape ->
        val obj = JSONObject()
        obj.put("id", shape.id)
        obj.put("pageNumber", shape.pageNumber)
        obj.put("type", shape.type.name)
        obj.put("startX", shape.startX.toDouble())
        obj.put("startY", shape.startY.toDouble())
        obj.put("endX", shape.endX.toDouble())
        obj.put("endY", shape.endY.toDouble())
        obj.put("color", shape.color)
        obj.put("strokeWidthDp", shape.strokeWidthDp.toDouble())
        obj.put("text", shape.text)
        array.put(obj)
    }
    return array.toString()
}

fun decodePointerShapes(raw: String?): List<TeacherPointerShape> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val type = runCatching {
                    PointerShapeType.valueOf(obj.optString("type", PointerShapeType.LINE.name))
                }.getOrDefault(PointerShapeType.LINE)
                add(
                    TeacherPointerShape(
                        id = obj.optLong("id", System.nanoTime()),
                        pageNumber = obj.optInt("pageNumber", 0),
                        type = type,
                        startX = obj.optDouble("startX", 0.5).toFloat(),
                        startY = obj.optDouble("startY", 0.5).toFloat(),
                        endX = obj.optDouble("endX", 0.5).toFloat(),
                        endY = obj.optDouble("endY", 0.5).toFloat(),
                        color = obj.optInt("color", 0xFFFF3B30.toInt()),
                        strokeWidthDp = obj.optDouble("strokeWidthDp", 4.0).toFloat(),
                        text = obj.optString("text", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
