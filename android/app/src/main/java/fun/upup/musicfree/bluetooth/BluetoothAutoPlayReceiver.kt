package `fun`.upup.musicfree.bluetooth

import android.Manifest
import android.bluetooth.BluetoothA2dp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import `fun`.upup.musicfree.MainActivity

/**
 * 蓝牙 A2DP 设备（耳机 / 车机）连接时，拉起 App 续播上次曲目。
 *
 * 设计要点：
 * - ACTION_CONNECTION_STATE_CHANGED 属于 Android 8+ 隐式广播豁免项，进程未运行也能收到；
 * - 只认 STATE_CONNECTED，避免断开时误触发；
 * - Android 12+ 收此广播需 BLUETOOTH_CONNECT（危险权限），未授权则直接跳过；
 * - 不在原生直接播放：播放队列与音源解析的真相源在 JS，故带 deep link 拉起 MainActivity，
 *   由 JS 判断开关并从记忆位置续播（见 deepLinkHandler 的 BLUETOOTH_AUTOPLAY_URL）。
 * - 从广播启动 Activity 受后台启动限制（Android 10+）：被拦时 startActivity 不抛异常、只是不启动，
 *   这与小部件 receiver 的处理一致；用户关闭电池优化 / 给自启动权限后放行率显著提高。
 */
class BluetoothAutoPlayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) return
        val state = intent.getIntExtra(BluetoothA2dp.EXTRA_STATE, BluetoothA2dp.STATE_DISCONNECTED)
        if (state != BluetoothA2dp.STATE_CONNECTED) return

        // Android 12+ 无 BLUETOOTH_CONNECT 权限时系统根本不会送达此广播，这里再兜一层
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val open = Intent(Intent.ACTION_VIEW, AUTOPLAY_URI, context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(open)
        } catch (e: RuntimeException) {
            // 后台启动被 ROM 拦截：不崩，静默放弃（下次连接再试）
            Log.w(TAG, "startActivity on bluetooth connect blocked", e)
        }
    }

    private companion object {
        const val TAG = "BluetoothAutoPlay"
        val AUTOPLAY_URI = android.net.Uri.parse("musicfree://app/bluetooth-autoplay")
    }
}
