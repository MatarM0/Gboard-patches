package dev.jason.gboardpatches.extension.editingaccesspoints;

import android.app.Application;
import android.content.Intent;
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
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class GboardPasswordManagerLauncherTest {
    private static final String SAMSUNG = GboardPasswordManagerLauncher.SAMSUNG_PASS;

    @Test public void autofillServiceAppComesBeforeSamsungPass() {
        assertEquals(List.of("com.x8bit.bitwarden", SAMSUNG),
                GboardPasswordManagerLauncher.candidates(
                        "com.x8bit.bitwarden/com.x8bit.bitwarden.Autofill"));
        assertEquals(List.of(SAMSUNG), GboardPasswordManagerLauncher.candidates(null));
        assertEquals(List.of(SAMSUNG), GboardPasswordManagerLauncher.candidates(""));
        assertEquals(List.of(SAMSUNG), GboardPasswordManagerLauncher.candidates("garbage"));
        assertEquals(List.of(SAMSUNG), GboardPasswordManagerLauncher.candidates(
                SAMSUNG + "/.autofill.Service"));
    }

    @Test public void launchIntentOpensThePackagesHomeScreenInANewTask() {
        Intent intent = GboardPasswordManagerLauncher.launchIntent(SAMSUNG);
        assertEquals(Intent.ACTION_MAIN, intent.getAction());
        assertTrue(intent.hasCategory(Intent.CATEGORY_LAUNCHER));
        assertEquals(SAMSUNG, intent.getPackage());
        assertTrue((intent.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) != 0);
    }

    @Test public void opensTheAutofillServiceApp() {
        Application app = RuntimeEnvironment.getApplication();
        Settings.Secure.putString(app.getContentResolver(),
                GboardPasswordManagerLauncher.AUTOFILL_SERVICE_SETTING,
                "com.x8bit.bitwarden/com.x8bit.bitwarden.Autofill");
        assertTrue(GboardPasswordManagerLauncher.open(app));
        Intent started = Shadows.shadowOf(app).getNextStartedActivity();
        assertEquals("com.x8bit.bitwarden", started.getPackage());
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
