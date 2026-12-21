package dev.jason.gboardpatches.extension.editingaccesspoints;

import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.XmlResourceParser;
import android.provider.Settings;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;
import dev.jason.gboardpatches.extension.R;
import dev.jason.gboardpatches.extension.settings.GboardSettingsText;

/**
 * Opens the password manager: the autofill service's app or Samsung Pass when either has a home
 * screen, else the autofill service's own settings screen, else (with Samsung Pass installed) the
 * Security settings page that holds Samsung Pass. The patch's manifest queries make these
 * packages visible, so only screens that exist are started.
 */
public final class GboardPasswordManagerLauncher {
    static final String AUTOFILL_SERVICE_SETTING = "autofill_service";
    static final String SAMSUNG_PASS = "com.samsung.android.samsungpass";
    private static final String AUTOFILL_SERVICE_ACTION =
            "android.service.autofill.AutofillService";
    private static final String AUTOFILL_META_DATA = "android.autofill";
    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";

    private GboardPasswordManagerLauncher() {}

    public static boolean open(Context context) {
        // Gboard's service swallows a failed start with its own "No application found" toast,
        // so start from the plain base context, where a failure throws and the next one is tried.
        Context base = baseContext(context);
        if (base == null) return false;
        try {
            if (openPasswordManager(base)) return true;
        } catch (Throwable ignored) {
            // Fall through to the toast.
        }
        try {
            Toast.makeText(base, GboardSettingsText.get(base,
                    R.string.gboard_edit_ap_passwords_missing), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
            // A missing toast must not escape into Gboard.
        }
        return false;
    }

    private static boolean openPasswordManager(Context context) {
        PackageManager packages = context.getPackageManager();
        ComponentName service = autofillService(context);
        for (String packageName : candidates(service)) {
            Intent home = packages.getLaunchIntentForPackage(packageName);
            if (home != null && start(context, home)) return true;
        }
        Intent settings = autofillSettings(packages, service);
        if (settings != null && start(context, settings)) return true;
        return installed(packages, SAMSUNG_PASS)
                && start(context, new Intent(Settings.ACTION_SECURITY_SETTINGS));
    }

    static Context baseContext(Context context) {
        Context current = context;
        while (current instanceof ContextWrapper wrapper && wrapper.getBaseContext() != null) {
            current = wrapper.getBaseContext();
        }
        return current;
    }

    static ComponentName autofillService(Context context) {
        try {
            String value = Settings.Secure.getString(context.getContentResolver(),
                    AUTOFILL_SERVICE_SETTING);
            return value == null || value.isEmpty()
                    ? null : ComponentName.unflattenFromString(value);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** The autofill service's own app first, then Samsung Pass. */
    static List<String> candidates(ComponentName autofillService) {
        List<String> result = new ArrayList<>();
        if (autofillService != null && !autofillService.getPackageName().equals("android")) {
            result.add(autofillService.getPackageName());
        }
        if (!result.contains(SAMSUNG_PASS)) result.add(SAMSUNG_PASS);
        return result;
    }

    /** The settingsActivity an autofill service declares in its android.autofill meta-data. */
    static Intent autofillSettings(PackageManager packages, ComponentName service) {
        if (service == null) return null;
        try {
            ResolveInfo info = packages.resolveService(
                    new Intent(AUTOFILL_SERVICE_ACTION).setComponent(service),
                    PackageManager.GET_META_DATA);
            if (info == null || info.serviceInfo == null) return null;
            try (XmlResourceParser parser =
                         info.serviceInfo.loadXmlMetaData(packages, AUTOFILL_META_DATA)) {
                if (parser == null) return null;
                int event;
                while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
                    if (event != XmlPullParser.START_TAG
                            || !"autofill-service".equals(parser.getName())) continue;
                    String activity = parser.getAttributeValue(ANDROID_NS, "settingsActivity");
                    if (activity == null || activity.isEmpty()) return null;
                    return new Intent(Intent.ACTION_MAIN)
                            .setComponent(new ComponentName(service.getPackageName(),
                                    activity.startsWith(".")
                                            ? service.getPackageName() + activity : activity))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
            }
        } catch (Throwable ignored) {
            // No readable settings screen.
        }
        return null;
    }

    private static boolean installed(PackageManager packages, String packageName) {
        try {
            packages.getPackageInfo(packageName, 0);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean start(Context context, Intent intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
