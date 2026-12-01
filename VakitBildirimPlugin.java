package com.takvimim.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Sayfadan (JS) gelen şehir bilgisini kaydeder ve sabit bildirimi başlatır. */
@CapacitorPlugin(name = "VakitBildirim")
public class VakitBildirimPlugin extends Plugin {
    @PluginMethod
    public void setConfig(PluginCall call) {
        Context ctx = getContext();
        SharedPreferences.Editor ed = ctx.getSharedPreferences("vakit", Context.MODE_PRIVATE).edit();
        Double lat = call.getDouble("lat");
        Double lon = call.getDouble("lon");
        if (lat != null) ed.putString("lat", String.valueOf(lat));
        if (lon != null) ed.putString("lon", String.valueOf(lon));
        ed.putString("mt", call.getString("mt", ""));
        ed.putString("city", call.getString("city", "İstanbul"));
        ed.apply();
        try {
            ContextCompat.startForegroundService(ctx, new Intent(ctx, VakitService.class));
        } catch (Exception e) { }
        call.resolve(new JSObject());
    }
}
