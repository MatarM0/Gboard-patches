package dev.jason.gboardpatches.extension.editingaccesspoints;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import dev.jason.gboardpatches.extension.R;
import dev.jason.gboardpatches.extension.settings.GboardSettingsText;

/**
 * Opens the password manager app: the app behind the device's autofill service when it has a
 * launcher screen, otherwise Samsung Pass. Gboard declares no package visibility for these apps,
 * so each candidate is started directly instead of being looked up first.
 */
public final class GboardPasswordManagerLauncher {
    static final String AUTOFILL_SERVICE_SETTING = "autofill_service";
    static final String SAMSUNG_PASS = "com.samsung.android.samsungpass";

    private GboardPasswordManagerLauncher() {}

    public static boolean open(Context context) {
        if (context == null) return false;
        String service = null;
        try {
            service = Settings.Secure.getString(context.getContentResolver(),
                    AUTOFILL_SERVICE_SETTING);
        } catch (Throwable ignored) {
            // Fall back to Samsung Pass.
        }
        for (String packageName : candidates(service)) {
            try {
                context.startActivity(launchIntent(packageName));
                return true;
            } catch (ActivityNotFoundException | SecurityException ignored) {
                // No launcher screen in this package; try the next one.
            }
        }
        try {
            Toast.makeText(context, GboardSettingsText.get(context,
                    R.string.gboard_edit_ap_passwords_missing), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
            // A missing toast must not escape into Gboard.
        }
        return false;
    }

    /** The autofill service's own app first, then Samsung Pass. */
    static List<String> candidates(String autofillService) {
        List<String> result = new ArrayList<>();
        ComponentName component = autofillService == null || autofillService.isEmpty()
                ? null : ComponentName.unflattenFromString(autofillService);
        if (component != null && !component.getPackageName().equals("android")) {
            result.add(component.getPackageName());
        }
        if (!result.contains(SAMSUNG_PASS)) result.add(SAMSUNG_PASS);
        return result;
    }

    static Intent launchIntent(String packageName) {
        return new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }
}
