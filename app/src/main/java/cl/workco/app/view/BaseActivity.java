package cl.workco.app.view;

import cl.workco.app.R;


import android.content.Intent;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import android.os.Bundle;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import cl.workco.app.viewmodel.BaseViewModel;
import cl.workco.app.viewmodel.FactoriaViewModel;
import cl.workco.app.viewmodel.SesionViewModel;

public abstract class BaseActivity extends AppCompatActivity {
    protected SesionViewModel sesion;
    private ViewModelProvider proveedor;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        proveedor = new ViewModelProvider(this, new FactoriaViewModel(getApplication()));
        sesion = modelo(SesionViewModel.class);
    }

    protected <T extends ViewModel> T modelo(Class<T> tipo) { return proveedor.get(tipo); }

    protected void observarMensajes(BaseViewModel modelo) {
        modelo.getMensajes().observe(this, evento -> {
            String mensaje = evento.consumir();
            if (mensaje != null) avisar(mensaje);
        });
    }

    protected void prepararPantalla(int layout) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(layout);
        View root = findViewById(R.id.root);
        int l = root.getPaddingLeft(), t = root.getPaddingTop();
        int r = root.getPaddingRight(), b = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(l + bars.left, t + bars.top, r + bars.right,
                    b + Math.max(bars.bottom, ime.bottom));
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    protected boolean exigirSesion() {
        if (sesion.getUsuario() != null) return true;
        navegar(LoginActivity.class);
        return false;
    }

    protected void navegar(Class<?> pantalla) {
        startActivity(new Intent(this, pantalla).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    protected void avisar(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
    }
}
