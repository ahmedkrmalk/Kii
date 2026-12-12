package com.datavault.explorer

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var header: TextView
    private lateinit var pathView: TextView
    private lateinit var list: LinearLayout
    private lateinit var chooseButton: Button
    private var root: DocumentFile? = null
    private var current: DocumentFile? = null
    private val pathNames = mutableListOf<DocumentFile>()

    companion object {
        private const val PICK_ANDROID_TREE = 4102
        private const val PREFS = "datavault"
        private const val TREE_URI = "tree_uri"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(TREE_URI, null)
        if (saved != null) {
            try {
                val uri = Uri.parse(saved)
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                root = DocumentFile.fromTreeUri(this, uri)
                current = root
                showDirectory()
            } catch (_: Exception) {
                showWelcome()
            }
        } else showWelcome()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 30, 28, 36)
            setBackgroundColor(0xFFF4F7FC.toInt())
        }
        scroll.addView(page)
        setContentView(scroll)

        header = TextView(this).apply {
            text = "DataVault"
            textSize = 29f
            setTextColor(0xFF102A56.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        page.addView(header)

        page.addView(TextView(this).apply {
            text = "مستعرض ملفات واتساب وماسنجر"
            textSize = 16f
            setTextColor(0xFF536782.toInt())
            setPadding(0, 5, 0, 18)
        })

        chooseButton = Button(this).apply {
            text = "اختيار مجلد Android"
            setOnClickListener { chooseAndroidFolder() }
        }
        page.addView(chooseButton, match())

        page.addView(Button(this).apply {
            text = "الرجوع للمجلد السابق"
            setOnClickListener { goUp() }
        }, match())

        pathView = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFF64748B.toInt())
            setPadding(0, 12, 0, 12)
        }
        page.addView(pathView)

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(list)

        page.addView(TextView(this).apply {
            text = "مهم: التطبيق يستعرض الملفات في مواقعها الأصلية ولا ينسخها أو ينقلها أو يحذفها. صلاحيات Android الحديثة قد تمنع فتح Android/data و Android/obb."
            textSize = 12f
            setTextColor(0xFF9A4B24.toInt())
            setPadding(0, 22, 0, 0)
        })
    }

    private fun match() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 8 }

    private fun chooseAndroidFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
        }
        startActivityForResult(intent, PICK_ANDROID_TREE)
    }

    @Deprecated("Use Activity Result API in a future update")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_ANDROID_TREE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(TREE_URI, uri.toString()).apply()
                root = DocumentFile.fromTreeUri(this, uri)
                current = root
                pathNames.clear()
                showDirectory()
            } catch (e: Exception) {
                toast("تعذر حفظ صلاحية المجلد: ${e.message}")
            }
        }
    }

    private fun showWelcome() {
        pathView.text = "اختر مجلد Android من وحدة التخزين الداخلية للبدء."
        list.removeAllViews()
        addInfo("بعد الاختيار ستظهر المجلدات المتاحة مثل media وdata وobb، بحسب ما يسمح به إصدار أندرويد.")
    }

    private fun showDirectory() {
        val dir = current ?: return
        list.removeAllViews()
        pathView.text = "المسار: " + (pathNames.map { it.name } + (dir.name ?: "Android"))
            .joinToString(" / ")
        val children = try {
            dir.listFiles().sortedWith(compareBy<DocumentFile>({ !it.isDirectory }, { it.name?.lowercase(Locale.ROOT) ?: "" }))
        } catch (_: Exception) {
            emptyList()
        }
        if (children.isEmpty()) addInfo("لا توجد عناصر قابلة للعرض هنا، أو أن النظام يمنع الوصول إلى هذا المجلد.")
        children.forEach { file ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(14, 12, 14, 12)
                setBackgroundColor(0xFFFFFFFF.toInt())
            }
            val icon = TextView(this).apply {
                text = if (file.isDirectory) "📁" else iconFor(file.name ?: "")
                textSize = 25f
                setPadding(0, 0, 14, 0)
            }
            row.addView(icon)
            val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; weightSum = 1f }
            details.addView(TextView(this).apply {
                text = file.name ?: "(بدون اسم)"
                textSize = 15f
                setTextColor(0xFF172B4D.toInt())
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            val meta = if (file.isDirectory) "مجلد" else {
                val size = try { file.length() } catch (_: Exception) { 0L }
                "${humanSize(size)} • ${dateText(file.lastModified())}"
            }
            details.addView(TextView(this).apply {
                text = meta
                textSize = 11f
                setTextColor(0xFF718096.toInt())
            })
            row.addView(details, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.setOnClickListener {
                if (file.isDirectory) {
                    pathNames.add(dir)
                    current = file
                    showDirectory()
                } else openFile(file)
            }
            list.addView(row, match())
        }
    }

    private fun goUp() {
        if (pathNames.isNotEmpty()) {
            current = pathNames.removeAt(pathNames.lastIndex)
            showDirectory()
        } else showWelcome()
    }

    private fun openFile(file: DocumentFile) {
        try {
            val mime = contentResolver.getType(file.uri) ?: mimeFromName(file.name ?: "")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(file.uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "فتح الملف"))
        } catch (_: Exception) {
            toast("لا يوجد تطبيق مناسب لفتح هذا الملف.")
        }
    }

    private fun iconFor(name: String): String {
        val n = name.lowercase(Locale.ROOT)
        return when {
            n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") -> "🖼️"
            n.endsWith(".mp4") || n.endsWith(".3gp") || n.endsWith(".mkv") -> "🎬"
            n.endsWith(".opus") || n.endsWith(".ogg") || n.endsWith(".mp3") || n.endsWith(".m4a") -> "🎵"
            n.endsWith(".pdf") || n.endsWith(".doc") || n.endsWith(".txt") -> "📄"
            n.contains("crypt") || n.endsWith(".db") || n.endsWith(".sqlite") -> "🔐"
            else -> "📦"
        }
    }

    private fun mimeFromName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4", "3gp" -> "video/*"
            "mp3", "m4a", "ogg", "opus" -> "audio/*"
            "pdf" -> "application/pdf"
            else -> "*/*"
        }
    }

    private fun humanSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
    }

    private fun dateText(time: Long): String =
        if (time > 0) DateFormat.getDateInstance(DateFormat.SHORT).format(Date(time)) else ""

    private fun addInfo(message: String) {
        list.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(0xFF64748B.toInt())
            setPadding(12, 18, 12, 18)
        })
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
