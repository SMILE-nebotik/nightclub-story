package com.nightclub.offline;

import android.util.Log;

import com.storm8.base.ApiCall;
import com.storm8.base.ModelObjectManager;
import com.storm8.base.StormHashMap;

import org.json.JSONObject;

/**
 * Replacement for the dead TeamLava backend.
 *
 * StormApiBase.executeHttpRequest() is patched to call handle() instead of
 * doing any networking, so the rest of the client is untouched and still
 * believes it is talking to a server.
 */
public class OfflineServer {

    public static final String TAG = "OfflineServer";

    public static StormHashMap handle(ApiCall apiCall, String parameterJson) {
        // The original backend was over the network -- real latency the
        // client's animations (cash count-up, dj meter label) were tuned
        // against. Answering in under a millisecond instead of hundreds of
        // milliseconds is a plausible reason those animations never get a
        // frame to run before the next Activity/login tears them down.
        try {
            Thread.sleep(400);
        } catch (InterruptedException ignored) {
        }

        String method = "";
        if (apiCall != null && apiCall.method != null) {
            method = apiCall.method;
        }
        Log.i(TAG, ">>> " + method + " params=" + parameterJson);
        try {
            JSONObject response = GameState.respond(method, parameterJson);
            String dump = response.toString();
            // logcat truncates long lines, so chunk the payload
            for (int i = 0; i < dump.length(); i += 2000) {
                int end = Math.min(i + 2000, dump.length());
                Log.i(TAG, "<<< " + method + " [" + i + "] " + dump.substring(i, end));
            }
            return new ModelObjectManager().parseHashMap(response);
        } catch (Throwable t) {
            Log.e(TAG, "handle(" + method + ") failed", t);
            return null;
        }
    }
}
