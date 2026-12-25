package com.lovissimi.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** Direct native app-launch shortcut, with no timing window or service. */
final class InvestLaunch {
    private static final String TRADING_PACKAGE = "com.avuscapital.trading212";
    private static final int FLAGS = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;

    private InvestLaunch() {}

    private static Intent resolve(Context c) {
        try {
            Intent intent = c.getPackageManager().getLaunchIntentForPackage(TRADING_PACKAGE);
            if (intent == null || intent.getComponent() == null ||
                !TRADING_PACKAGE.equals(intent.getComponent().getPackageName())) return null;
            return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static PendingIntent pendingIntent(Context c, int widgetId) {
        Intent launch = resolve(c);
        if (launch != null) {
            // The launcher starts Trading 212 itself on the widget click. No
            // intermediate Lovi Studio activity, broadcast, or delay.
            return PendingIntent.getActivity(c, widgetId, launch, FLAGS);
        }
        // Re-resolve at click time if the app was unavailable during rendering.
        return PendingIntent.getBroadcast(c, widgetId,
                new Intent(c, InvestWidget.class).setAction(InvestWidget.TAP)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId), FLAGS);
    }

    static void open(Context c) {
        Intent launch = resolve(c);
        if (launch == null) {
            Toast.makeText(c, "Trading 212 is not available", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            c.startActivity(launch);
        } catch (RuntimeException e) {
            Toast.makeText(c, "Unable to open Trading 212", Toast.LENGTH_SHORT).show();
        }
    }
}
