package com.diamon.politicas;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.webkit.WebView;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.diamon.pic.PicApplication;
import com.diamon.utilidades.GestorPantalla;

public class PoliticaPrivacidadActivity extends AppCompatActivity {

    private static final String POLICY_URL =
            "https://politicasdeprivacidaspickprograming.blogspot.com/2024/12/pic-k150-programming.html?m=1";

    private WebView pagina;

    private LinearLayout diseno;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configurar edge-to-edge para Android 15+
        GestorPantalla gestorPantalla = new GestorPantalla(this);
        gestorPantalla.habilitarEdgeToEdge();

        diseno = new LinearLayout(this);

        diseno.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT);

        if (!PicApplication.isWebViewAvailable()) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(POLICY_URL)));
                finish();
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                TextView url = new TextView(this);
                url.setText(POLICY_URL);
                url.setTextIsSelectable(true);
                setContentView(url);
                gestorPantalla.aplicarWindowInsets(url);
            }
            return;
        }
        pagina = new WebView(this);

        diseno.addView(pagina, parametros);

        setContentView(diseno);

        // Aplicar window insets al layout para evitar que se oculte contenido
        gestorPantalla.aplicarWindowInsets(diseno);

        pagina.getSettings().setJavaScriptEnabled(true);

        pagina.loadUrl(POLICY_URL);
    }
}
