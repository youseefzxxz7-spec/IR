package com.youseef.irblaster

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private lateinit var status: TextView
    private lateinit var summary: TextView
    private lateinit var deviceList: LinearLayout
    private lateinit var copyButton: Button
    private var lastReport = ""
    private val permissionAction = "com.youseef.irblaster.USB_PERMISSION"

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                permissionAction -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    val device = usbDeviceExtra(intent)
                    status.text = if (granted && device != null)
                        "تم منح إذن USB. يمكننا الآن متابعة تحليل واجهات القطعة."
                    else "لم يتم منح إذن USB."
                    refreshDevices()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    status.text = "تم توصيل جهاز USB."
                    refreshDevices()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    status.text = "تم فصل جهاز USB."
                    refreshDevices()
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun usbDeviceExtra(intent: Intent): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        else intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.statusBarColor = 0xFF10131B.toInt()
        window.navigationBarColor = 0xFF10131B.toInt()
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        buildUi()
        val filter = IntentFilter().apply {
            addAction(permissionAction)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(usbReceiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(usbReceiver, filter)
        refreshDevices()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(22, 26, 22, 24)
            setBackgroundColor(0xFF10131B.toInt())
        }

        val brand = TextView(this).apply {
            text = "IR  •  مختبر الأشعة"
            textSize = 13f
            setTextColor(0xFF8FA8D8.toInt())
            gravity = Gravity.RIGHT
        }
        val title = TextView(this).apply {
            text = "مستكشف الأشعة تحت الحمراء"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 7, 0, 4)
        }
        val subtitle = TextView(this).apply {
            text = "فحص القطع المتصلة عبر USB وتحليل معلوماتها"
            textSize = 14f
            setTextColor(0xFF9EABC0.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 0, 0, 18)
        }
        val statusCard = panel()
        status = TextView(this).apply {
            text = "وصّل قطعة ELKSMART باستخدام محوّل OTG."
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 2, 0, 8)
        }
        summary = TextView(this).apply {
            text = "لم يبدأ الفحص بعد"
            textSize = 12f
            setTextColor(0xFF8FA8D8.toInt())
            gravity = Gravity.RIGHT
        }
        statusCard.addView(status)
        statusCard.addView(summary)

        val scan = Button(this).apply {
            text = "فحص أجهزة USB الآن"
            textSize = 15f
            setOnClickListener {
                status.text = "جارٍ فحص الأجهزة المتصلة..."
                refreshDevices()
            }
        }
        copyButton = Button(this).apply {
            text = "نسخ تقرير الفحص"
            isEnabled = false
            setOnClickListener { copyReport() }
        }

        val heading = TextView(this).apply {
            text = "الأجهزة المكتشفة"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 22, 0, 10)
        }
        deviceList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val note = TextView(this).apply {
            text = "ملاحظة: ظهور الجهاز هنا يؤكد أن أندرويد تعرّف عليه عبر USB، لكنه لا يعني أن الإرسال أو الاستقبال أصبح مدعوماً بعد. نحتاج أولاً إلى معرفة بروتوكول القطعة."
            textSize = 12f
            setTextColor(0xFF9EABC0.toInt())
            gravity = Gravity.RIGHT
            setPadding(2, 20, 2, 8)
        }

        root.addView(brand)
        root.addView(title)
        root.addView(subtitle)
        root.addView(statusCard, matchWrap())
        root.addView(scan, matchWrap(12))
        root.addView(copyButton, matchWrap(6))
        root.addView(heading)
        root.addView(deviceList)
        root.addView(note)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(17, 16, 17, 16)
        setBackgroundColor(0xFF202838.toInt())
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = top
        }

    private fun refreshDevices() {
        deviceList.removeAllViews()
        val devices = usbManager.deviceList.values.toList()
        summary.text = "عدد أجهزة USB: ${devices.size}"
        if (devices.isEmpty()) {
            addLine("لم يتم العثور على جهاز USB. تأكد من توصيل القطعة ومحوّل OTG.")
            lastReport = "تقرير فحص USB\nعدد الأجهزة: 0\nلم يتم العثور على جهاز متصل."
            copyButton.isEnabled = true
            status.text = "بانتظار توصيل القطعة."
            return
        }
        status.text = "تم اكتشاف ${devices.size} جهاز USB."
        lastReport = buildString {
            append("تقرير فحص USB\nعدد الأجهزة: ${devices.size}\n\n")
            devices.forEach { append(deviceReport(it)).append("\n\n") }
        }
        copyButton.isEnabled = true
        devices.forEach { addDeviceCard(it) }
    }

    private fun deviceReport(device: UsbDevice): String = buildString {
        append("اسم الجهاز: ${device.productName ?: device.deviceName}\n")
        append("مسار الجهاز: ${device.deviceName}\n")
        append("VID: 0x${device.vendorId.toString(16).uppercase()}\n")
        append("PID: 0x${device.productId.toString(16).uppercase()}\n")
        append("عدد الواجهات: ${device.interfaceCount}\n")
        append("إذن USB: ${if (usbManager.hasPermission(device)) "ممنوح" else "غير ممنوح"}\n")
        for (i in 0 until device.interfaceCount) {
            val usbInterface = device.getInterface(i)
            append("\nالواجهة ${i + 1}: الفئة ${usbInterface.interfaceClass}، الفرعية ${usbInterface.interfaceSubclass}، البروتوكول ${usbInterface.interfaceProtocol}\n")
            for (j in 0 until usbInterface.endpointCount) {
                val endpoint = usbInterface.getEndpoint(j)
                val direction = if (endpoint.direction == UsbConstants.USB_DIR_IN) "استقبال IN" else "إرسال OUT"
                val type = when (endpoint.type) {
                    UsbConstants.USB_ENDPOINT_XFER_CONTROL -> "تحكم"
                    UsbConstants.USB_ENDPOINT_XFER_ISOC -> "متزامن"
                    UsbConstants.USB_ENDPOINT_XFER_BULK -> "نقل جماعي"
                    UsbConstants.USB_ENDPOINT_XFER_INT -> "مقاطعة"
                    else -> "غير معروف"
                }
                append("  منفذ ${j + 1}: $direction، $type، العنوان ${endpoint.address}، الحد الأقصى للحزمة ${endpoint.maxPacketSize}\n")
            }
        }
    }

    private fun addDeviceCard(device: UsbDevice) {
        val card = panel()
        val details = TextView(this).apply {
            text = deviceReport(device)
            textSize = 13f
            gravity = Gravity.RIGHT
            setTextColor(0xFFFFFFFF.toInt())
        }
        val action = Button(this).apply {
            text = if (usbManager.hasPermission(device)) "إذن USB ممنوح" else "السماح بالوصول إلى USB"
            isEnabled = !usbManager.hasPermission(device)
            setOnClickListener { requestUsbPermission(device) }
        }
        val probe = Button(this).apply {
            text = "اختبار اتصال القطعة"
            isEnabled = usbManager.hasPermission(device)
            setOnClickListener { runHandshakeProbe(device, this) }
        }
        val learn = Button(this).apply {
            text = "تعلّم إشارة ريموت"
            isEnabled = usbManager.hasPermission(device) && device.vendorId == 0x045C && device.productId == 0x0195
            setOnClickListener { startLearning(device, this) }
        }
        val hasSavedSignal = !getSharedPreferences("ir_signals", Context.MODE_PRIVATE)
            .getString("last_signal", null).isNullOrBlank()
        val send = Button(this).apply {
            text = "إرسال آخر إشارة محفوظة"
            isEnabled = usbManager.hasPermission(device) && device.vendorId == 0x045C && device.productId == 0x0195 && hasSavedSignal
            setOnClickListener {
                val frequencies = arrayOf("36 kHz", "38 kHz (الافتراضي)", "40 kHz")
                val values = intArrayOf(36000, 38000, 40000)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("اختبار تردد الأشعة")
                    .setMessage("نفس الإشارة المحفوظة، مع تغيير تردد الحامل فقط.")
                    .setItems(frequencies) { _, which ->
                        sendSavedSignal(device, this, frequencyHz = values[which])
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }
        val analyze = Button(this).apply {
            text = "تحليل الإشارة المحفوظة"
            isEnabled = hasSavedSignal
            setOnClickListener { showSavedSignalDiagnostics() }
        }
        val library = Button(this).apply {
            text = "مكتبة الأجهزة والأزرار"
            isEnabled = usbManager.hasPermission(device) && device.vendorId == 0x045C && device.productId == 0x0195
            setOnClickListener { showRemoteLibrary(device) }
        }
        card.addView(details)
        card.addView(action)
        card.addView(probe)
        card.addView(learn)
        card.addView(analyze)
        card.addView(send)
        card.addView(library)
        deviceList.addView(card, matchWrap(10))
    }


    private fun runHandshakeProbe(device: UsbDevice, button: Button) {
        if (!usbManager.hasPermission(device)) {
            status.text = "امنح إذن USB أولاً."
            return
        }
        val usbInterface = (0 until device.interfaceCount)
            .map { device.getInterface(it) }
            .firstOrNull { intf ->
                (0 until intf.endpointCount).any {
                    intf.getEndpoint(it).type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                        intf.getEndpoint(it).direction == UsbConstants.USB_DIR_OUT
                } && (0 until intf.endpointCount).any {
                    intf.getEndpoint(it).type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                        intf.getEndpoint(it).direction == UsbConstants.USB_DIR_IN
                }
            }
        if (usbInterface == null) {
            status.text = "لم يتم العثور على منفذي Bulk للإرسال والاستقبال."
            return
        }
        val outEndpoint = (0 until usbInterface.endpointCount)
            .map { usbInterface.getEndpoint(it) }
            .first { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction == UsbConstants.USB_DIR_OUT }
        val inEndpoint = (0 until usbInterface.endpointCount)
            .map { usbInterface.getEndpoint(it) }
            .first { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction == UsbConstants.USB_DIR_IN }

        button.isEnabled = false
        button.text = "جارٍ اختبار الاتصال..."
        status.text = "جارٍ اختبار المصافحة مع القطعة..."
        Thread {
            val result = try {
                val connection = usbManager.openDevice(device)
                    ?: throw IllegalStateException("تعذر فتح اتصال USB")
                try {
                    if (!connection.claimInterface(usbInterface, true)) {
                        throw IllegalStateException("تعذر حجز واجهة USB")
                    }
                    val hello = byteArrayOf(0xFC.toByte(), 0xFC.toByte(), 0xFC.toByte(), 0xFC.toByte())
                    val sent = connection.bulkTransfer(outEndpoint, hello, hello.size, 500)
                    if (sent != hello.size) {
                        "فشل إرسال أمر التعريف (النتيجة: " + sent + ")."
                    } else {
                        val response = ByteArray(64)
                        val received = connection.bulkTransfer(inEndpoint, response, response.size, 500)
                        if (received <= 0) {
                            "تم إرسال أمر التعريف، لكن لم يصل رد من القطعة خلال 500ms."
                        } else {
                            val bytes = response.copyOf(received)
                            val hex = bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                            val validHello = received >= 4 &&
                                bytes.take(4).all { (it.toInt() and 0xFF) == 0xFC }
                            if (validHello) {
                                val ack = byteArrayOf(0xFA.toByte(), 0xFA.toByte(), 0xFA.toByte(), 0xFA.toByte())
                                val ackSent = connection.bulkTransfer(outEndpoint, ack, ack.size, 500)
                                "وصل رد التعريف: " + hex + "\nتم إرسال إقرار المصافحة: " +
                                    if (ackSent == ack.size) "نجح." else "لم يكتمل."
                            } else {
                                "وصلت بيانات، لكنها لا تطابق رد المصافحة المتوقع: " + hex
                            }
                        }
                    }
                } finally {
                    try { connection.releaseInterface(usbInterface) } catch (_: Exception) {}
                    connection.close()
                }
            } catch (e: Exception) {
                "تعذر اختبار الاتصال: " + (e.message ?: "خطأ غير معروف")
            }
            runOnUiThread {
                button.isEnabled = usbManager.hasPermission(device)
                button.text = "إعادة اختبار اتصال القطعة"
                status.text = result
                lastReport += "\n\nنتيجة اختبار المصافحة\n" + result
                Toast.makeText(this, "انتهى اختبار الاتصال", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }


    private fun startLearning(device: UsbDevice, button: Button, libraryProfileId: String? = null, libraryButtonName: String? = null) {
        if (!usbManager.hasPermission(device)) {
            status.text = "إذن USB غير ممنوح."
            return
        }
        if (device.vendorId != 0x045C || device.productId != 0x0195) {
            status.text = "هذه النسخة مهيأة حالياً لقطعة D552 ذات PID 0195 فقط."
            return
        }
        val usbInterface = (0 until device.interfaceCount)
            .map { device.getInterface(it) }
            .firstOrNull { intf ->
                (0 until intf.endpointCount).any {
                    val ep = intf.getEndpoint(it)
                    ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK && ep.direction == UsbConstants.USB_DIR_OUT
                } && (0 until intf.endpointCount).any {
                    val ep = intf.getEndpoint(it)
                    ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK && ep.direction == UsbConstants.USB_DIR_IN
                }
            }
        if (usbInterface == null) {
            status.text = "منافذ Bulk المطلوبة غير موجودة."
            return
        }
        val outEp = (0 until usbInterface.endpointCount).map { usbInterface.getEndpoint(it) }
            .first { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction == UsbConstants.USB_DIR_OUT }
        val inEp = (0 until usbInterface.endpointCount).map { usbInterface.getEndpoint(it) }
            .first { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction == UsbConstants.USB_DIR_IN }

        button.isEnabled = false
        button.text = "جارٍ التعلّم..."
        status.text = "وجّه الريموت نحو القطعة واضغط الزر مرة واحدة خلال 15 ثانية."
        Thread {
            var connection: android.hardware.usb.UsbDeviceConnection? = null
            var claimed = false
            var learningStarted = false
            val result = try {
                connection = usbManager.openDevice(device) ?: throw IllegalStateException("تعذر فتح USB")
                if (!connection.claimInterface(usbInterface, true)) throw IllegalStateException("تعذر حجز واجهة USB")
                claimed = true

                // Re-authenticate on this fresh USB connection before sending learn commands.
                val hello = byteArrayOf(0xFC.toByte(), 0xFC.toByte(), 0xFC.toByte(), 0xFC.toByte())
                if (connection.bulkTransfer(outEp, hello, hello.size, 500) != hello.size)
                    throw IllegalStateException("تعذر إرسال أمر التعريف")
                val authReply = readUsbResponse(connection, inEp, 6, 700)
                val authCount = authReply.size
                if (authCount < 6 || authReply[0] != 0xFC.toByte() || authReply[1] != 0xFC.toByte() ||
                    authReply[2] != 0xFC.toByte() || authReply[3] != 0xFC.toByte() ||
                    authReply[4] != 0x70.toByte() || authReply[5] != 0x01.toByte()) {
                    val raw = authReply.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                    throw IllegalStateException("رد تعريف D552 غير متوقع (عدد البايتات: $authCount؛ الرد: $raw)")
                }
                val ack = byteArrayOf(0xFA.toByte(), 0xFA.toByte(), 0xFA.toByte(), 0xFA.toByte())
                if (connection.bulkTransfer(outEp, ack, ack.size, 500) != ack.size)
                    throw IllegalStateException("لم يكتمل إقرار المصافحة")

                val start = byteArrayOf(0xFE.toByte(), 0xFE.toByte(), 0xFE.toByte(), 0xFE.toByte())
                if (connection.bulkTransfer(outEp, start, start.size, 500) != start.size)
                    throw IllegalStateException("تعذر بدء وضع التعلّم")
                learningStarted = true

                val received = java.io.ByteArrayOutputStream()
                var expected = -1
                val deadline = System.currentTimeMillis() + 15000L
                while (System.currentTimeMillis() < deadline) {
                    val packet = ByteArray(64)
                    val count = connection.bulkTransfer(inEp, packet, packet.size, 350)
                    if (count <= 0) continue
                    received.write(packet, 0, count)
                    val bytes = received.toByteArray()
                    if (expected < 0 && bytes.size >= 6) {
                        // Some firmware revisions may emit a short status/ack packet
                        // before the actual learn frame. Search the accumulated stream
                        // for the FE x4 frame marker instead of assuming offset zero.
                        var headerAt = -1
                        for (p in 0..(bytes.size - 4)) {
                            if (bytes[p] == 0xFE.toByte() && bytes[p + 1] == 0xFE.toByte() &&
                                bytes[p + 2] == 0xFE.toByte() && bytes[p + 3] == 0xFE.toByte()) {
                                headerAt = p
                                break
                            }
                        }
                        if (headerAt >= 0 && bytes.size >= headerAt + 6) {
                            expected = ((bytes[headerAt + 4].toInt() and 0xFF) shl 8) or
                                (bytes[headerAt + 5].toInt() and 0xFF)
                            if (expected <= 0 || expected > 16384) {
                                val prefix = bytes.take(minOf(bytes.size, 24))
                                    .joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                                throw IllegalStateException("طول إشارة غير صالح: " + expected + "؛ البيانات: " + prefix)
                            }
                            if (headerAt > 0) {
                                // Discard leading status bytes; retain the complete learn frame.
                                val frame = bytes.copyOfRange(headerAt, bytes.size)
                                received.reset()
                                received.write(frame)
                            }
                        }
                    }
                    if (expected >= 0 && received.size() >= expected + 6) break
                }
                val all = received.toByteArray()
                if (expected < 0 || all.size < expected + 6) throw IllegalStateException("لم تصل إشارة كاملة خلال 15 ثانية")
                val rawFrame = all.copyOfRange(0, expected + 6)
                val rawPayload = all.copyOfRange(6, expected + 6)
                val rawPayloadHex = rawPayload.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
                val rawFrameHex = rawFrame.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
                val timings = ArrayList<Int>()
                var carry = 0
                for (byte in rawPayload) {
                    val v = byte.toInt() and 0xFF
                    if (v == 0xFF) carry += 0xFF0
                    else {
                        timings.add(v * 16 + carry)
                        carry = 0
                    }
                }
                if (timings.size < 4) throw IllegalStateException("الإشارة المستلمة قصيرة جداً")
                val zeroCount = timings.count { it == 0 }
                val tinyCount = timings.count { it in 0..16 }
                val positiveCount = timings.count { it > 0 }
                // Protect the last saved signal from a clearly incomplete/noisy capture.
                val suspiciousCapture = timings.size < 24 ||
                    (timings.size < 40 && zeroCount >= 3 && zeroCount * 4 >= timings.size) ||
                    (timings.size < 40 && tinyCount * 2 >= timings.size)
                if (suspiciousCapture) {
                    val previousExists = !getSharedPreferences("ir_signals", Context.MODE_PRIVATE)
                        .getString("last_signal", null).isNullOrBlank()
                    throw IllegalStateException(
                        "وصل إطار خام كامل ($expected بايت)، لكن الالتقاط قصير أو مليء بتوقيتات شبه صفرية: " +
                            "${timings.size} توقيتاً، ${positiveCount} موجباً، ${zeroCount} صفراً، ${tinyCount} ≤16µs. " +
                            (if (previousExists) "حافظنا على الإشارة السابقة ولم نستبدلها." else "لم نحفظ العينة المشكوك فيها.") +
                            " قرّب الريموت من القطعة وكرر الضغط مرة واحدة."
                    )
                }
                val encoded = timings.joinToString(",")
                val prefs = getSharedPreferences("ir_signals", Context.MODE_PRIVATE)
                val previousSignal = prefs.getString("last_signal", null)
                if (!previousSignal.isNullOrBlank()) {
                    prefs.edit()
                        .putString("previous_signal_backup", previousSignal)
                        .putLong("previous_signal_backup_time", prefs.getLong("last_signal_time", 0L))
                        .apply()
                }
                prefs.edit()
                    .putString("last_signal", encoded)
                    .putLong("last_signal_time", System.currentTimeMillis())
                    .putString("last_signal_raw_payload", rawPayloadHex)
                    .putString("last_signal_raw_frame", rawFrameHex)
                    .putInt("last_signal_raw_length", expected)
                    .putLong("last_signal_raw_time", System.currentTimeMillis())
                    .apply()
                if (!libraryProfileId.isNullOrBlank() && !libraryButtonName.isNullOrBlank()) {
                    saveLibraryButton(libraryProfileId, libraryButtonName, encoded, 38000, rawPayloadHex, rawFrameHex)
                }
                "تم حفظ الإشارة بنجاح. عدد التوقيتات: " + timings.size +
                    "\nالتردد الافتراضي للإرسال: 38000 Hz"
            } catch (e: Exception) {
                "تعذّر التعلّم: " + (e.message ?: "خطأ غير معروف")
            } finally {
                if (learningStarted && connection != null) {
                    val stop = byteArrayOf(0xFD.toByte(), 0xFD.toByte(), 0xFD.toByte(), 0xFD.toByte())
                    try { connection.bulkTransfer(outEp, stop, stop.size, 500) } catch (_: Exception) {}
                }
                if (claimed) try { connection?.releaseInterface(usbInterface) } catch (_: Exception) {}
                try { connection?.close() } catch (_: Exception) {}
            }
            runOnUiThread {
                button.isEnabled = usbManager.hasPermission(device)
                button.text = "تعلّم إشارة ريموت"
                // Rebuild device controls so the send button sees the newly saved signal.
                refreshDevices()
                status.text = result
                lastReport += "\n\nنتيجة التعلّم\n" + result
                copyButton.isEnabled = true
                Toast.makeText(this, if (result.startsWith("تم حفظ")) "تم حفظ الإشارة" else "لم يكتمل التعلّم", Toast.LENGTH_LONG).show()
            }
        }.start()
    }


    // Drain stale input packets before starting a fresh protocol exchange.
    private fun drainUsbInput(connection: android.hardware.usb.UsbDeviceConnection, endpoint: android.hardware.usb.UsbEndpoint): Int {
        var drained = 0
        val packet = ByteArray(64)
        while (true) {
            val count = connection.bulkTransfer(endpoint, packet, packet.size, 10)
            if (count <= 0) break
            drained += count
        }
        return drained
    }

    // Collect a possibly fragmented USB IN response until the expected byte count or timeout.
    private fun readUsbResponse(
        connection: android.hardware.usb.UsbDeviceConnection,
        endpoint: android.hardware.usb.UsbEndpoint,
        expectedBytes: Int,
        timeoutMs: Long
    ): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (output.size() < expectedBytes && System.currentTimeMillis() < deadline) {
            val packet = ByteArray(64)
            val count = connection.bulkTransfer(endpoint, packet, packet.size, 80)
            if (count > 0) output.write(packet, 0, count)
        }
        return output.toByteArray()
    }

    // D552 transmit encoder, following the published ElkSmart/Ocrustar protocol.
    private fun mangleByte(value: Int): Int {
        var v = value and 0xFF
        var reversed = 0
        repeat(8) { reversed = (reversed shl 1) or (v and 1); v = v ushr 1 }
        return reversed.inv() and 0xFF
    }

    private fun encodeTiming(value: Int): List<Int> {
        // D552 uses two regimes: short timings are stored in 16us ticks,
        // but long timings must be LEB128-encoded as RAW microseconds.
        // Prescaling long values as well makes AC leader/gap timings ~16x short.
        if (value <= 2032) {
            val q = if (value == 0 || value == 1) value
                else kotlin.math.floor(value / 16.0 + 0.5).toInt()
            return listOf(q and 0xFF)
        }
        val out = ArrayList<Int>()
        var raw = value
        while (true) {
            var b = raw and 0x7F
            raw = raw ushr 7
            if (raw != 0) b = b or 0x80
            if ((b and 0xFF) == 0xFF) b = 0xFE
            out.add(b and 0xFF)
            if (raw == 0) break
        }
        return out
    }

    private fun compressD552(timings: List<Int>): ByteArray {
        val pairs = timings.indices.step(2).map { i ->
            timings[i].coerceAtLeast(0) to if (i + 1 < timings.size) timings[i + 1].coerceAtLeast(0) else 10000
        }
        if (pairs.isEmpty()) return byteArrayOf()
        val counts = pairs.groupingBy { it }.eachCount()
        val top = counts.entries.sortedByDescending { it.value }.take(2).map { it.key }.toMutableList()
        if (top.size == 1) top.add(top[0])
        top.sortBy { it.first + it.second }
        val pair0 = top[0]
        val pair1 = top[1]
        val out = ArrayList<Int>()
        out.addAll(encodeTiming(pair1.first)); out.addAll(encodeTiming(pair1.second))
        out.addAll(encodeTiming(pair0.first)); out.addAll(encodeTiming(pair0.second))
        out.addAll(listOf(0xFF, 0xFF, 0xFF))
        pairs.forEach { pair ->
            when (pair) {
                pair0 -> out.add(0)
                pair1 -> out.add(1)
                else -> { out.addAll(encodeTiming(pair.first)); out.addAll(encodeTiming(pair.second)) }
            }
        }
        return ByteArray(out.size) { out[it].toByte() }
    }

    private fun checksumFrame(bytes: ByteArray): Byte {
        val sum = bytes.take(62).sumOf { it.toInt() and 0xFF }
        val raw = (sum and 0xF0) or ((sum ushr 8) and 0x0F)
        return mangleByte(raw).toByte()
    }

    private fun encodeD552Frames(freqHz: Int, timings: List<Int>): List<ByteArray> {
        val payload = compressD552(timings)
        val f = freqHz + 0x7FFFF
        val message = ArrayList<Byte>()
        repeat(4) { message.add(0xFF.toByte()) }
        message.add(mangleByte(f ushr 8).toByte())
        message.add(mangleByte(f ushr 16).toByte())
        message.add(mangleByte(f).toByte())
        message.add(mangleByte(payload.size ushr 8).toByte())
        message.add(mangleByte(payload.size).toByte())
        payload.forEach { message.add(it) }
        val frames = ArrayList<ByteArray>()
        var offset = 0
        while (offset < message.size) {
            val size = minOf(62, message.size - offset)
            if (size == 62) {
                val frame = ByteArray(63)
                for (i in 0 until 62) frame[i] = message[offset + i]
                frame[62] = checksumFrame(frame)
                frames.add(frame)
            } else frames.add(ByteArray(size) { message[offset + it] })
            offset += size
        }
        return frames
    }

    private fun sendSavedSignal(device: UsbDevice, button: Button, signalOverride: String? = null, signalLabel: String? = null, frequencyHz: Int = 38000) {
        val saved = signalOverride ?: getSharedPreferences("ir_signals", Context.MODE_PRIVATE).getString("last_signal", null)
        if (saved.isNullOrBlank()) { status.text = "لا توجد إشارة محفوظة. تعلّم إشارة أولاً."; return }
        val timings = try { saved.split(",").map { it.trim().toInt() } }
        catch (_: Exception) { status.text = "بيانات الإشارة المحفوظة غير صالحة."; return }
        // Preserve zero-length timing placeholders: D552 pairs timings by position,
        // so filtering zero values shifts mark/space alignment and corrupts the signal.
        // The reference encoder clamps negative values to zero and pads an odd final mark.
        val normalizedTimings = timings.map { it.coerceAtLeast(0) }.toMutableList()
        if (normalizedTimings.size < 4) {
            status.text = "الإشارة المحفوظة قصيرة جداً بعد إزالة القيم الصفرية. أعد التعلّم مع الضغط على زر الريموت مرة واحدة."; return
        }
        if (normalizedTimings.size % 2 != 0) normalizedTimings.add(10000)
        if (!usbManager.hasPermission(device)) { status.text = "إذن USB غير ممنوح."; return }
        val intf = (0 until device.interfaceCount).map { device.getInterface(it) }.firstOrNull { item ->
            (0 until item.endpointCount).any { item.getEndpoint(it).type == UsbConstants.USB_ENDPOINT_XFER_BULK && item.getEndpoint(it).direction == UsbConstants.USB_DIR_OUT } &&
            (0 until item.endpointCount).any { item.getEndpoint(it).type == UsbConstants.USB_ENDPOINT_XFER_BULK && item.getEndpoint(it).direction == UsbConstants.USB_DIR_IN }
        }
        if (intf == null) { status.text = "منافذ Bulk المطلوبة غير موجودة."; return }
        val outEp = (0 until intf.endpointCount).map { intf.getEndpoint(it) }.first { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction == UsbConstants.USB_DIR_OUT }
        val inEp = (0 until intf.endpointCount).map { intf.getEndpoint(it) }.first { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction == UsbConstants.USB_DIR_IN }
        button.isEnabled = false
        button.text = "جارٍ إرسال الإشارة..."
        status.text = "جارٍ إرسال ${signalLabel ?: "الإشارة المحفوظة"} بتردد ${frequencyHz} Hz..."
        Thread {
            val result = try {
                val connection = usbManager.openDevice(device) ?: throw IllegalStateException("تعذر فتح USB")
                try {
                    if (!connection.claimInterface(intf, true)) throw IllegalStateException("تعذر حجز واجهة USB")
                    val staleBytes = drainUsbInput(connection, inEp)
                    val hello = ByteArray(4) { 0xFC.toByte() }
                    if (connection.bulkTransfer(outEp, hello, hello.size, 500) != 4) throw IllegalStateException("فشل إرسال التعريف")
                    val reply = readUsbResponse(connection, inEp, 6, 700)
                    val n = reply.size
                    if (n < 6 || !reply.take(4).all { it == 0xFC.toByte() } || reply[4] != 0x70.toByte() || reply[5] != 0x01.toByte()) {
                        val raw = reply.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                        throw IllegalStateException("رد تعريف D552 غير متوقع (عدد البايتات: $n؛ الرد: $raw)")
                    }
                    val ack = ByteArray(4) { 0xFA.toByte() }
                    if (connection.bulkTransfer(outEp, ack, ack.size, 500) != 4) throw IllegalStateException("فشل إقرار المصافحة")
                    Thread.sleep(50)
                    val frames = encodeD552Frames(frequencyHz.coerceIn(20000, 60000), normalizedTimings)
                    for ((index, frame) in frames.withIndex()) {
                        val sent = connection.bulkTransfer(outEp, frame, frame.size, 1000)
                        if (sent != frame.size) throw IllegalStateException("لم يكتمل إرسال إطار ${index + 1}: $sent/${frame.size}")
                        Thread.sleep(2)
                    }
                    Thread.sleep(50)
                    val responseBytes = java.io.ByteArrayOutputStream()
                    val responseDeadline = System.currentTimeMillis() + 250L
                    while (System.currentTimeMillis() < responseDeadline) {
                        val response = ByteArray(64)
                        val count = connection.bulkTransfer(inEp, response, response.size, 40)
                        if (count > 0) responseBytes.write(response, 0, count)
                    }
                    val response = responseBytes.toByteArray()
                    val responseHex = response.take(32).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                    val responseText = if (response.isEmpty()) {
                        "لم يصل رد بعد الإرسال؛ هذا لا يثبت وحده فشل إرسال الأشعة."
                    } else {
                        "وصل رد من القطعة: $responseHex. هذا رد حالة غير موثق كتأكيد لاستقبال الأشعة."
                    }
                    val fullFrames = frames.count { it.size == 63 }
                    val finalFrameSize = frames.lastOrNull()?.size ?: 0
                    "اكتمل إرسال البيانات عبر USB: ${normalizedTimings.size} توقيتاً في ${frames.size} إطار.\\n" +
                        responseText + "\\n" +
                        "الإطارات الكاملة ذات checksum: $fullFrames؛ حجم الإطار الأخير: $finalFrameSize بايت.\\n" +
                        "تفريغ بيانات قديمة قبل المصافحة: $staleBytes بايت.\\n" +
                        "أحجام الإطارات: " + frames.joinToString(",") { it.size.toString() }
                } finally {
                    try { connection.releaseInterface(intf) } catch (_: Exception) {}
                    connection.close()
                }
            } catch (e: Exception) { "تعذّر الإرسال: " + (e.message ?: "خطأ غير معروف") }
            runOnUiThread {
                button.isEnabled = usbManager.hasPermission(device)
                button.text = if (signalLabel == null) "إرسال آخر إشارة محفوظة" else "إرسال ${signalLabel}"
                status.text = result
                lastReport += "\\n\\nنتيجة الإرسال\\n" + result
                copyButton.isEnabled = true
                Toast.makeText(this, if (result.startsWith("تم إرسال")) "انتهى إرسال الإشارة" else "فشل إرسال الإشارة", Toast.LENGTH_LONG).show()
            }
        }.start()
    }


    private fun libraryPrefs() = getSharedPreferences("ir_library", Context.MODE_PRIVATE)
    private fun loadRemoteProfiles(): JSONArray = try { JSONArray(libraryPrefs().getString("profiles", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
    private fun saveRemoteProfiles(profiles: JSONArray) { libraryPrefs().edit().putString("profiles", profiles.toString()).apply() }
    private fun findRemoteProfile(profiles: JSONArray, id: String): JSONObject? {
        for (i in 0 until profiles.length()) {
            val item = profiles.optJSONObject(i) ?: continue
            if (item.optString("id") == id) return item
        }
        return null
    }
    private fun showRemoteLibrary(device: UsbDevice) {
        val profiles = loadRemoteProfiles()
        val labels = ArrayList<String>()
        labels.add("＋ إضافة جهاز جديد")
        for (i in 0 until profiles.length()) labels.add(profiles.optJSONObject(i)?.optString("name", "جهاز بدون اسم") ?: "جهاز")
        AlertDialog.Builder(this).setTitle("مكتبة الأجهزة").setItems(labels.toTypedArray()) { _, which ->
            if (which == 0) promptNewRemote()
            else profiles.optJSONObject(which - 1)?.let { showRemoteProfile(device, it.optString("id")) }
        }.setNegativeButton("إغلاق", null).show()
    }
    private fun promptNewRemote() {
        val input = EditText(this).apply { hint = "مثال: مكيف الصالة أو تلفاز Samsung" }
        AlertDialog.Builder(this).setTitle("إضافة جهاز").setMessage("اكتب اسماً يميّز هذا الجهاز.").setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isEmpty()) Toast.makeText(this, "اكتب اسم الجهاز أولاً.", Toast.LENGTH_SHORT).show()
                else {
                    val profiles = loadRemoteProfiles()
                    profiles.put(JSONObject().put("id", java.util.UUID.randomUUID().toString()).put("name", name).put("buttons", JSONArray()).put("createdAt", System.currentTimeMillis()))
                    saveRemoteProfiles(profiles)
                    Toast.makeText(this, "تمت إضافة $name إلى المكتبة.", Toast.LENGTH_SHORT).show()
                }
            }.setNegativeButton("إلغاء", null).show()
    }
    private fun showRemoteProfile(device: UsbDevice, profileId: String) {
        val profile = findRemoteProfile(loadRemoteProfiles(), profileId) ?: return
        val buttons = profile.optJSONArray("buttons") ?: JSONArray()
        val labels = ArrayList<String>()
        for (i in 0 until buttons.length()) labels.add(buttons.optJSONObject(i)?.optString("name", "زر") ?: "زر")
        labels.add("＋ تعلّم زر جديد")
        AlertDialog.Builder(this).setTitle(profile.optString("name", "جهاز") + " • الأزرار")
            .setItems(labels.toTypedArray()) { _, which ->
                if (which == buttons.length()) promptLibraryButtonName(device, profileId)
                else {
                    val item = buttons.optJSONObject(which) ?: return@setItems
                    sendSavedSignal(device, Button(this), item.optString("timings"), item.optString("name", "زر"), item.optInt("frequency", 38000))
                }
            }.setPositiveButton("رجوع") { _, _ -> showRemoteLibrary(device) }.setNegativeButton("إغلاق", null).show()
    }
    private fun promptLibraryButtonName(device: UsbDevice, profileId: String) {
        val input = EditText(this).apply { hint = "مثال: تشغيل، إيقاف، رفع الحرارة" }
        AlertDialog.Builder(this).setTitle("اسم الزر").setMessage("سمّ الزر الذي ستتعلمه من الريموت الأصلي.").setView(input)
            .setPositiveButton("بدء التعلّم") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isEmpty()) Toast.makeText(this, "اكتب اسم الزر أولاً.", Toast.LENGTH_SHORT).show()
                else startLearning(device, Button(this), profileId, name)
            }.setNegativeButton("إلغاء", null).show()
    }
    private fun saveLibraryButton(profileId: String, buttonName: String, timings: String, frequency: Int, rawPayloadHex: String, rawFrameHex: String) {
        val profiles = loadRemoteProfiles()
        val profile = findRemoteProfile(profiles, profileId) ?: return
        val buttons = profile.optJSONArray("buttons") ?: JSONArray()
        buttons.put(JSONObject().put("id", java.util.UUID.randomUUID().toString()).put("name", buttonName).put("timings", timings).put("frequency", frequency).put("rawPayloadHex", rawPayloadHex).put("rawFrameHex", rawFrameHex).put("capturedAt", System.currentTimeMillis()))
        profile.put("buttons", buttons)
        saveRemoteProfiles(profiles)
    }

    private fun showSavedSignalDiagnostics() {
        val saved = getSharedPreferences("ir_signals", Context.MODE_PRIVATE)
            .getString("last_signal", null)
        if (saved.isNullOrBlank()) {
            status.text = "لا توجد إشارة محفوظة لتحليلها."
            return
        }
        val timings = try {
            saved.split(",").map { it.trim().toInt() }
        } catch (_: Exception) {
            status.text = "تعذر تحليل البيانات: يوجد رقم غير صالح في الإشارة المحفوظة."
            return
        }
        if (timings.isEmpty()) {
            status.text = "الإشارة المحفوظة فارغة."
            return
        }
        val valid = timings.filter { it > 0 }
        val shortCount = valid.count { it <= 2032 }
        val longCount = valid.count { it > 2032 }
        val firstValues = timings.take(24).joinToString(", ")
        val prefs = getSharedPreferences("ir_signals", Context.MODE_PRIVATE)
        val rawHex = prefs.getString("last_signal_raw_payload", null)
        val rawBytes = if (!rawHex.isNullOrBlank()) rawHex.chunked(2).mapNotNull { it.toIntOrNull(16) } else emptyList()
        val rawZeroCount = rawBytes.count { it == 0 }
        val rawOverflowCount = rawBytes.count { it == 255 }
        val rawPreview = rawBytes.take(48).joinToString(" ") { "%02X".format(it) }
        val savedAt = prefs
            .getLong("last_signal_time", 0L)
        val dateText = if (savedAt > 0L) java.text.SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()
        ).format(java.util.Date(savedAt)) else "غير معروف"
        val report = buildString {
            append("تحليل الإشارة المحفوظة\n")
            append("مصدر البيانات: آخر تعلّم محفوظ (لم يتم تعديله)\n")
            append("وقت الالتقاط: ").append(dateText).append("\n")
            append("إجمالي التوقيتات: ").append(timings.size).append("\n")
            append("توقيتات موجبة: ").append(valid.size).append("\n")
            append("قيم صفرية أو سالبة: ").append(timings.size - valid.size).append("\n")
            append("توقيتات قصيرة (حتى 2032 µs): ").append(shortCount).append("\n")
            append("توقيتات طويلة (أكثر من 2032 µs): ").append(longCount).append("\n")
            append("أقصر توقيت موجب: ").append(valid.minOrNull() ?: 0).append(" µs\n")
            append("أطول توقيت: ").append(timings.maxOrNull() ?: 0).append(" µs\n")
            append("عدد التوقيتات الفردي: ").append(if (timings.size % 2 == 0) "لا" else "نعم").append("\n")
            append("أول 24 قيمة بالميكروثانية:\n").append(firstValues).append("\n")
            append("كامل التوقيتات بالميكروثانية (").append(timings.size).append("):\n")
            append(timings.joinToString(", ")).append("\n")
            append("بايتات البيانات الخام المستلمة: ").append(rawBytes.size).append("\n")
            append("عدد بايتات 00 الخام: ").append(rawZeroCount).append("\n")
            append("عدد بايتات FF الخام (تجميع overflow): ").append(rawOverflowCount).append("\n")
            append("أول 48 بايت خام (Hex):\n").append(if (rawPreview.isEmpty()) "غير متوفر لهذه الإشارة القديمة" else rawPreview).append("\n")
            append("كامل البيانات الخام (Hex):\n").append(if (rawBytes.isEmpty()) "غير متوفر لهذه الإشارة القديمة" else rawBytes.joinToString(" ") { "%02X".format(it) })
        }
        status.text = report
        lastReport += "\n\n" + report
        copyButton.isEnabled = true
    }

    private fun addLine(message: String) {
        val line = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(0xFFB9C4D5.toInt())
            gravity = Gravity.RIGHT
            setPadding(4, 12, 4, 12)
        }
        deviceList.addView(line)
    }

    private fun copyReport() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("USB Scan Report", lastReport))
        Toast.makeText(this, "تم نسخ تقرير الفحص", Toast.LENGTH_SHORT).show()
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val intent = Intent(permissionAction).setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val pendingIntent = PendingIntent.getBroadcast(this, device.deviceId, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
        status.text = "بانتظار موافقتك على إذن USB من أندرويد..."
    }

    override fun onDestroy() {
        unregisterReceiver(usbReceiver)
        super.onDestroy()
    }
}
