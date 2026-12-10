package com.youseef.irblaster

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private lateinit var status: TextView
    private lateinit var deviceList: LinearLayout
    private val permissionAction = "com.youseef.irblaster.USB_PERMISSION"

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                permissionAction -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    val device = usbDeviceExtra(intent)
                    status.text = if (granted && device != null)
                        "تم منح إذن USB. الخطوة التالية هي التعرف على بروتوكول القطعة."
                    else "لم يتم منح إذن USB."
                    refreshDevices()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED -> refreshDevices()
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
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF10131B.toInt())
        }
        val title = TextView(this).apply {
            text = "مستكشف الأشعة تحت الحمراء"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.RIGHT
        }
        status = TextView(this).apply {
            text = "وصّل قطعة ELKSMART بالأشعة تحت الحمراء عبر USB."
            textSize = 15f
            setTextColor(0xFFB9C4D5.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 12, 0, 18)
        }
        val scan = Button(this).apply {
            text = "فحص أجهزة USB"
            setOnClickListener { refreshDevices() }
        }
        val heading = TextView(this).apply {
            text = "الأجهزة المكتشفة"
            textSize = 16f
            setTextColor(0xFF8FA8D8.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 22, 0, 10)
        }
        deviceList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        root.addView(title)
        root.addView(status)
        root.addView(scan)
        root.addView(heading)
        root.addView(deviceList)
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }

    private fun refreshDevices() {
        deviceList.removeAllViews()
        val devices = usbManager.deviceList.values.toList()
        if (devices.isEmpty()) {
            addLine("لم يتم العثور على جهاز USB. وصّل قطعة الأشعة باستخدام محوّل OTG.")
            status.text = "بانتظار توصيل القطعة."
            return
        }
        status.text = "تم اكتشاف ${devices.size} جهاز USB."
        devices.forEach { device ->
            addDeviceCard(device)
        }
    }

    private fun addDeviceCard(device: UsbDevice) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFF202838.toInt())
        }
        val name = device.productName ?: device.deviceName
        val interfaceDetails = (0 until device.interfaceCount).joinToString("\n") { index ->
            val usbInterface = device.getInterface(index)
            val endpoints = (0 until usbInterface.endpointCount).joinToString { endpointIndex ->
                val endpoint = usbInterface.getEndpoint(endpointIndex)
                val direction = if (endpoint.direction == 0) "إرسال OUT" else "استقبال IN"
                val type = when (endpoint.type) {
                    0 -> "تحكم"
                    1 -> "متزامن"
                    2 -> "نقل جماعي"
                    3 -> "مقاطعة"
                    else -> "غير معروف"
                }
                "$direction / $type"
            }
            "الواجهة $index: الفئة=${usbInterface.interfaceClass}، الفئة الفرعية=${usbInterface.interfaceSubclass}، البروتوكول=${usbInterface.interfaceProtocol}، المنافذ=[$endpoints]"
        }
        val details = TextView(this).apply {
            text = "اسم الجهاز: $name\nمعرّف الشركة (VID): ${device.vendorId}   معرّف المنتج (PID): ${device.productId}\nعدد الواجهات: ${device.interfaceCount}\n$interfaceDetails"
            textSize = 13f
            gravity = Gravity.RIGHT
            setTextColor(0xFFFFFFFF.toInt())
        }
        val action = Button(this).apply {
            text = if (usbManager.hasPermission(device)) "تم منح إذن USB" else "السماح بالوصول إلى USB"
            isEnabled = !usbManager.hasPermission(device)
            setOnClickListener { requestUsbPermission(device) }
        }
        card.addView(details)
        card.addView(action)
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.bottomMargin = 14
        deviceList.addView(card, params)
    }

    private fun addLine(message: String) {
        val line = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(0xFFB9C4D5.toInt())
            gravity = Gravity.RIGHT
            setPadding(0, 8, 0, 8)
        }
        deviceList.addView(line)
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val intent = Intent(permissionAction).setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val pendingIntent = PendingIntent.getBroadcast(this, 0, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
        status.text = "بانتظار موافقتك على إذن USB من أندرويد..."
    }

    override fun onDestroy() {
        unregisterReceiver(usbReceiver)
        super.onDestroy()
    }
}
