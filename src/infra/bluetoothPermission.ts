/**
 * 蓝牙连接权限（BLUETOOTH_CONNECT）：Android 12+ 为危险权限。
 * App 启动后静默申请一次——已授权不打扰；用户授予后，蓝牙 A2DP 连接广播
 * 才能送达 BluetoothAutoPlayReceiver，实现「连耳机/车机自动续播」。
 * 非 Android / 低版本无需此权限，直接跳过。
 */
import { Platform } from 'react-native';
import { PERMISSIONS, RESULTS, check, request } from 'react-native-permissions';

/** 该权限常量在 react-native-permissions 5.x 中存在；用断言规避旧版类型缺失 */
const BT_CONNECT = (PERMISSIONS.ANDROID as unknown as Record<string, string>)
    .BLUETOOTH_CONNECT;

/** App 启动时调用：已授权返回 true；否则弹一次系统授权窗 */
export async function ensureBluetoothConnectPermission(): Promise<boolean> {
    if (Platform.OS !== 'android' || Number(Platform.Version) < 31) {
        return false;
    }
    if (!BT_CONNECT) {
        return false;
    }
    try {
        const checked = await check(BT_CONNECT);
        if (checked === RESULTS.GRANTED) {
            return true;
        }
        return (await request(BT_CONNECT)) === RESULTS.GRANTED;
    } catch {
        return false;
    }
}
