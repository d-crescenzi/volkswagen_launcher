// Reference, not used. Vendor CAN broadcasts; see CAR.md.
package com.crescenzi.volkswagen_launcher.service.canbus

import android.content.Intent

object CanParser {

    val ACTIONS = listOf(
        "canbus.intent.action.msg",
        "canbus.intent.actionfamily.msg",
        "canbus.back.intent.action.msg",
        "canbus.intent.action.cmd",
        "canbus.intent.action.key",
        "canbus.intent.action.send.data",
        "canbus.intent.action.connect",
        "canbus.intent.action.check.connect",
        "canbus.intent.action.canbus.info",
        "canbus.intent.action.change",
        "canbus.intent.action.bandrate.change",
        "canbus.intent.action.back.in",
        "canbus.intent.action.back.out",
        "android.backcar.action.STARTED",
        "android.backcar.action.PREPARE_START",
        "android.backcar.action.FINISH",
        "com.acloud.intent.android.XY.ANDROID.CANBUSDISPINFO1",
        "com.acloud.intent.android.XY.ANDROID.CANBUSDISPINFO2",
        "com.acloud.intent.android.XY.ANDROID.CANBUSDISPINFO3",
        "com.xyauto.carwindow.action",
        "com.xyauto.carairctrl.action",
        "com.xyauto.car360ctrl.action",
        "com.xyauto.carchair.action",
        "action.mcukey.rx",
        "action.mcukey.set",
        "xy.android.acc.on",
        "xy.android.acc.off",
        "xy.auto.canbus.RX_DATA_CON",
        "xy.auto.canbus.RX_OUTTEMP_CON",
        "xy.auto.canbus.RX_AIR_CON",
        "xy.auto.canbus.RX_BACKRADAR_CON",
        "xy.auto.canbus.RX_BACKORBIT_CON",
        "com.xygala.canbus.airconstatus",
        "Main.interface.display",
        "xy.key.back.event",
        "xy.send.backcar.channel",
    )

    @Suppress("DEPRECATION")
    fun format(intent: Intent): String {
        val sb = StringBuilder(intent.action ?: "?")
        val extras = intent.extras ?: return sb.toString()
        for (key in extras.keySet()) {
            val rendered = when (val value = extras.get(key)) {
                null -> "null"
                is ByteArray -> "[${value.size}B] " + value.toHex()
                is IntArray -> value.joinToString(",")
                else -> value.toString()
            }
            sb.append("  ").append(key).append('=').append(rendered)
        }
        return sb.toString()
    }

    private fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it) }
}
