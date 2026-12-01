package com.takvimim.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(VakitBildirimPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
