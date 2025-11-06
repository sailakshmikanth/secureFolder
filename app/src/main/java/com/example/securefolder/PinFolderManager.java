package com.example.securefolder;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class PinFolderManager {
    private static final String PREFS_NAME = "pin_folder_prefs";
    private static final String KEY_MAP = "pin_folder_map";

    private SharedPreferences prefs;

    public PinFolderManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void savePinFolder(String pin, String folderPath) {
        // Save as JSON string map
        Map<String, String> map = getAllMappings();
        map.put(pin, folderPath);
        saveMap(map);
    }

    public String getFolderForPin(String pin) {
        Map<String, String> map = getAllMappings();
        return map.get(pin);
    }

    public boolean pinExists(String pin) {
        return getFolderForPin(pin) != null;
    }

    private Map<String, String> getAllMappings() {
        String json = prefs.getString(KEY_MAP, null);
        if (json == null) return new HashMap<>();
        try {
            JSONObject obj = new JSONObject(json);
            Map<String, String> map = new HashMap<>();
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                map.put(key, obj.getString(key));
            }
            return map;
        } catch (JSONException e) {
            e.printStackTrace();
            return new HashMap<>();
        }
    }

    private void saveMap(Map<String, String> map) {
        JSONObject obj = new JSONObject(map);
        prefs.edit().putString(KEY_MAP, obj.toString()).apply();
    }
}
