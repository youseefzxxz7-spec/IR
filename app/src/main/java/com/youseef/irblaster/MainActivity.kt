package com.youseef.irblaster

import android.app.Activity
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
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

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
        card.addView(details)
        card.addView(action)
        card.addView(probe)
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
