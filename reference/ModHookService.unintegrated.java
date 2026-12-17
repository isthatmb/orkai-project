package com.gymclassmod.overlay;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Background service that applies mod effects directly to Gym Class VR's
 * scene objects via reflection.  Started when the overlay is open; stopped
 * when it closes.
 *
 * Gym Class VR stores its game objects in a root GameObject called
 * "GameRoot".  We search for children by name and mutate their
 * transform / component values at runtime.
 */
public class ModHookService extends Service {

    private static final String TAG = "ModHookService";
    private boolean running = false;
    private Thread hookThread;

    /* Cached object references (set after first successful scan) */
    private Object basketballRef;
    private Object playerRef;
    private Object repCounterRef;
    private Object timerRef;

    /* Current mod states mirrored from the JS overlay */
    private Map<String, Boolean> activeMods = new HashMap<>();

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        running = true;
        hookThread = new Thread(this::hookLoop, "ModHookThread");
        hookThread.start();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (hookThread != null) {
            hookThread.interrupt();
        }
        super.onDestroy();
    }

    /**
     * Called by ModOverlayActivity via JS bridge when a toggle changes.
     */
    public void setMod(String modId, boolean enabled) {
        activeMods.put(modId, enabled);
        Log.d(TAG, "Mod " + modId + " → " + enabled);
        applyModImmediate(modId, enabled);
    }

    // ── Hook loop ──────────────────────────────────────────────

    private void hookLoop() {
        Log.i(TAG, "Hook loop started.");
        while (running) {
            try {
                scanForObjects();
                applyContinuousMods();
                Thread.sleep(100); // 10 Hz
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                Log.w(TAG, "Hook tick error: " + e.getMessage());
                try { Thread.sleep(1000); } catch (InterruptedException ie) { break; }
            }
        }
        Log.i(TAG, "Hook loop exited.");
    }

    /**
     * Uses reflection to find key game objects inside the Unity scene.
     * Gym Class VR names are based on community modding documentation.
     */
    private void scanForObjects() throws Exception {
        if (playerRef != null) return; // already found

        Class<?> gameObjectClass = Class.forName("UnityEngine.GameObject");
        Class<?> transformClass  = Class.forName("UnityEngine.Transform");

        // Find the static GameObject.Find method
        Method findMethod = gameObjectClass.getMethod("Find", String.class);

        // Cache references by name
        Object player = findMethod.invoke(null, "PlayerRoot");
        if (player != null) {
            playerRef = player;
            Log.i(TAG, "Found PlayerRoot");
        }

        Object ball = findMethod.invoke(null, "Basketball(Clone)");
        if (ball != null) {
            basketballRef = ball;
            Log.i(TAG, "Found Basketball(Clone)");
        }

        Object counter = findMethod.invoke(null, "RepCounter");
        if (counter != null) {
            repCounterRef = counter;
            Log.i(TAG, "Found RepCounter");
        }

        Object timer = findMethod.invoke(null, "GameTimer");
        if (timer != null) {
            timerRef = timer;
            Log.i(TAG, "Found GameTimer");
        }
    }

    /**
     * Mods that need to run every tick (continuous).
     */
    private void applyContinuousMods() {
        if (Boolean.TRUE.equals(activeMods.get("slowMo")) && timerRef != null) {
            applySlowMotion();
        }
        if (Boolean.TRUE.equals(activeMods.get("autoShoot")) && basketballRef != null) {
            applyAutoShoot();
        }
        if (Boolean.TRUE.equals(activeMods.get("megaBall")) && basketballRef != null) {
            applyMegaBall();
        }
    }

    private void applyImmediate(String modId) {
        switch (modId) {
            case "slowMo":
                if (timerRef != null) applySlowMotion();
                break;
            case "megaBall":
                if (basketballRef != null) applyMegaBall();
                break;
            case "autoShoot":
                if (basketballRef != null) applyAutoShoot();
                break;
            case "infiniteReps":
                if (repCounterRef != null) applyInfiniteReps();
                break;
        }
    }

    private void applyModImmediate(String modId, boolean enabled) {
        // Reset on disable
        if (!enabled) {
            switch (modId) {
                case "slowMo":     resetTimeScale(); break;
                case "megaBall":   resetBallScale(); break;
                case "infiniteReps": resetRepCounter(); break;
            }
        } else {
            applyImmediate(modId);
        }
    }

    // ── Individual mod implementations ─────────────────────────

    private void applyAutoShoot() {
        try {
            // Set basketball velocity toward hoop every frame
            Class<?> transformClass = Class.forName("UnityEngine.Transform");
            Object transform = basketballRef.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(basketballRef, transformClass);

            // Aim toward "HoopPosition"
            Class<?> goClass = Class.forName("UnityEngine.GameObject");
            Method find = goClass.getMethod("Find", String.class);
            Object hoop = find.invoke(null, "HoopPosition");
            if (hoop == null) return;

            Object hoopTf = hoop.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(hoop, transformClass);

            // Get positions
            Method getPos = transformClass.getMethod("get_position");
            Object myPos  = getPos.invoke(transform);
            Object hpPos  = getPos.invoke(hoopTf);

            // Set velocity = direction * power
            Class<?> vec3Class = Class.forName("UnityEngine.Vector3");
            Method normalize = vec3Class.getMethod("get_normalized");
            Object dir = vec3Class.getMethod("op_Subtraction", vec3Class, vec3Class)
                .invoke(null, hpPos, myPos);
            Object normDir = normalize.invoke(dir);

            Object rb = basketballRef.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(basketballRef, Class.forName("UnityEngine.Rigidbody"));

            if (rb != null) {
                Method setVel = rb.getClass().getMethod("set_velocity", vec3Class);
                Object power = vec3Class.getConstructor(
                    float.class, float.class, float.class
                ).newInstance(0f, 8f, 0f);
                // Simple upward + forward shot
                setVel.invoke(rb, power);
            }
        } catch (Exception e) {
            // Silently skip if object hierarchy changed
        }
    }

    private void applySlowMotion() {
        try {
            Class<?> timeClass = Class.forName("UnityEngine.Time");
            Method setTimeScale = timeClass.getMethod("set_timeScale", float.class);
            setTimeScale.invoke(null, 0.3f);
        } catch (Exception e) {
            Log.w(TAG, "slowMo error: " + e.getMessage());
        }
    }

    private void resetTimeScale() {
        try {
            Class<?> timeClass = Class.forName("UnityEngine.Time");
            timeClass.getMethod("set_timeScale", float.class)
                .invoke(null, 1.0f);
        } catch (Exception ignored) {}
    }

    private void applyMegaBall() {
        try {
            Class<?> transformClass = Class.forName("UnityEngine.Transform");
            Object tf = basketballRef.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(basketballRef, transformClass);

            Class<?> vec3Class = Class.forName("UnityEngine.Vector3");
            Object bigScale = vec3Class.getConstructor(
                float.class, float.class, float.class
            ).newInstance(3f, 3f, 3f);

            tf.getClass().getMethod("set_localScale", vec3Class)
              .invoke(tf, bigScale);
        } catch (Exception e) {
            Log.w(TAG, "megaBall error: " + e.getMessage());
        }
    }

    private void resetBallScale() {
        try {
            Class<?> transformClass = Class.forName("UnityEngine.Transform");
            Object tf = basketballRef.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(basketballRef, transformClass);

            Class<?> vec3Class = Class.forName("UnityEngine.Vector3");
            Object normalScale = vec3Class.getConstructor(
                float.class, float.class, float.class
            ).newInstance(1f, 1f, 1f);

            tf.getClass().getMethod("set_localScale", vec3Class)
              .invoke(tf, normalScale);
        } catch (Exception ignored) {}
    }

    private void applyInfiniteReps() {
        try {
            // Prevent rep counter from decrementing below 0
            Class<?> componentClass = repCounterRef.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(repCounterRef, Class.forName("RepCountScript"));
            if (componentClass != null) {
                // Set max reps to 9999
                componentClass.getClass()
                    .getMethod("setMaxReps", int.class)
                    .invoke(componentClass, 9999);
            }
        } catch (Exception e) {
            // RepCountScript may not exist — non-fatal
        }
    }

    private void resetRepCounter() {
        try {
            Object comp = repCounterRef.getClass()
                .getMethod("GetComponent", Class.class)
                .invoke(repCounterRef, Class.forName("RepCountScript"));
            if (comp != null) {
                comp.getClass().getMethod("setMaxReps", int.class)
                    .invoke(comp, 15); // default
            }
        } catch (Exception ignored) {}
    }
}