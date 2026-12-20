package dev.jason.gboardpatches.patches.gboard.features.toolbardirection

import app.morphe.patcher.patch.bytecodePatch
import dev.jason.gboardpatches.patches.gboard.features.editingaccesspoints.GboardEditingAccessPointsTargets
import dev.jason.gboardpatches.patches.gboard.shared.applyVoidExitLifecycleDelegate
import dev.jason.gboardpatches.patches.gboard.shared.findMutableMethodOrThrow
import dev.jason.gboardpatches.patches.gboard.shared.gboardPatchesExtensionCarrierPatch
import dev.jason.gboardpatches.patches.gboard.shared.runtimeabi.RuntimeCallId
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD

/**
 * Hands the IME service to the Fixed Toolbar Direction runtime once the input view has started.
 * The runtime then keeps the keyboard header in one layout direction for the window's lifetime.
 */
internal val gboardToolbarDirectionLifecyclePatch = bytecodePatch(
    description = "Hook onStartInputView so the keyboard toolbar keeps a fixed layout direction.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    dependsOn(gboardPatchesExtensionCarrierPatch)
    execute {
        findMutableMethodOrThrow(GboardEditingAccessPointsTargets.startView)
            .applyVoidExitLifecycleDelegate(RuntimeCallId.FIXED_TOOLBAR_DIRECTION_START, "p0 .. p0")
    }
}
