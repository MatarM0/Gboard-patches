package dev.jason.gboardpatches.extension.editingaccesspoints;

import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.graphics.Rect;
import android.provider.Settings;
import android.view.inputmethod.InputConnection;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class GboardPasswordManagerLauncherTest {
    private static final String SAMSUNG = GboardPasswordManagerLauncher.SAMSUNG_PASS;

    @Test public void autofillServiceAppComesBeforeSamsungPass() {
        assertEquals(List.of("com.x8bit.bitwarden", SAMSUNG),
                GboardPasswordManagerLauncher.candidates(ComponentName.unflattenFromString(
                        "com.x8bit.bitwarden/com.x8bit.bitwarden.Autofill")));
        assertEquals(List.of("com.samsung.android.samsungpassautofill", SAMSUNG),
                GboardPasswordManagerLauncher.candidates(ComponentName.unflattenFromString(
                        "com.samsung.android.samsungpassautofill/.Service")));
        assertEquals(List.of(SAMSUNG), GboardPasswordManagerLauncher.candidates(null));
        assertEquals(List.of(SAMSUNG), GboardPasswordManagerLauncher.candidates(
                ComponentName.unflattenFromString(SAMSUNG + "/.autofill.Service")));
    }

    @Test public void startsFromTheBaseContextSoAFailedStartIsNotSwallowed() {
        Application app = RuntimeEnvironment.getApplication();
        Context base = app.getBaseContext();
        Context wrapped = new ContextWrapper(new ContextWrapper(app));
        assertSame(base, GboardPasswordManagerLauncher.baseContext(wrapped));
        assertNull(GboardPasswordManagerLauncher.baseContext(null));
    }

    @Test public void opensTheAutofillServiceAppsHomeScreen() {
        Application app = RuntimeEnvironment.getApplication();
        Settings.Secure.putString(app.getContentResolver(),
                GboardPasswordManagerLauncher.AUTOFILL_SERVICE_SETTING,
                "com.x8bit.bitwarden/com.x8bit.bitwarden.Autofill");
        ShadowPackageManager packages = Shadows.shadowOf(app.getPackageManager());
        ComponentName home = new ComponentName("com.x8bit.bitwarden", "com.x8bit.bitwarden.Main");
        packages.addActivityIfNotPresent(home);
        IntentFilter launcher = new IntentFilter(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        launcher.addCategory(Intent.CATEGORY_DEFAULT);
        packages.addIntentFilterForActivity(home, launcher);

        assertTrue(GboardPasswordManagerLauncher.open(app));
        Intent started = Shadows.shadowOf(app).getNextStartedActivity();
        assertEquals(home, started.getComponent());
        assertTrue((started.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) != 0);
    }

    @Test public void samsungPassWithoutAHomeScreenOpensSecuritySettings() {
        Application app = RuntimeEnvironment.getApplication();
        PackageInfo pass = new PackageInfo();
        pass.packageName = SAMSUNG;
        pass.applicationInfo = new ApplicationInfo();
        pass.applicationInfo.packageName = SAMSUNG;
        Shadows.shadowOf(app.getPackageManager()).installPackage(pass);

        assertTrue(GboardPasswordManagerLauncher.open(app));
        assertEquals(Settings.ACTION_SECURITY_SETTINGS,
                Shadows.shadowOf(app).getNextStartedActivity().getAction());
    }

    @Test public void popupIsACentredWindowOverTheTopOfTheScreen() {
        Rect bounds = GboardPasswordManagerLauncher.popupBounds(1000, 2000);
        assertEquals(new Rect(50, 120, 950, 1220), bounds);
    }

    @Test public void nothingInstalledStartsNothing() {
        Application app = RuntimeEnvironment.getApplication();
        assertFalse(GboardPasswordManagerLauncher.open(app));
        assertNull(Shadows.shadowOf(app).getNextStartedActivity());
        assertFalse(GboardPasswordManagerLauncher.open(null));
    }

    @Test public void passwordsButtonNeedsTheKeyboardServiceAndLeavesTheEditorAlone() {
        int[] calls = new int[1];
        InputConnection connection = (InputConnection) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {InputConnection.class},
                (proxy, method, args) -> {
                    calls[0]++;
                    return method.getReturnType() == boolean.class ? Boolean.TRUE : null;
                });
        EditorActionSession session = new EditorActionSession();
        session.begin(() -> connection);
        assertFalse(session.execute(EditorAction.PASSWORDS, false));
        assertEquals(0, calls[0]);
    }

    @Test public void autofillAsksTheFieldForTheAutofillMenuItem() {
        assertEquals(EditorAction.DispatchType.CONTEXT_MENU, EditorAction.AUTOFILL.dispatchType);
        assertEquals(android.R.id.autofill, EditorAction.AUTOFILL.contextMenuId);
        assertFalse(EditorAction.AUTOFILL.defaultEnabled);
        assertFalse(EditorAction.PASSWORDS.defaultEnabled);
    }
}
