package es.srgreina.viajesdgt;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

/**
 * Al conectarse el Bluetooth del coche elegido en la app, muestra «¿Activar conducción libre?».
 * Al tocarla se abre la app y arranca la conducción libre (Android no deja activar el GPS en segundo
 * plano sin que el usuario toque algo). Desactivado salvo que se elija un coche en la app.
 */
public class CocheReceiver extends BroadcastReceiver {
    static final String PREFS = "viajesdgt";
    static final String KEY_ADDR = "carAddr";
    static final String KEY_NAME = "carName";
    static final String KEY_PENDING = "pendingStart";
    static final String EXTRA_START = "startFree";
    static final String CHANNEL = "coche";
    static final int NOTIF_ID = 7702;

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!BluetoothDevice.ACTION_ACL_CONNECTED.equals(intent.getAction())) return;
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String want = p.getString(KEY_ADDR, "");
        if (want.isEmpty()) return;
        BluetoothDevice dev = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (dev == null) return;
        String addr;
        try { addr = dev.getAddress(); } catch (SecurityException e) { return; }
        if (!want.equalsIgnoreCase(addr)) return;
        offer(ctx, p.getString(KEY_NAME, "el coche"));
    }

    static void offer(Context ctx, String carName) {
        if (Build.VERSION.SDK_INT >= 33
            && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Al conectar el coche", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Ofrece activar la conducción libre al conectar el Bluetooth del coche");
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_START, true);
        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_ID, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(ctx, CHANNEL) : new Notification.Builder(ctx);
        b.setSmallIcon(ctx.getApplicationInfo().icon)
            .setContentTitle("¿Activar conducción libre?")
            .setContentText("Conectado a " + carName + ". Toca para empezar los avisos por voz.")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setTimeoutAfter(10 * 60 * 1000L);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH);
        nm.notify(NOTIF_ID, b.build());
    }

    /** La app se abrió desde la notificación: se apunta para que la web arranque la conducción libre. */
    static void markPending(Context ctx, Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_START, false)) return;
        intent.removeExtra(EXTRA_START);
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_PENDING, System.currentTimeMillis()).apply();
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIF_ID);
    }
}
