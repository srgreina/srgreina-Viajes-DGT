package es.srgreina.viajesdgt;

import android.content.Intent;
import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(VozCochePlugin.class); // voz por manos libres del coche (antes de super.onCreate)
        super.onCreate(savedInstanceState);
        CocheReceiver.markPending(this, getIntent()); // abierta desde «¿Activar conducción libre?»
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        CocheReceiver.markPending(this, intent);
    }
}
